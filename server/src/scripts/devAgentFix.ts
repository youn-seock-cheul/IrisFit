import fs from "node:fs";
import path from "node:path";
import { GoogleGenerativeAI } from "@google/generative-ai";

interface PatchEdit {
  filePath: string;
  search: string;
  replace: string;
  explanation: string;
}

interface DevFixPlan {
  summary: string;
  verificationGuide: string;
  edits: PatchEdit[];
}

function walkKotlinFiles(dir: string, results: string[] = []): string[] {
  if (!fs.existsSync(dir)) return results;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkKotlinFiles(fullPath, results);
    } else if (entry.name.endsWith(".kt")) {
      results.push(fullPath);
    }
  }
  return results;
}

function findCandidateFiles(repoRoot: string, affectedComponent: string): string[] {
  const srcRoot = path.join(repoRoot, "app", "src", "production", "kotlin");
  const allKt = walkKotlinFiles(srcRoot);
  const tokens = affectedComponent
    .split(/[^a-zA-Z0-9]+/)
    .map((t) => t.trim().toLowerCase())
    .filter((t) => t.length >= 4);

  const scored = allKt
    .map((filePath) => {
      const lower = path.basename(filePath).toLowerCase();
      const score = tokens.reduce((acc, tok) => (lower.includes(tok) ? acc + 1 : acc), 0);
      return { filePath, score };
    })
    .filter((item) => item.score > 0)
    .sort((a, b) => b.score - a.score);

  return scored.slice(0, 3).map((item) => item.filePath);
}

async function main() {
  const repoRoot = path.resolve(process.cwd());
  const ticketId = process.env.TICKET_ID || "TK-UNKNOWN";
  const affectedComponent = process.env.AFFECTED_COMPONENT || "";
  const rootCause = process.env.ROOT_CAUSE || "";
  const proposedFix = process.env.PROPOSED_FIX || "";
  const rawFeedback = process.env.RAW_FEEDBACK || "";
  const apiKey = process.env.GEMINI_API_KEY || "";
  const modelName = process.env.GEMINI_MODEL || "gemini-3.6-flash";

  const candidateFiles = findCandidateFiles(repoRoot, affectedComponent);
  console.log(`[DevAgent] Ticket #${ticketId} | Candidates:`, candidateFiles.map((f) => path.relative(repoRoot, f)));

  const outputMeta = {
    ticketId,
    appliedCount: 0,
    modifiedFiles: [] as string[],
    summary: `티켓 #${ticketId} 자동 분석 완료 (후보 파일 ${candidateFiles.length}개)`,
    verificationGuide: `앱 실행 후 '${affectedComponent || "관련 화면"}' 진입 및 동작 이상 여부를 확인하세요.`
  };

  if (!apiKey || candidateFiles.length === 0) {
    console.log("[DevAgent] Skipping automated LLM patch (missing GEMINI_API_KEY or no matching candidate files).");
    fs.writeFileSync(path.join(repoRoot, "ai_fix_report.json"), JSON.stringify(outputMeta, null, 2));
    return;
  }

  const fileContexts = candidateFiles
    .map((absPath) => {
      const relPath = path.relative(repoRoot, absPath).replace(/\\/g, "/");
      const content = fs.readFileSync(absPath, "utf8");
      const clipped = content.length > 18000 ? content.slice(0, 18000) + "\n// ... truncated ..." : content;
      return `### FILE: ${relPath}\n\`\`\`kotlin\n${clipped}\n\`\`\``;
    })
    .join("\n\n");

  const genAI = new GoogleGenerativeAI(apiKey);
  const model = genAI.getGenerativeModel({
    model: modelName,
    generationConfig: {
      responseMimeType: "application/json",
      temperature: 0.1
    }
  });

  const prompt = `
You are an expert Android Kotlin/Compose Dev Agent fixing a verified issue in IrisFit.
Apply ONLY minimal, safe, surgical edits to the provided files. Do NOT invent non-existent APIs.

Ticket ID: ${ticketId}
Affected Component: ${affectedComponent}
Root Cause: ${rootCause}
Proposed Fix: ${proposedFix}
User Feedback:
<user_feedback>
${rawFeedback}
</user_feedback>

Source Files:
${fileContexts}

Return valid JSON matching:
{
  "summary": "1-2 sentence Korean summary of the fix",
  "verificationGuide": "Korean step-by-step verification guide for the PM on the internal test app",
  "edits": [
    {
      "filePath": "exact relative path from ### FILE header",
      "search": "exact verbatim substring currently in the file",
      "replace": "replacement substring",
      "explanation": "why this edit fixes the issue"
    }
  ]
}
If no safe edit can be determined, return "edits": [].
`;

  let result;
  try {
    result = await model.generateContent(prompt);
  } catch (err: any) {
    const msg = String(err?.message || err);
    if (/(404|429|503|Service Unavailable|high demand)/i.test(msg) && modelName !== "gemini-3.5-flash-lite") {
      console.warn(`[DevAgent] Model ${modelName} unavailable (${msg.slice(0, 80)}), falling back to gemini-3.5-flash-lite.`);
      const fallbackModel = genAI.getGenerativeModel({
        model: "gemini-3.5-flash-lite",
        generationConfig: { responseMimeType: "application/json", temperature: 0.1 }
      });
      result = await fallbackModel.generateContent(prompt);
    } else {
      throw err;
    }
  }
  const plan = JSON.parse(result.response.text()) as DevFixPlan;

  for (const edit of plan.edits || []) {
    const absPath = path.resolve(repoRoot, edit.filePath);
    if (!absPath.startsWith(repoRoot) || !fs.existsSync(absPath)) continue;
    const original = fs.readFileSync(absPath, "utf8");
    if (!edit.search || !original.includes(edit.search)) {
      console.warn(`[DevAgent] Search block not found in ${edit.filePath}, skipping.`);
      continue;
    }
    const updated = original.replace(edit.search, edit.replace);
    fs.writeFileSync(absPath, updated, "utf8");
    outputMeta.appliedCount += 1;
    outputMeta.modifiedFiles.push(edit.filePath);
    console.log(`[DevAgent] Applied edit to ${edit.filePath}: ${edit.explanation}`);
  }

  if (plan.summary) outputMeta.summary = plan.summary;
  if (plan.verificationGuide) outputMeta.verificationGuide = plan.verificationGuide;

  fs.writeFileSync(path.join(repoRoot, "ai_fix_report.json"), JSON.stringify(outputMeta, null, 2));
}

main().catch((err) => {
  console.error("[DevAgent] Fatal error:", err);
  process.exit(1);
});
