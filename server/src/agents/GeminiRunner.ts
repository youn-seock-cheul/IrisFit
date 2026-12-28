import { GoogleGenerativeAI, SchemaType, FunctionDeclaration } from "@google/generative-ai";
import { RepoTools } from "./RepoTools.js";

const FALLBACK_MODEL = "gemini-3.5-flash-lite";

function isTransientOrMissingModelError(err: unknown): boolean {
  if (err instanceof SyntaxError) return true;
  const msg = String((err as any)?.message || err);
  return /(404|429|503|Service Unavailable|high demand|Empty JSON)/i.test(msg);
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

  constructor(apiKey: string, modelName: string = process.env.GEMINI_MODEL || "gemini-3.6-flash") {
    this.genAI = new GoogleGenerativeAI(apiKey);
    this.primaryModel = modelName;
  }

  private async callWithFallback<T>(fn: (modelId: string) => Promise<T>): Promise<T> {
    const models = this.primaryModel === FALLBACK_MODEL
      ? [this.primaryModel]
      : [this.primaryModel, FALLBACK_MODEL];
    const delaysMs = [0, 3000, 6000, 12000];
    let lastErr: unknown;

    for (let attempt = 0; attempt < delaysMs.length; attempt++) {
      if (delaysMs[attempt] > 0) {
        console.warn(`[GeminiRunner] Waiting ${delaysMs[attempt]}ms before retry ${attempt + 1}/${delaysMs.length}...`);
        await new Promise((r) => setTimeout(r, delaysMs[attempt]));
      }
      for (const modelId of models) {
        try {
          return await fn(modelId);
        } catch (err) {
          lastErr = err;
          if (!isTransientOrMissingModelError(err)) throw err;
          console.warn(`[GeminiRunner] ${modelId} transient/404 error on attempt ${attempt + 1}: ${String((err as any)?.message || err).slice(0, 120)}`);
        }
      }
    }
    throw lastErr;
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
      const res = await model.generateContent(prompt);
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

      let response = await model.generateContent({ contents });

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
        response = await model.generateContent({ contents });
      }

      const finalText = response.response.text().trim();
      if (finalText) return finalText;

      const summaryModel = this.genAI.getGenerativeModel({
        model: modelId,
        systemInstruction: systemPersona,
        generationConfig: { temperature: 0.1 }
      });
      contents.push({ role: "user", parts: [{ text: "Summarize the exact file paths and design findings concisely now." }] });
      const finalResp = await summaryModel.generateContent({ contents });
      return finalResp.response.text();
    });
  }
}
