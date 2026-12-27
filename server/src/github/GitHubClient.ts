import { Octokit } from "@octokit/rest";

export interface FixWorkflowParams {
  ticketId: string;
  summary: string;
  affectedComponent: string;
  rootCause: string;
  proposedFix: string;
  callbackUrl?: string;
}

export class GitHubClient {
  private octokit: Octokit;
  private owner: string;
  private repo: string;
  private baseBranch: string;

  constructor(token: string, owner: string, repo: string, baseBranch: string = "main") {
    this.octokit = new Octokit({ auth: token });
    this.owner = owner;
    this.repo = repo;
    this.baseBranch = baseBranch;
  }

  async triggerFixWorkflow(params: FixWorkflowParams): Promise<boolean> {
    try {
      await this.octokit.actions.createWorkflowDispatch({
        owner: this.owner,
        repo: this.repo,
        workflow_id: "ai_dev_fix.yml",
        ref: this.baseBranch,
        inputs: {
          ticket_id: params.ticketId,
          affected_component: params.affectedComponent.slice(0, 200),
          root_cause: params.rootCause.slice(0, 500),
          proposed_fix: params.proposedFix.slice(0, 500),
          summary: params.summary.slice(0, 500),
          base_branch: this.baseBranch,
          callback_url: params.callbackUrl || ""
        }
      });
      console.log(`[GitHubClient] Dispatched ai_dev_fix.yml for ticket #${params.ticketId}`);
      return true;
    } catch (error) {
      console.error(`[GitHubClient] Failed to trigger ai_dev_fix.yml for ticket #${params.ticketId}:`, error);
      return false;
    }
  }

  async mergePullRequest(prNumber: number, ticketId: string): Promise<boolean> {
    try {
      await this.octokit.pulls.merge({
        owner: this.owner,
        repo: this.repo,
        pull_number: prNumber,
        commit_title: `fix(ops): merge #${ticketId} (PR #${prNumber})`,
        merge_method: "squash"
      });
      console.log(`[GitHubClient] Merged PR #${prNumber} for ticket #${ticketId}`);
      return true;
    } catch (error) {
      console.error(`[GitHubClient] Failed to merge PR #${prNumber}:`, error);
      return false;
    }
  }

  async triggerReleaseWorkflow(track: "internal" | "alpha" | "beta" | "production" = "production"): Promise<boolean> {
    try {
      await this.octokit.actions.createWorkflowDispatch({
        owner: this.owner,
        repo: this.repo,
        workflow_id: "deploy_internal.yml",
        ref: this.baseBranch,
        inputs: {
          release_track: track
        }
      });
      console.log(`[GitHubClient] Dispatched deploy_internal.yml (track=${track})`);
      return true;
    } catch (error) {
      console.error("[GitHubClient] Failed to trigger deploy_internal.yml:", error);
      return false;
    }
  }

  async createIssue(title: string, body: string, labels: string[] = ["bug", "ai-ops"]): Promise<number | null> {
    try {
      const response = await this.octokit.issues.create({
        owner: this.owner,
        repo: this.repo,
        title,
        body,
        labels
      });
      return response.data.number;
    } catch (error) {
      console.error("[GitHubClient] Failed to create GitHub issue:", error);
      return null;
    }
  }
}
