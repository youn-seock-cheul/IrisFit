import fs from "node:fs";
import path from "node:path";
import { GeminiRunner } from "./GeminiRunner.js";
import { PatchEdit, RepoTools } from "./RepoTools.js";

export interface TicketContext {
  ticketId: string;
  affectedComponent: string;
  rootCause: string;
  proposedFix: string;
  rawFeedback: string;
}

export interface PlanSpec {
  summary: string;
  acceptanceCriteria: string[];
  affectedModules: string[];
  targetDocs: string[];
}

export interface DesignBrief {
  targetFiles: string[];
  designNotes: string;
  testStrategy: string;
}

export interface DevFixPlan {
  summary: string;
  verificationGuide: string;
  edits: PatchEdit[];
}

export interface SecurityReviewResult {
  approved: boolean;
  issues: string[];
  summary: string;
}

export interface DocsUpdatePlan {
  summary: string;
  edits: PatchEdit[];
}

export interface MultiAgentReport {
  ticketId: string;
  appliedCount: number;
  modifiedFiles: string[];
  docsUpdated: string[];
  planSummary: string;
  designNotes: string;
  securitySummary: string;
  summary: string;
  verificationGuide: string;
}

export class PlannerAgent {
  constructor(private runner: GeminiRunner, private tools: RepoTools) {}

  async run(ctx: TicketContext): Promise<PlanSpec> {
    const docsMapping = this.tools.loadSkill("docs-mapping.md");
    const persona =
      "You are the IrisFit Product Manager (PM) Agent. " +
      "Define crisp requirements, acceptance criteria, and impacted modules/docs in Korean/English.";

    const prompt = `
[Project Docs Mapping Skill]
${docsMapping}

[Ticket]
ID: ${ctx.ticketId}
Component Hint: ${ctx.affectedComponent}
Root Cause: ${ctx.rootCause}
Proposed Fix: ${ctx.proposedFix}
User Feedback: ${ctx.rawFeedback}

Return JSON:
{
  "summary": "1-2 sentence Korean requirement summary",
  "acceptanceCriteria": ["concrete verifiable criterion 1", "..."],
  "affectedModules": ["ClassName or file hint"],
  "targetDocs": ["docs/design/06_settings_and_admin.md"]
}
`;
    return this.runner.generateJson<PlanSpec>(persona, prompt, 0.15);
  }
}

export class ArchitectAgent {
  constructor(private runner: GeminiRunner, private tools: RepoTools) {}

  async run(ctx: TicketContext, plan: PlanSpec): Promise<DesignBrief> {
    const archSkill = this.tools.loadSkill("android-arch.md");
    const persona =
      "You are the IrisFit Senior Android Architect Agent. " +
      "Use repository tools (find_files, grep_code, read_file) to locate the exact Kotlin files and tests, " +
      "respecting production source-set boundaries. Then summarize your design brief.";

    const explorePrompt = `
[Architecture Skill]
${archSkill}

[Plan]
Summary: ${plan.summary}
Affected Modules: ${plan.affectedModules.join(", ")}
Acceptance Criteria: ${plan.acceptanceCriteria.join(" | ")}
Component Hint: ${ctx.affectedComponent}

Use tools to find and inspect the exact Kotlin files and unit tests needed.
When done exploring, reply concisely with the exact file paths and architectural notes.
`;

    const explorationNotes = await this.runner.exploreWithTools(persona, explorePrompt, this.tools, 6);

    const jsonPrompt = `
Based on your exploration below, output the structured DesignBrief JSON.

[Exploration Notes]
${explorationNotes}

Return JSON:
{
  "targetFiles": ["exact relative path 1 (up to 4 files)"],
  "designNotes": "Korean architectural & edge-case design guide",
  "testStrategy": "Korean unit test / compile verification plan"
}
`;
    return this.runner.generateJson<DesignBrief>(persona, jsonPrompt, 0.1);
  }
}

export class DevAgent {
  constructor(private runner: GeminiRunner, private tools: RepoTools) {}

  async run(
    ctx: TicketContext,
    plan: PlanSpec,
    design: DesignBrief,
    feedbackFromPreviousAttempt?: string
  ): Promise<DevFixPlan> {
    const archSkill = this.tools.loadSkill("android-arch.md");
    const persona =
      "You are the IrisFit Senior Kotlin/Compose Dev Agent. " +
      "ALWAYS use repository tools (grep_code, find_files, read_file) to locate and read the EXACT lines you will edit—never guess file names or line contents. " +
      "Produce ONLY minimal, safe, surgical search/replace edits that compile cleanly and preserve existing comments.";

    const explorePrompt = `
[Architecture Skill]
${archSkill}

[Ticket]
ID: ${ctx.ticketId}
Raw User Feedback: ${ctx.rawFeedback}
Component Hint: ${ctx.affectedComponent}
Root Cause: ${ctx.rootCause}
Proposed Fix: ${ctx.proposedFix}

[Plan & Design Brief]
Summary: ${plan.summary}
Acceptance Criteria: ${plan.acceptanceCriteria.join(" | ")}
Candidate Files: ${design.targetFiles.join(", ")}
Design Notes: ${design.designNotes}

${feedbackFromPreviousAttempt ? `[CRITICAL FEEDBACK FROM PREVIOUS ATTEMPT - FIX THIS]\n${feedbackFromPreviousAttempt}\n` : ""}

Instructions:
1. Remember IrisFit domain conventions: Korean "루미" is spelled "Lumi" in code (not "Rumi"), UI strings are in AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt (not strings.xml), and floating Lumi is in IrisBuddyFloatingView.kt / IrisBuddyOverlayService.kt.
2. If an exact grep returns 0 results, ALWAYS broaden your search (for example search partial tokens like "IA\"", "lumi_dock", "Lumi IA", or key substrings) until you find the actual code.
3. Use read_file with exact startLine/endLine on EVERY reference function AND EVERY target function completely (for large files like EyeExamScreen.kt, read each function in full before stopping).
4. STRICT SECURITY BOUNDARY: NEVER modify any monetization, billing, subscription, trial, pricing, or entitlement files or logic (including anything under billing/, EntitlementManager, Subscription*, PaywallScreen, AnnualPlanManageScreen, or Pro/trial access checks). If the ticket asks to alter monetization/billing/paywall/entitlement behavior, return "edits": [].
5. Never return edits: [] when a real non-monetization bug/feature exists in the codebase—verify with grep_code and implement it cleanly.
6. Reply with the exact file paths and verbatim code snippets you inspected.
`;

    const devExploration = await this.runner.exploreWithTools(persona, explorePrompt, this.tools, 10);

    const fileContexts = design.targetFiles
      .slice(0, 4)
      .map((rel) => {
        const content = this.tools.readFileRange(rel, 1, 140);
        return `### FILE HEADER: ${rel}\n\`\`\`kotlin\n${content}\n\`\`\``;
      })
      .join("\n\n");

    const prompt = `
[Architecture Skill]
${archSkill}

[Ticket]
ID: ${ctx.ticketId}
Raw User Feedback: ${ctx.rawFeedback}
Proposed Fix: ${ctx.proposedFix}

[Plan]
${plan.summary}
Acceptance Criteria: ${plan.acceptanceCriteria.join("; ")}

[Design Brief]
${design.designNotes}
Test Strategy: ${design.testStrategy}

${feedbackFromPreviousAttempt ? `[CRITICAL FEEDBACK FROM PREVIOUS ATTEMPT - FIX THIS]\n${feedbackFromPreviousAttempt}\n` : ""}

[Your Tool Exploration Results (exact searched lines & files)]
${devExploration}

[Candidate File Headers]
${fileContexts}

Return valid JSON:
{
  "summary": "1-2 sentence Korean summary of code changes",
  "verificationGuide": "Korean step-by-step PM verification guide on internal test app",
  "edits": [
    {
      "filePath": "exact relative path from repository root",
      "search": "exact verbatim substring (2-5 lines for uniqueness, without line number prefixes!)",
      "replace": "replacement substring",
      "explanation": "why this edit fixes the issue"
    }
  ]
}
Note: Line numbers like '12: ' shown in tool outputs are for reading only—NEVER include '12: ' prefixes in "search" or "replace".
If no safe edit can be determined, return "edits": [].
`;
    return this.runner.generateJson<DevFixPlan>(persona, prompt, 0.1);
  }
}

export class SecurityReviewAgent {
  constructor(private runner: GeminiRunner, private tools: RepoTools) {}

  async run(ctx: TicketContext, gitDiff: string): Promise<SecurityReviewResult> {
    const secSkill = this.tools.loadSkill("security-audit.md");
    const persona =
      "You are the IrisFit Android Security & Quality Review Agent. " +
      "Audit the git diff strictly against the security checklist.";

    const prompt = `
[Security Checklist Skill]
${secSkill}

[Ticket]
${ctx.ticketId}: ${ctx.proposedFix}

[Git Diff]
\`\`\`diff
${gitDiff || "(no changes)"}
\`\`\`

Return JSON:
{
  "approved": boolean,
  "issues": ["specific security/quality issue if not approved, empty if approved"],
  "summary": "1 sentence Korean security review verdict"
}
`;
    return this.runner.generateJson<SecurityReviewResult>(persona, prompt, 0.05);
  }
}

export class DocsAgent {
  constructor(private runner: GeminiRunner, private tools: RepoTools) {}

  async run(plan: PlanSpec, devPlan: DevFixPlan, gitDiff: string): Promise<DocsUpdatePlan> {
    const docsMapping = this.tools.loadSkill("docs-mapping.md");
    const persona =
      "You are the IrisFit Technical Writer (Docs) Agent. " +
      "Keep docs/design/*.md synchronized with verified code changes using minimal surgical edits.";

    const docContexts = (plan.targetDocs || [])
      .filter((d) => d.startsWith("docs/"))
      .slice(0, 2)
      .map((rel) => {
        const content = this.tools.readFileRange(rel, 1, 140);
        return `### DOC: ${rel}\n\`\`\`markdown\n${content}\n\`\`\``;
      })
      .join("\n\n");

    if (!docContexts) {
      return { summary: "문서 동기화 대상 없음", edits: [] };
    }

    const prompt = `
[Docs Mapping Skill]
${docsMapping}

[Verified Change Summary]
${devPlan.summary}

[Git Diff]
\`\`\`diff
${gitDiff.slice(0, 6000)}
\`\`\`

[Candidate Docs]
${docContexts}

Return JSON (only add concise updates if behavior/policy changed; otherwise return empty edits):
{
  "summary": "1 sentence Korean doc sync summary",
  "edits": [
    {
      "filePath": "exact relative doc path",
      "search": "exact verbatim substring (without line number prefixes!)",
      "replace": "updated substring",
      "explanation": "why this doc update is needed"
    }
  ]
}
`;
    return this.runner.generateJson<DocsUpdatePlan>(persona, prompt, 0.1);
  }
}

export class MultiAgentDevOrchestrator {
  private tools: RepoTools;
  private planner: PlannerAgent;
  private architect: ArchitectAgent;
  private dev: DevAgent;
  private security: SecurityReviewAgent;
  private docs: DocsAgent;

  constructor(apiKey: string, repoRoot: string = process.cwd()) {
    this.tools = new RepoTools(repoRoot);
    const runner = new GeminiRunner(apiKey);
    this.planner = new PlannerAgent(runner, this.tools);
    this.architect = new ArchitectAgent(runner, this.tools);
    this.dev = new DevAgent(runner, this.tools);
    this.security = new SecurityReviewAgent(runner, this.tools);
    this.docs = new DocsAgent(runner, this.tools);
  }

  async execute(ctx: TicketContext, runLocalGradleCheck: boolean = false): Promise<MultiAgentReport> {
    console.log(`[Orchestrator] 1/5 PlannerAgent analyzing #${ctx.ticketId}...`);
    const plan = await this.planner.run(ctx);

    console.log(`[Orchestrator] 2/5 ArchitectAgent exploring codebase with tools...`);
    const design = await this.architect.run(ctx, plan);
    console.log(`[Orchestrator] Architect selected files:`, design.targetFiles);

    let feedback: string | undefined;
    let lastDevPlan: DevFixPlan = {
      summary: plan.summary,
      verificationGuide: `앱 실행 후 '${ctx.affectedComponent || "관련 화면"}' 동작을 확인하세요.`,
      edits: []
    };
    const modifiedSet = new Set<string>();
    let totalApplied = 0;
    let securityVerdict: SecurityReviewResult = { approved: true, issues: [], summary: "변경 없음" };

    for (let attempt = 1; attempt <= 3; attempt++) {
      console.log(`[Orchestrator] 3/5 DevAgent attempt ${attempt}/3...`);
      if (attempt > 1) {
        this.tools.resetChanges(["app/", "docs/"]);
        modifiedSet.clear();
        totalApplied = 0;
      }
      lastDevPlan = await this.dev.run(ctx, plan, design, feedback);

      if (lastDevPlan.edits && lastDevPlan.edits.length > 0) {
        const applied = this.tools.applyPatchEdits(lastDevPlan.edits);
        totalApplied += applied.appliedCount;
        applied.modifiedFiles.forEach((f) => modifiedSet.add(f));
        if (applied.errors.length > 0 && applied.appliedCount === 0) {
          feedback = `Patch apply failed: ${applied.errors.join("; ")}. Use exact verbatim substrings.`;
          continue;
        }
      }

      const diff = this.tools.getGitDiff(["app/"]);
      if (runLocalGradleCheck && totalApplied > 0) {
        console.log(`[Orchestrator] Running Gradle compile & unit test self-check...`);
        const gradle = this.tools.runGradleCheck();
        if (!gradle.ok) {
          feedback = `Previous diff:\n${diff.slice(0, 4000)}\n\nGradle verification failed:\n${gradle.output}`;
          if (attempt === 3) {
            console.warn("[Orchestrator] Gradle self-check still failed on attempt 3; reverting broken patch.");
            this.tools.resetChanges(["app/", "docs/"]);
            modifiedSet.clear();
            totalApplied = 0;
          }
          continue;
        }
      }

      console.log(`[Orchestrator] 4/5 SecurityReviewAgent auditing diff...`);
      securityVerdict = await this.security.run(ctx, diff);
      if (securityVerdict.approved) {
        break;
      }
      feedback = `Previous diff:\n${diff.slice(0, 4000)}\n\nSecurity review rejected patch: ${securityVerdict.issues.join("; ")}`;
      if (attempt === 3) {
        this.tools.resetChanges(["app/", "docs/"]);
        modifiedSet.clear();
        totalApplied = 0;
      }
    }

    const docsUpdated: string[] = [];
    if (totalApplied > 0 && securityVerdict.approved) {
      console.log(`[Orchestrator] 5/5 DocsAgent syncing documentation...`);
      const finalDiff = this.tools.getGitDiff(["app/"]);
      const docsPlan = await this.docs.run(plan, lastDevPlan, finalDiff);
      if (docsPlan.edits && docsPlan.edits.length > 0) {
        const docApply = this.tools.applyPatchEdits(docsPlan.edits);
        docApply.modifiedFiles.forEach((f) => docsUpdated.push(f));
      }
    }

    const report: MultiAgentReport = {
      ticketId: ctx.ticketId,
      appliedCount: totalApplied,
      modifiedFiles: Array.from(modifiedSet),
      docsUpdated,
      planSummary: plan.summary,
      designNotes: design.designNotes,
      securitySummary: securityVerdict.summary,
      summary: lastDevPlan.summary || plan.summary,
      verificationGuide: lastDevPlan.verificationGuide
    };

    fs.writeFileSync(path.join(this.tools.repoRoot, "ai_fix_report.json"), JSON.stringify(report, null, 2));
    return report;
  }
}
