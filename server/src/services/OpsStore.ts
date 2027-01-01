import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { google } from "googleapis";
import type { Request, Response, NextFunction } from "express";
import type { OpsTicket } from "../orchestrator/AgentOrchestrator.js";

export interface OpsAuditLog {
  id: string;
  adminEmail: string;
  action: string;
  targetId: string;
  summary: string;
  timestamp: string;
}

export interface OpsBugItem {
  title: string;
  count: number;
  severity: "P0" | "P1" | "P2";
  component: string;
  statusSummary: string;
}

export interface OpsFeatureCluster {
  topic: string;
  count: number;
  sentiment: "POSITIVE" | "NEUTRAL" | "NEGATIVE" | "MIXED";
  sampleQuote: string;
}

export interface OpsImprovementAction {
  id: string;
  title: string;
  priority: "P0" | "P1" | "P2";
  impact: "HIGH" | "MEDIUM" | "LOW";
  effort: "LOW" | "MEDIUM" | "HIGH";
  component: string;
  rationale: string;
  actionPlan: string;
  convertedTicketId?: string;
}

export interface OpsInsightReport {
  id: string;
  periodType: "WEEKLY" | "MONTHLY" | "CUSTOM";
  periodLabel: string;
  rangeStart: string;
  rangeEnd: string;
  createdAt: string;
  createdBy: string;
  stats: {
    total: number;
    resolved: number;
    open: number;
    resolvedRatePct: number;
    bySource: Record<string, number>;
    byCategory: Record<string, number>;
    byLanguage: Record<string, number>;
    bySeverity: Record<string, number>;
  };
  executiveSummary: string;
  topBugs: OpsBugItem[];
  featureClusters: OpsFeatureCluster[];
  improvementRoadmap: OpsImprovementAction[];
  markdownReport: string;
}

export interface AdminPrincipal {
  email: string;
  method: "FIREBASE_ID_TOKEN" | "ADMIN_TOKEN" | "LOCAL_DEV";
}

const DEFAULT_ADMIN_WHITELIST = [
  "scyoun0101@gmail.com",
  "odrimijin07@gmail.com",
  "sizeryoun@gmail.com"
];

export function getAdminWhitelist(): Set<string> {
  const extra = (process.env.ADMIN_EMAILS || "")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  return new Set([...DEFAULT_ADMIN_WHITELIST, ...extra]);
}

function getConfiguredAdminSecret(): string {
  return (process.env.ADMIN_ACCESS_TOKEN || process.env.OPS_CALLBACK_SECRET || "").trim();
}

export function getAdminAuthStatus() {
  const hasSecret = Boolean(getConfiguredAdminSecret());
  const firebaseWebApiKey = (process.env.FIREBASE_WEB_API_KEY || "").trim();
  const firebaseProjectId = (process.env.FIREBASE_PROJECT_ID || process.env.GOOGLE_CLOUD_PROJECT || "").trim();
  const isProd = process.env.NODE_ENV === "production" || Boolean(process.env.K_SERVICE);
  return {
    authRequired: isProd || hasSecret || Boolean(firebaseWebApiKey),
    supportsAdminToken: hasSecret,
    supportsGoogleSignIn: Boolean(firebaseWebApiKey && firebaseProjectId),
    firebaseConfig: firebaseWebApiKey && firebaseProjectId
      ? {
          apiKey: firebaseWebApiKey,
          authDomain: process.env.FIREBASE_AUTH_DOMAIN || `${firebaseProjectId}.firebaseapp.com`,
          projectId: firebaseProjectId
        }
      : null
  };
}

function safeTimingEqual(a: string, b: string): boolean {
  const ba = Buffer.from(a, "utf8");
  const bb = Buffer.from(b, "utf8");
  if (ba.length !== bb.length) return false;
  return crypto.timingSafeEqual(ba, bb);
}

async function verifyFirebaseIdToken(idToken: string): Promise<string | null> {
  const apiKey = (process.env.FIREBASE_WEB_API_KEY || "").trim();
  if (!apiKey || !idToken || idToken.split(".").length !== 3) return null;
  try {
    const resp = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken })
      }
    );
    if (!resp.ok) return null;
    const data: any = await resp.json();
    const user = data?.users?.[0];
    const email = String(user?.email || "").trim().toLowerCase();
    const verified = Boolean(user?.emailVerified);
    if (!email || !verified) return null;
    return getAdminWhitelist().has(email) ? email : null;
  } catch {
    return null;
  }
}

export async function verifyAdminRequest(req: Request): Promise<AdminPrincipal | null> {
  const status = getAdminAuthStatus();
  const authHeader = String(req.headers.authorization || "");
  const bearer = authHeader.toLowerCase().startsWith("bearer ")
    ? authHeader.slice(7).trim()
    : String(req.headers["x-admin-token"] || "").trim();

  const configuredSecret = getConfiguredAdminSecret();
  if (bearer && configuredSecret && safeTimingEqual(bearer, configuredSecret)) {
    const requestedEmail = String(req.headers["x-admin-email"] || "").trim().toLowerCase();
    const email = getAdminWhitelist().has(requestedEmail) ? requestedEmail : DEFAULT_ADMIN_WHITELIST[0];
    return { email, method: "ADMIN_TOKEN" };
  }

  if (bearer) {
    const fbEmail = await verifyFirebaseIdToken(bearer);
    if (fbEmail) {
      return { email: fbEmail, method: "FIREBASE_ID_TOKEN" };
    }
  }

  if (!status.authRequired) {
    return { email: "local-dev@irisfit.app", method: "LOCAL_DEV" };
  }
  return null;
}

export function requireAdminAuth(req: Request, res: Response, next: NextFunction): void {
  verifyAdminRequest(req)
    .then((principal) => {
      if (!principal) {
        res.status(401).json({ error: "Unauthorized: valid admin token or whitelisted Google account required." });
        return;
      }
      (req as any).adminPrincipal = principal;
      next();
    })
    .catch((err) => {
      console.error("[AdminAuth] verification error:", err);
      res.status(500).json({ error: "Admin auth verification failed" });
    });
}

/**
 * Dual-mode Ops persistence:
 * - Uses Google Cloud Firestore REST v1 (via googleapis ADC / FIREBASE_SERVICE_ACCOUNT_JSON) when configured
 * - Gracefully falls back to local JSON files under `server/data/` when Firestore credentials are absent
 */
export class OpsStore {
  private dataDir: string;
  private reportsFilePath: string;
  private auditFilePath: string;
  private projectId: string;
  private firestoreReady: boolean = false;
  private googleAuth: InstanceType<typeof google.auth.GoogleAuth> | null = null;
  private reports: OpsInsightReport[] = [];
  private auditLogs: OpsAuditLog[] = [];

  constructor(dataDir?: string) {
    this.dataDir = dataDir || path.resolve(process.cwd(), "data");
    this.reportsFilePath = path.join(this.dataDir, "ops_reports.json");
    this.auditFilePath = path.join(this.dataDir, "ops_audit_logs.json");
    this.projectId = (
      process.env.FIREBASE_PROJECT_ID ||
      process.env.GOOGLE_CLOUD_PROJECT ||
      ""
    ).trim();

    this.loadLocalFiles();
    this.initFirestore();
  }

  private initFirestore(): void {
    if (!this.projectId) {
      return;
    }
    try {
      const saJson = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
      const authOptions: any = {
        scopes: ["https://www.googleapis.com/auth/datastore"]
      };
      if (saJson && saJson.trim().startsWith("{")) {
        authOptions.credentials = JSON.parse(saJson);
      } else if (!process.env.GOOGLE_APPLICATION_CREDENTIALS && !process.env.K_SERVICE) {
        // Local dev without ADC credentials: keep local JSON mode cleanly
        return;
      }
      this.googleAuth = new google.auth.GoogleAuth(authOptions);
      this.firestoreReady = true;
      console.log(`[OpsStore] Firestore persistence enabled for project: ${this.projectId}`);
    } catch (err: any) {
      console.warn("[OpsStore] Firestore init skipped (using local JSON fallback):", err?.message || err);
    }
  }

  public isFirestoreEnabled(): boolean {
    return this.firestoreReady && this.googleAuth !== null;
  }

  private async getAccessToken(): Promise<string | null> {
    if (!this.googleAuth) return null;
    try {
      const token = await this.googleAuth.getAccessToken();
      return typeof token === "string" ? token : null;
    } catch {
      return null;
    }
  }

  private docUrl(collection: string, docId: string): string {
    return `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(this.projectId)}/databases/(default)/documents/${encodeURIComponent(collection)}/${encodeURIComponent(docId)}`;
  }

  private listUrl(collection: string, pageSize: number): string {
    return `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(this.projectId)}/databases/(default)/documents/${encodeURIComponent(collection)}?pageSize=${pageSize}`;
  }

  private async upsertFirestoreJson(collection: string, docId: string, payload: unknown, updatedAt: string): Promise<void> {
    if (!this.isFirestoreEnabled()) return;
    try {
      const token = await this.getAccessToken();
      if (!token) return;
      const resp = await fetch(this.docUrl(collection, docId), {
        method: "PATCH",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          fields: {
            id: { stringValue: docId },
            updatedAt: { stringValue: updatedAt },
            jsonPayload: { stringValue: JSON.stringify(payload) }
          }
        })
      });
      if (!resp.ok) {
        const body = await resp.text().catch(() => "");
        console.warn(`[OpsStore] Firestore upsert HTTP ${resp.status} (${collection}/${docId}): ${body.slice(0, 140)}`);
      }
    } catch (err: any) {
      console.warn(`[OpsStore] Firestore upsert failed (${collection}/${docId}):`, err?.message || err);
    }
  }

  private async loadFirestoreCollection<T>(collection: string, pageSize: number = 200): Promise<T[]> {
    if (!this.isFirestoreEnabled()) return [];
    try {
      const token = await this.getAccessToken();
      if (!token) return [];
      const resp = await fetch(this.listUrl(collection, pageSize), {
        headers: { "Authorization": `Bearer ${token}` }
      });
      if (!resp.ok) return [];
      const data: any = await resp.json();
      const docs: any[] = data?.documents || [];
      const items: T[] = [];
      for (const doc of docs) {
        const raw = doc?.fields?.jsonPayload?.stringValue;
        if (!raw) continue;
        try {
          items.push(JSON.parse(raw) as T);
        } catch {
          // ignore malformed doc
        }
      }
      return items;
    } catch (err: any) {
      console.warn(`[OpsStore] Firestore list failed (${collection}):`, err?.message || err);
      return [];
    }
  }

  private loadLocalFiles(): void {
    try {
      if (fs.existsSync(this.reportsFilePath)) {
        this.reports = JSON.parse(fs.readFileSync(this.reportsFilePath, "utf8")) as OpsInsightReport[];
      }
    } catch {
      this.reports = [];
    }
    try {
      if (fs.existsSync(this.auditFilePath)) {
        this.auditLogs = JSON.parse(fs.readFileSync(this.auditFilePath, "utf8")) as OpsAuditLog[];
      }
    } catch {
      this.auditLogs = [];
    }
  }

  private saveLocalFile(filePath: string, data: unknown): void {
    try {
      fs.mkdirSync(this.dataDir, { recursive: true });
      fs.writeFileSync(filePath, JSON.stringify(data, null, 2), "utf8");
    } catch (err) {
      console.warn(`[OpsStore] Local save failed (${filePath}):`, err);
    }
  }

  public async hydrateFromFirestore(): Promise<{ tickets: OpsTicket[] }> {
    if (!this.isFirestoreEnabled()) {
      return { tickets: [] };
    }
    const [remoteTickets, remoteReports, remoteLogs] = await Promise.all([
      this.loadFirestoreCollection<OpsTicket>("ops_tickets", 300),
      this.loadFirestoreCollection<OpsInsightReport>("ops_reports", 50),
      this.loadFirestoreCollection<OpsAuditLog>("ops_audit_logs", 100)
    ]);

    if (remoteReports.length > 0) {
      const merged = new Map<string, OpsInsightReport>();
      for (const r of [...this.reports, ...remoteReports]) merged.set(r.id, r);
      this.reports = Array.from(merged.values()).sort((a, b) => b.createdAt.localeCompare(a.createdAt));
      this.saveLocalFile(this.reportsFilePath, this.reports);
    }
    if (remoteLogs.length > 0) {
      const merged = new Map<string, OpsAuditLog>();
      for (const l of [...this.auditLogs, ...remoteLogs]) merged.set(l.id, l);
      this.auditLogs = Array.from(merged.values())
        .sort((a, b) => b.timestamp.localeCompare(a.timestamp))
        .slice(0, 200);
      this.saveLocalFile(this.auditFilePath, this.auditLogs);
    }
    return { tickets: remoteTickets };
  }

  public syncTicket(ticket: OpsTicket): void {
    void this.upsertFirestoreJson("ops_tickets", ticket.id, ticket, ticket.updatedAt || new Date().toISOString());
  }

  public listReports(): OpsInsightReport[] {
    return this.reports.slice().sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }

  public getReport(id: string): OpsInsightReport | undefined {
    return this.reports.find((r) => r.id === id);
  }

  public saveReport(report: OpsInsightReport): void {
    const idx = this.reports.findIndex((r) => r.id === report.id);
    if (idx >= 0) {
      this.reports[idx] = report;
    } else {
      this.reports.unshift(report);
    }
    this.reports = this.reports.slice(0, 60);
    this.saveLocalFile(this.reportsFilePath, this.reports);
    void this.upsertFirestoreJson("ops_reports", report.id, report, report.createdAt);
  }

  public listAuditLogs(limit: number = 60): OpsAuditLog[] {
    return this.auditLogs
      .slice()
      .sort((a, b) => b.timestamp.localeCompare(a.timestamp))
      .slice(0, limit);
  }

  public recordAudit(adminEmail: string, action: string, targetId: string, summary: string): OpsAuditLog {
    const entry: OpsAuditLog = {
      id: `AUD-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      adminEmail,
      action,
      targetId,
      summary,
      timestamp: new Date().toISOString()
    };
    this.auditLogs.unshift(entry);
    this.auditLogs = this.auditLogs.slice(0, 200);
    this.saveLocalFile(this.auditFilePath, this.auditLogs);
    void this.upsertFirestoreJson("ops_audit_logs", entry.id, entry, entry.timestamp);
    return entry;
  }
}
