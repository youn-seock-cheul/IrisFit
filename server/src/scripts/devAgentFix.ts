import fs from "node:fs";
import path from "node:path";
import { MultiAgentDevOrchestrator, TicketContext } from "../agents/SubAgents.js";

async function main() {
  const repoRoot = path.resolve(process.cwd());
  const ctx: TicketContext = {
    ticketId: process.env.TICKET_ID || "TK-UNKNOWN",
    affectedComponent: process.env.AFFECTED_COMPONENT || "",
    rootCause: process.env.ROOT_CAUSE || "",
    proposedFix: process.env.PROPOSED_FIX || "",
    rawFeedback: process.env.RAW_FEEDBACK || ""
  };
  const apiKey = process.env.GEMINI_API_KEY || "";
  const runGradleSelfCheck = process.env.DEV_AGENT_GRADLE_SELF_CHECK === "true";

  if (!apiKey) {
    console.log("[DevAgent] Skipping automated multi-agent pipeline (missing GEMINI_API_KEY).");
    fs.writeFileSync(
      path.join(repoRoot, "ai_fix_report.json"),
      JSON.stringify(
        {
          ticketId: ctx.ticketId,
          appliedCount: 0,
          modifiedFiles: [],
          docsUpdated: [],
          summary: `티켓 #${ctx.ticketId} API 키 미설정으로 패치 생략`,
          verificationGuide: `앱 실행 후 '${ctx.affectedComponent || "관련 화면"}' 진입 및 동작 이상 여부를 확인하세요.`
        },
        null,
        2
      )
    );
    return;
  }

  const orchestrator = new MultiAgentDevOrchestrator(apiKey, repoRoot);
  const report = await orchestrator.execute(ctx, runGradleSelfCheck);
  console.log("[DevAgent] Multi-agent pipeline finished:", JSON.stringify(report, null, 2));
}

main().catch((err) => {
  console.error("[DevAgent] Fatal error:", err);
  process.exit(1);
});
