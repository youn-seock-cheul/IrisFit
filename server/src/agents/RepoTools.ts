import fs from "node:fs";
import path from "node:path";
import { execSync } from "node:child_process";

export interface PatchEdit {
  filePath: string;
  search: string;
  replace: string;
  explanation?: string;
}

export class RepoTools {
  readonly repoRoot: string;

  constructor(repoRoot: string = process.cwd()) {
    this.repoRoot = path.resolve(repoRoot);
  }

  private resolveSafe(relPath: string): string | null {
    const cleaned = relPath.replace(/\\/g, "/").replace(/^\/+/, "");
    const abs = path.resolve(this.repoRoot, cleaned);
    if (!abs.startsWith(this.repoRoot)) return null;
    return abs;
  }

  loadSkill(skillFileName: string): string {
    const candidates = [
      path.join(this.repoRoot, "server", "skills", skillFileName),
      path.join(this.repoRoot, "skills", skillFileName)
    ];
    for (const p of candidates) {
      if (fs.existsSync(p)) {
        return fs.readFileSync(p, "utf8");
      }
    }
    return "";
  }

  findFiles(query: string, subDir: string = "app/src"): string[] {
    const base = this.resolveSafe(subDir);
    if (!base || !fs.existsSync(base)) return [];
    const q = query.trim().toLowerCase();
    const matches: string[] = [];

    const walk = (dir: string) => {
      if (matches.length >= 30) return;
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) {
          if (entry.name === "build" || entry.name === ".git" || entry.name === "node_modules") continue;
          walk(full);
        } else {
          const rel = path.relative(this.repoRoot, full).replace(/\\/g, "/");
          if (!q || rel.toLowerCase().includes(q)) {
            matches.push(rel);
          }
        }
      }
    };

    walk(base);
    return matches;
  }

  grepCode(pattern: string, subDir: string = "app/src"): string[] {
    const base = this.resolveSafe(subDir);
    if (!base || !fs.existsSync(base)) return [];
    let regex: RegExp;
    try {
      regex = new RegExp(pattern, "i");
    } catch {
      regex = new RegExp(pattern.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"), "i");
    }

    const hits: string[] = [];
    const walk = (dir: string) => {
      if (hits.length >= 60) return;
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) {
          if (entry.name === "build" || entry.name === ".git" || entry.name === "node_modules") continue;
          walk(full);
        } else if (/\.(kt|kts|md|xml)$/i.test(entry.name)) {
          const lines = fs.readFileSync(full, "utf8").split(/\r?\n/);
          const rel = path.relative(this.repoRoot, full).replace(/\\/g, "/");
          let fileHits = 0;
          for (let i = 0; i < lines.length; i++) {
            if (regex.test(lines[i])) {
              hits.push(`${rel}:${i + 1}: ${lines[i].trim().slice(0, 140)}`);
              fileHits++;
              if (hits.length >= 60) return;
              if (fileHits >= 6) break;
            }
          }
        }
      }
    };

    walk(base);
    return hits;
  }

  readFileRange(relPath: string, startLine: number = 1, endLine: number = 200): string {
    const abs = this.resolveSafe(relPath);
    if (!abs || !fs.existsSync(abs)) return `[Error] File not found: ${relPath}`;
    const lines = fs.readFileSync(abs, "utf8").split(/\r?\n/);
    const start = Math.max(1, startLine);
    const end = Math.min(lines.length, Math.max(start, endLine));
    const slice = lines.slice(start - 1, end).map((l, idx) => `${start + idx}: ${l}`);
    return slice.join("\n").slice(0, 18000);
  }

  private isProtectedMonetizationPath(relPath: string): boolean {
    const normalized = relPath.replace(/\\/g, "/").toLowerCase();
    return (
      normalized.includes("/billing/") ||
      normalized.includes("entitlement") ||
      normalized.includes("subscription") ||
      normalized.includes("paywall") ||
      normalized.includes("annualplan")
    );
  }

  applyPatchEdits(edits: PatchEdit[]): { appliedCount: number; modifiedFiles: string[]; errors: string[] } {
    const modifiedFiles = new Set<string>();
    const errors: string[] = [];
    let appliedCount = 0;

    for (const edit of edits) {
      if (this.isProtectedMonetizationPath(edit.filePath)) {
        errors.push(`BLOCKED: Monetization/billing/subscription file cannot be modified by DevAgent: ${edit.filePath}`);
        continue;
      }
      const abs = this.resolveSafe(edit.filePath);
      if (!abs || !fs.existsSync(abs)) {
        errors.push(`File not found: ${edit.filePath}`);
        continue;
      }
      const rawOriginal = fs.readFileSync(abs, "utf8");
      const hasCrLf = rawOriginal.includes("\r\n");
      const normalizedOrig = rawOriginal.replace(/\r\n/g, "\n");
      const normalizedSearch = (edit.search || "").replace(/\r\n/g, "\n");
      const normalizedReplace = (edit.replace || "").replace(/\r\n/g, "\n");

      if (!normalizedSearch || !normalizedOrig.includes(normalizedSearch)) {
        errors.push(`Search block not found in ${edit.filePath}`);
        continue;
      }
      const updatedNorm = normalizedOrig.replace(normalizedSearch, normalizedReplace);
      if (updatedNorm !== normalizedOrig) {
        const finalContent = hasCrLf ? updatedNorm.replace(/\n/g, "\r\n") : updatedNorm;
        fs.writeFileSync(abs, finalContent, "utf8");
        modifiedFiles.add(edit.filePath.replace(/\\/g, "/"));
        appliedCount += 1;
      }
    }

    return { appliedCount, modifiedFiles: Array.from(modifiedFiles), errors };
  }

  getGitDiff(paths: string[] = ["app/", "docs/"]): string {
    try {
      const target = paths.join(" ");
      const diff = execSync(`git diff -- ${target}`, { cwd: this.repoRoot, encoding: "utf8" });
      return diff.length > 16000 ? diff.slice(0, 16000) + "\n... [diff truncated]" : diff;
    } catch (err: any) {
      return String(err?.message || err);
    }
  }

  resetChanges(paths: string[] = ["app/", "docs/"]): void {
    try {
      const target = paths.join(" ");
      execSync(`git checkout -- ${target}`, { cwd: this.repoRoot, stdio: "ignore" });
    } catch (err) {
      console.warn("[RepoTools] resetChanges failed:", err);
    }
  }

  runGradleCheck(tasks: string = ":app:testDebugUnitTest :app:verifyReleaseBoundary :app:compileReleaseKotlin"): {
    ok: boolean;
    output: string;
  } {
    const gradlew = process.platform === "win32" ? "gradlew.bat" : "./gradlew";
    try {
      const out = execSync(`${gradlew} ${tasks} --no-daemon`, {
        cwd: this.repoRoot,
        encoding: "utf8",
        stdio: ["ignore", "pipe", "pipe"]
      });
      return { ok: true, output: out.split(/\r?\n/).slice(-40).join("\n") };
    } catch (err: any) {
      const combined = `${err?.stdout || ""}\n${err?.stderr || ""}`.trim();
      const tail = combined.split(/\r?\n/).slice(-100).join("\n");
      return { ok: false, output: tail.slice(-8000) };
    }
  }
}
