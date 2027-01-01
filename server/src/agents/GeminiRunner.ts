import { GoogleGenerativeAI, SchemaType, FunctionDeclaration } from "@google/generative-ai";
import { RepoTools } from "./RepoTools.js";

const FALLBACK_MODEL = "gemini-3.5-flash-lite";

/** Base backoff delays (ms) for transient errors such as 503. */
const BASE_RETRY_DELAYS_MS = [0, 3000, 6000, 12000];
/** Fallback backoff delays (ms) for 429 responses that carry no retryDelay. */
const RATE_LIMIT_RETRY_DELAYS_MS = [15000, 30000, 45000];
const MIN_RETRY_WAIT_MS = 5000;
const MAX_RETRY_WAIT_MS = 65000;
const RETRY_WAIT_BUFFER_MS = 1000;
const ERROR_LOG_LENGTH = 320;
/** Per-request timeout (ms) passed to the SDK RequestOptions; overrides undici's 300s default. */
const REQUEST_TIMEOUT_MS = 90_000;
const REQUEST_OPTIONS = { timeout: REQUEST_TIMEOUT_MS };
/** Network-level failures that undici/fetch surface as transient errors. */
const TRANSIENT_NETWORK_ERROR_PATTERN =
  /fetch failed|ECONNRESET|ETIMEDOUT|EAI_AGAIN|ENOTFOUND|EPIPE|ECONNREFUSED|UND_ERR_HEADERS_TIMEOUT|UND_ERR_BODY_TIMEOUT|UND_ERR_CONNECT_TIMEOUT|UND_ERR_SOCKET|UND_ERR_CLOSED|AbortError|Request aborted|aborted when fetching|timed out|timeout/i;

/** Walks an error's `cause` chain (bounded, cycle-safe) so wrapped fetch errors can be inspected. */
function getErrorChain(err: unknown): any[] {
  const chain: any[] = [];
  const seen = new Set<unknown>();
  let current: any = err;
  while (current !== undefined && current !== null && chain.length < 5) {
    if (typeof current === "object") {
      if (seen.has(current)) break;
      seen.add(current);
    }
    chain.push(current);
    if (typeof current !== "object") break;
    current = current.cause;
  }
  return chain;
}

function getErrorMessage(err: unknown): string {
  return String((err as any)?.message || err);
}

function getErrorStatus(err: unknown): number | undefined {
  const anyErr = err as any;
  const statuses = [anyErr?.status, anyErr?.cause?.status];
  for (const status of statuses) {
    if (typeof status === "number" && Number.isFinite(status)) return status;
    if (typeof status === "string" && /^\d{3}$/.test(status)) return Number(status);
  }
  const msg = getErrorMessage(err);
  const bracketed = /\[(\d{3})\s+[^\]]*\]/.exec(msg);
  if (bracketed) return Number(bracketed[1]);
  const plain = /\b(404|429|503)\b/.exec(msg);
  return plain ? Number(plain[1]) : undefined;
}

function isModelNotFoundError(err: unknown): boolean {
  if (err instanceof SyntaxError) return false;
  const status = getErrorStatus(err);
  if (status === 404) return true;
  if (status === 429 || status === 503) return false;
  const msg = getErrorMessage(err);
  return /models\/[^\s"']+\s+is not found|is not found for API version|model[^.]{0,80}not found|not supported for generateContent/i.test(msg);
}

function isRateLimitError(err: unknown): boolean {
  if (err instanceof SyntaxError) return false;
  const status = getErrorStatus(err);
  if (status === 429) return true;
  if (status !== undefined) return false;
  const msg = getErrorMessage(err);
  return /\b429\b|Too Many Requests|RESOURCE_EXHAUSTED|rate limit|quota exceeded/i.test(msg);
}

function isTransientOrMissingModelError(err: unknown): boolean {
  if (err instanceof SyntaxError) return true;
  const status = getErrorStatus(err);
  if (status === 404 || status === 429 || status === 503) return true;
  const msg = getErrorMessage(err);
  if (/(404|429|503|Service Unavailable|high demand|Empty JSON)/i.test(msg)) return true;
  if (err instanceof TypeError && /fetch failed/i.test(msg)) return true;
  for (const item of getErrorChain(err)) {
    const text = [item?.message, item?.code, item?.name]
      .filter((value) => typeof value === "string")
      .join(" ");
    if (text && TRANSIENT_NETWORK_ERROR_PATTERN.test(text)) return true;
  }
  return false;
}

function parseDelaySeconds(raw: unknown): number | null {
  if (typeof raw === "number" && Number.isFinite(raw) && raw > 0) return raw;
  if (typeof raw !== "string") return null;
  const match = /^\s*([\d.]+)\s*s\s*$/i.exec(raw);
  if (!match) return null;
  const seconds = Number(match[1]);
  return Number.isFinite(seconds) && seconds > 0 ? seconds : null;
}

/** Extracts Google's RetryInfo.retryDelay (e.g. "38s") from a 429 error, in milliseconds. */
function parseRetryDelayMs(err: unknown): number | null {
  const anyErr = err as any;
  const detailSources = [anyErr?.errorDetails, anyErr?.cause?.errorDetails, anyErr?.details, anyErr?.cause?.details];
  for (const details of detailSources) {
    if (!Array.isArray(details)) continue;
    for (const detail of details) {
      const seconds = parseDelaySeconds(detail?.retryDelay);
      if (seconds !== null) return Math.round(seconds * 1000);
    }
  }

  const msg = getErrorMessage(err);
  const retryIn = /retry in\s+([\d.]+)\s*s/i.exec(msg);
  if (retryIn) {
    const seconds = Number(retryIn[1]);
    if (Number.isFinite(seconds) && seconds > 0) return Math.round(seconds * 1000);
  }
  const rawField = /"retryDelay"\s*:\s*"([\d.]+)s"/i.exec(msg);
  if (rawField) {
    const seconds = Number(rawField[1]);
    if (Number.isFinite(seconds) && seconds > 0) return Math.round(seconds * 1000);
  }
  return null;
}

/** Computes how long to wait after a 429: Google's retryDelay (+1s buffer, clamped to 5s..65s), else 15s -> 30s -> 45s. */
function computeRateLimitWaitMs(err: unknown, rateLimitAttempt: number): number {
  const retryDelayMs = parseRetryDelayMs(err);
  if (retryDelayMs !== null) {
    const buffered = retryDelayMs + RETRY_WAIT_BUFFER_MS;
    return Math.min(MAX_RETRY_WAIT_MS, Math.max(MIN_RETRY_WAIT_MS, buffered));
  }
  const idx = Math.min(rateLimitAttempt, RATE_LIMIT_RETRY_DELAYS_MS.length - 1);
  return RATE_LIMIT_RETRY_DELAYS_MS[idx];
}

function formatErrorForLog(err: unknown): string {
  const status = getErrorStatus(err);
  const statusPart = status !== undefined ? ` (status ${status})` : "";
  const message = getErrorMessage(err).slice(0, ERROR_LOG_LENGTH);
  const cause = (err as any)?.cause;
  let causePart = "";
  if (typeof cause === "string" && cause.length > 0) {
    causePart = ` (cause: ${cause.slice(0, ERROR_LOG_LENGTH)})`;
  } else if (cause && typeof cause === "object") {
    const detail = [cause.code, cause.message]
      .filter((value) => typeof value === "string" && value.length > 0)
      .join(" ");
    if (detail) causePart = ` (cause: ${detail.slice(0, ERROR_LOG_LENGTH)})`;
  }
  return `${statusPart}: ${message}${causePart}`;
}

function parseJsonLoose<T>(raw: string): T {
  const trimmed = raw.trim().replace(/^```(?:json)?\s*/i, "").replace(/\s*```$/i, "").trim();
  if (!trimmed) throw new SyntaxError("Empty JSON response");
  try {
    return JSON.parse(trimmed) as T;
  } catch {
    const start = trimmed.indexOf("{");
    const end = trimmed.lastIndexOf("}");
    if (start >= 0 && end > start) {
      return JSON.parse(trimmed.slice(start, end + 1)) as T;
    }
    throw new SyntaxError(`Invalid JSON response: ${trimmed.slice(0, 100)}`);
  }
}

export class GeminiRunner {
  private genAI: GoogleGenerativeAI;
  private primaryModel: string;
  /** Models that returned 404 / not found; skipped for the rest of this runner session. */
  private unavailableModels = new Set<string>();

  constructor(apiKey: string, modelName: string = process.env.GEMINI_MODEL || "gemini-3.6-flash") {
    this.genAI = new GoogleGenerativeAI(apiKey);
    this.primaryModel = modelName;
  }

  private async callWithFallback<T>(fn: (modelId: string) => Promise<T>): Promise<T> {
    const candidates = this.primaryModel === FALLBACK_MODEL
      ? [this.primaryModel]
      : [this.primaryModel, FALLBACK_MODEL];
    const maxAttempts = BASE_RETRY_DELAYS_MS.length;
    let lastErr: unknown;
    let rateLimitAttempt = 0;

    for (let attempt = 0; attempt < maxAttempts; attempt++) {
      const models = candidates.filter((modelId) => !this.unavailableModels.has(modelId));
      if (models.length === 0) break;

      let rateLimitWaitMs: number | null = null;

      for (const modelId of models) {
        try {
          return await fn(modelId);
        } catch (err) {
          lastErr = err;

          if (isModelNotFoundError(err)) {
            this.unavailableModels.add(modelId);
            console.warn(
              `[GeminiRunner] ${modelId} model not found${formatErrorForLog(err)} — skipping this model for the rest of the session`
            );
            continue;
          }

          if (!isTransientOrMissingModelError(err)) throw err;

          if (isRateLimitError(err)) {
            const waitMs = computeRateLimitWaitMs(err, rateLimitAttempt);
            rateLimitWaitMs = Math.max(rateLimitWaitMs ?? 0, waitMs);
            console.warn(
              `[GeminiRunner] ${modelId} rate limited on attempt ${attempt + 1}/${maxAttempts}${formatErrorForLog(err)}`
            );
          } else {
            console.warn(
              `[GeminiRunner] ${modelId} transient error on attempt ${attempt + 1}/${maxAttempts}${formatErrorForLog(err)}`
            );
          }
        }
      }

      if (attempt + 1 >= maxAttempts) break;
      if (!candidates.some((modelId) => !this.unavailableModels.has(modelId))) break;

      const waitMs = rateLimitWaitMs !== null
        ? rateLimitWaitMs
        : BASE_RETRY_DELAYS_MS[attempt + 1];
      if (waitMs > 0) {
        console.warn(`[GeminiRunner] Waiting ${waitMs}ms before retry ${attempt + 2}/${maxAttempts}...`);
        await new Promise((r) => setTimeout(r, waitMs));
      }
      if (rateLimitWaitMs !== null) rateLimitAttempt++;
    }

    if (lastErr !== undefined) throw lastErr;
    throw new Error(
      `[GeminiRunner] No Gemini model available (unavailable: ${Array.from(this.unavailableModels).join(", ") || candidates.join(", ")})`
    );
  }

  async generateJson<T>(systemPersona: string, prompt: string, temperature: number = 0.15): Promise<T> {
    return this.callWithFallback(async (modelId) => {
      const model = this.genAI.getGenerativeModel({
        model: modelId,
        systemInstruction: systemPersona,
        generationConfig: {
          responseMimeType: "application/json",
          temperature
        }
      });
      const res = await model.generateContent(prompt, REQUEST_OPTIONS);
      return parseJsonLoose<T>(res.response.text());
    });
  }

  async exploreWithTools(
    systemPersona: string,
    prompt: string,
    tools: RepoTools,
    maxToolRounds: number = 4
  ): Promise<string> {
    const declarations: FunctionDeclaration[] = [
      {
        name: "find_files",
        description: "Find files in the repository matching a path substring.",
        parameters: {
          type: SchemaType.OBJECT,
          properties: {
            query: { type: SchemaType.STRING, description: "Substring to match in file paths" },
            subDir: { type: SchemaType.STRING, description: "Subdirectory such as app/src or docs" }
          },
          required: ["query"]
        }
      },
      {
        name: "grep_code",
        description: "Search for a regex/symbol across Kotlin, Gradle, XML, or Markdown files.",
        parameters: {
          type: SchemaType.OBJECT,
          properties: {
            pattern: { type: SchemaType.STRING, description: "Regex or symbol name to search" },
            subDir: { type: SchemaType.STRING, description: "Subdirectory such as app/src or docs" }
          },
          required: ["pattern"]
        }
      },
      {
        name: "read_file",
        description: "Read a range of lines from a repository file.",
        parameters: {
          type: SchemaType.OBJECT,
          properties: {
            filePath: { type: SchemaType.STRING, description: "Relative path from repo root" },
            startLine: { type: SchemaType.INTEGER, description: "1-based start line" },
            endLine: { type: SchemaType.INTEGER, description: "1-based end line (max ~200 lines)" }
          },
          required: ["filePath"]
        }
      }
    ];

    return this.callWithFallback(async (modelId) => {
      const model = this.genAI.getGenerativeModel({
        model: modelId,
        systemInstruction: systemPersona,
        tools: [{ functionDeclarations: declarations }],
        generationConfig: { temperature: 0.1 }
      });

      const contents: Array<{ role: "user" | "model"; parts: any[] }> = [
        { role: "user", parts: [{ text: prompt }] }
      ];

      let response = await model.generateContent({ contents }, REQUEST_OPTIONS);

      for (let round = 0; round < maxToolRounds; round++) {
        const candidateParts = response.response.candidates?.[0]?.content?.parts || [];
        const calls = response.response.functionCalls();
        if (!calls || calls.length === 0) {
          return response.response.text();
        }

        contents.push({ role: "model", parts: candidateParts });

        const functionResponses = calls.map((call) => {
          const args = (call.args || {}) as Record<string, any>;
          let result: unknown;
          if (call.name === "find_files") {
            result = tools.findFiles(String(args.query || ""), String(args.subDir || "app/src"));
          } else if (call.name === "grep_code") {
            result = tools.grepCode(String(args.pattern || ""), String(args.subDir || "app/src"));
          } else if (call.name === "read_file") {
            result = tools.readFileRange(
              String(args.filePath || ""),
              Number(args.startLine || 1),
              Number(args.endLine || 180)
            );
          } else {
            result = { error: `Unknown tool: ${call.name}` };
          }
          return {
            functionResponse: {
              name: call.name,
              response: { result }
            }
          };
        });

        contents.push({ role: "user", parts: functionResponses });
        response = await model.generateContent({ contents }, REQUEST_OPTIONS);
      }

      const finalText = response.response.text().trim();
      if (finalText) return finalText;

      const summaryModel = this.genAI.getGenerativeModel({
        model: modelId,
        systemInstruction: systemPersona,
        generationConfig: { temperature: 0.1 }
      });
      contents.push({ role: "user", parts: [{ text: "Summarize the exact file paths and design findings concisely now." }] });
      const finalResp = await summaryModel.generateContent({ contents }, REQUEST_OPTIONS);
      return finalResp.response.text();
    });
  }
}
