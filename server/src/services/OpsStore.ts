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

export interface OpsUserSummary {
  uid: string;
  emailMasked: string;
  appLang: string;
  countryCode: string;
  appVersionCode: number;
  appVersionName: string;
  subscriptionStatus: string;
  activeBasePlanId: string;
  eyeBatteryScore: number;
  totalRests: number;
  totalGymSessions: number;
  totalCheckups: number;
  streakDays: number;
  fontScaleStep: string;
  colorTone: string;
  lumiFriendsCount: number;
  outingModeEnabled: boolean;
  geminiNanoState: string;
  deviceManufacturer: string;
  deviceModel: string;
  sdkInt: number;
  lastActiveAt: string;
}

export interface OpsChurnReason {
  id: string;
  uid?: string;
  eventType: "CANCEL_SUBSCRIPTION" | "DELETE_DATA" | "OTHER";
  reasonCode: "PRICE" | "LOW_USAGE" | "MISSING_FEATURE" | "BUG_OR_UX" | "OTHER";
  comment: string;
  koTranslation?: string;
  appLang: string;
  countryCode: string;
  subscriptionStatus: string;
  activeBasePlanId: string;
  daysUsed: number;
  eyeBatteryScore: number;
  totalRests: number;
  totalGymSessions: number;
  createdAt: string;
}

export interface OpsExpenseItem {
  id: string;
  month: string; // YYYY-MM
  category: "CLOUD" | "AI_API" | "ADS_GOOGLE" | "ADS_SNS" | "ETC";
  title: string;
  amountKrw: number;
  amountUsd: number;
  note?: string;
  createdBy: string;
  createdAt: string;
}

export interface OpsConversionAction {
  id: string;
  title: string;
  priority: "P0" | "P1" | "P2";
  expectedImpact: string;
  component: string;
  detail: string;
  convertedTicketId?: string;
}

export interface OpsConversionInsight {
  id: string;
  createdAt: string;
  createdBy: string;
  headline: string;
  summary: string;
  conversionFindings: string[];
  churnFindings: string[];
  actionPlans: OpsConversionAction[];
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
  private churnFilePath: string;
  private expensesFilePath: string;
  private conversionInsightsFilePath: string;
  private projectId: string;
  private firestoreReady: boolean = false;
  private googleAuth: InstanceType<typeof google.auth.GoogleAuth> | null = null;
  private reports: OpsInsightReport[] = [];
  private auditLogs: OpsAuditLog[] = [];
  private churnReasons: OpsChurnReason[] = [];
  private expenses: OpsExpenseItem[] = [];
  private conversionInsights: OpsConversionInsight[] = [];
  private cachedUsers: { fetchedAt: number; users: OpsUserSummary[]; source: "firestore" | "empty_local" } | null = null;

  constructor(dataDir?: string) {
    this.dataDir = dataDir || path.resolve(process.cwd(), "data");
    this.reportsFilePath = path.join(this.dataDir, "ops_reports.json");
    this.auditFilePath = path.join(this.dataDir, "ops_audit_logs.json");
    this.churnFilePath = path.join(this.dataDir, "ops_churn_reasons.json");
    this.expensesFilePath = path.join(this.dataDir, "ops_expenses.json");
    this.conversionInsightsFilePath = path.join(this.dataDir, "ops_conversion_insights.json");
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

  private async deleteFirestoreDoc(collection: string, docId: string): Promise<void> {
    if (!this.isFirestoreEnabled()) return;
    try {
      const token = await this.getAccessToken();
      if (!token) return;
      await fetch(this.docUrl(collection, docId), {
        method: "DELETE",
        headers: { "Authorization": `Bearer ${token}` }
      });
    } catch (err: any) {
      console.warn(`[OpsStore] Firestore delete failed (${collection}/${docId}):`, err?.message || err);
    }
  }

  private parseFirestoreValue(val: any): any {
    if (!val || typeof val !== "object") return undefined;
    if (val.stringValue !== undefined) return String(val.stringValue);
    if (val.integerValue !== undefined) return Number(val.integerValue);
    if (val.doubleValue !== undefined) return Number(val.doubleValue);
    if (val.booleanValue !== undefined) return Boolean(val.booleanValue);
    if (val.timestampValue !== undefined) return String(val.timestampValue);
    if (val.nullValue !== undefined) return null;
    if (val.mapValue?.fields) {
      const out: Record<string, any> = {};
      for (const [k, v] of Object.entries(val.mapValue.fields)) {
        out[k] = this.parseFirestoreValue(v);
      }
      return out;
    }
    if (val.arrayValue?.values) {
      return (val.arrayValue.values as any[]).map((item) => this.parseFirestoreValue(item));
    }
    return undefined;
  }

  private parseFirestoreDocFields(doc: any): { docId: string; fields: Record<string, any> } {
    const name = String(doc?.name || "");
    const docId = name.split("/").pop() || "";
    const out: Record<string, any> = {};
    const rawFields = doc?.fields || {};
    for (const [k, v] of Object.entries(rawFields)) {
      out[k] = this.parseFirestoreValue(v);
    }
    if (doc?.updateTime && !out._updateTime) {
      out._updateTime = String(doc.updateTime);
    }
    return { docId, fields: out };
  }

  private maskEmail(rawEmail: string): string {
    const s = (rawEmail || "").trim();
    const at = s.indexOf("@");
    if (at <= 0) return s ? "***" : "-";
    const local = s.slice(0, at);
    const domain = s.slice(at + 1);
    const visible = local.slice(0, Math.min(3, local.length));
    return `${visible}***@${domain}`;
  }

  private async loadRawFirestoreCollection(collection: string, pageSize: number = 200): Promise<any[]> {
    if (!this.isFirestoreEnabled()) return [];
    try {
      const token = await this.getAccessToken();
      if (!token) return [];
      const resp = await fetch(this.listUrl(collection, pageSize), {
        headers: { "Authorization": `Bearer ${token}` }
      });
      if (!resp.ok) return [];
      const data: any = await resp.json();
      return Array.isArray(data?.documents) ? data.documents : [];
    } catch (err: any) {
      console.warn(`[OpsStore] Firestore raw list failed (${collection}):`, err?.message || err);
      return [];
    }
  }

  public async listAppUsersFromFirestore(forceRefresh: boolean = false): Promise<{
    users: OpsUserSummary[];
    source: "firestore" | "empty_local";
  }> {
    if (!this.isFirestoreEnabled()) {
      return { users: [], source: "empty_local" };
    }
    const now = Date.now();
    if (!forceRefresh && this.cachedUsers && now - this.cachedUsers.fetchedAt < 30_000) {
      return { users: this.cachedUsers.users, source: this.cachedUsers.source };
    }
    const docs = await this.loadRawFirestoreCollection("users", 300);
    const users: OpsUserSummary[] = docs.map((doc) => {
      const { docId, fields } = this.parseFirestoreDocFields(doc);
      return {
        uid: docId,
        emailMasked: this.maskEmail(String(fields.email || "")),
        appLang: String(fields.appLang || "ko").toLowerCase().slice(0, 8),
        countryCode: String(fields.countryCode || "ZZ").toUpperCase().slice(0, 8),
        appVersionCode: Number(fields.appVersionCode || 0),
        appVersionName: String(fields.appVersionName || "-"),
        subscriptionStatus: String(fields.subscriptionStatus || "NONE").toUpperCase(),
        activeBasePlanId: String(fields.activeBasePlanId || "none").toLowerCase(),
        eyeBatteryScore: Number(fields.eyeBatteryScore ?? 0),
        totalRests: Number(fields.totalRests ?? 0),
        totalGymSessions: Number(fields.totalGymSessions ?? 0),
        totalCheckups: Number(fields.totalCheckups ?? 0),
        streakDays: Number(fields.streakDays ?? 0),
        fontScaleStep: String(fields.fontScaleStep || "NORMAL").toUpperCase(),
        colorTone: String(fields.colorTone || "WHITE").toUpperCase(),
        lumiFriendsCount: Number(fields.lumiFriendsCount ?? 0),
        outingModeEnabled: Boolean(fields.outingModeEnabled),
        geminiNanoState: String(fields.geminiNanoState || "UNKNOWN"),
        deviceManufacturer: String(fields.deviceManufacturer || "-"),
        deviceModel: String(fields.deviceModel || "-"),
        sdkInt: Number(fields.sdkInt ?? 0),
        lastActiveAt: String(fields.lastActiveAt || fields._updateTime || "")
      };
    });
    users.sort((a, b) => (b.lastActiveAt || "").localeCompare(a.lastActiveAt || ""));
    this.cachedUsers = { fetchedAt: now, users, source: "firestore" };
    return { users, source: "firestore" };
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
    try {
      if (fs.existsSync(this.churnFilePath)) {
        this.churnReasons = JSON.parse(fs.readFileSync(this.churnFilePath, "utf8")) as OpsChurnReason[];
      }
    } catch {
      this.churnReasons = [];
    }
    try {
      if (fs.existsSync(this.expensesFilePath)) {
        this.expenses = JSON.parse(fs.readFileSync(this.expensesFilePath, "utf8")) as OpsExpenseItem[];
      }
    } catch {
      this.expenses = [];
    }
    try {
      if (fs.existsSync(this.conversionInsightsFilePath)) {
        this.conversionInsights = JSON.parse(fs.readFileSync(this.conversionInsightsFilePath, "utf8")) as OpsConversionInsight[];
      }
    } catch {
      this.conversionInsights = [];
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
    const [remoteTickets, remoteReports, remoteLogs, rawChurnDocs, remoteExpenses, remoteConvInsights] = await Promise.all([
      this.loadFirestoreCollection<OpsTicket>("ops_tickets", 300),
      this.loadFirestoreCollection<OpsInsightReport>("ops_reports", 50),
      this.loadFirestoreCollection<OpsAuditLog>("ops_audit_logs", 100),
      this.loadRawFirestoreCollection("ops_churn_reasons", 200),
      this.loadFirestoreCollection<OpsExpenseItem>("ops_expenses", 200),
      this.loadFirestoreCollection<OpsConversionInsight>("ops_conversion_insights", 30)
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
    if (rawChurnDocs.length > 0) {
      const parsedChurn: OpsChurnReason[] = [];
      for (const doc of rawChurnDocs) {
        const { docId, fields } = this.parseFirestoreDocFields(doc);
        if (typeof fields.jsonPayload === "string") {
          try {
            parsedChurn.push(JSON.parse(fields.jsonPayload) as OpsChurnReason);
            continue;
          } catch {
            // fallback to native fields
          }
        }
        const ev = String(fields.eventType || "CANCEL_SUBSCRIPTION").toUpperCase();
        const rc = String(fields.reasonCode || "OTHER").toUpperCase();
        parsedChurn.push({
          id: docId || `CHN-${Date.now()}`,
          uid: fields.uid ? String(fields.uid) : undefined,
          eventType: (["CANCEL_SUBSCRIPTION", "DELETE_DATA", "OTHER"].includes(ev) ? ev : "OTHER") as OpsChurnReason["eventType"],
          reasonCode: (["PRICE", "LOW_USAGE", "MISSING_FEATURE", "BUG_OR_UX", "OTHER"].includes(rc) ? rc : "OTHER") as OpsChurnReason["reasonCode"],
          comment: String(fields.comment || ""),
          koTranslation: fields.koTranslation ? String(fields.koTranslation) : undefined,
          appLang: String(fields.appLang || "ko").toLowerCase(),
          countryCode: String(fields.countryCode || "ZZ").toUpperCase(),
          subscriptionStatus: String(fields.subscriptionStatus || "NONE"),
          activeBasePlanId: String(fields.activeBasePlanId || "none"),
          daysUsed: Number(fields.daysUsed ?? 0),
          eyeBatteryScore: Number(fields.eyeBatteryScore ?? 0),
          totalRests: Number(fields.totalRests ?? 0),
          totalGymSessions: Number(fields.totalGymSessions ?? 0),
          createdAt: String(fields.createdAt || fields._updateTime || new Date().toISOString())
        });
      }
      const merged = new Map<string, OpsChurnReason>();
      for (const c of [...this.churnReasons, ...parsedChurn]) merged.set(c.id, c);
      this.churnReasons = Array.from(merged.values())
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
        .slice(0, 500);
      this.saveLocalFile(this.churnFilePath, this.churnReasons);
    }
    if (remoteExpenses.length > 0) {
      const merged = new Map<string, OpsExpenseItem>();
      for (const e of [...this.expenses, ...remoteExpenses]) merged.set(e.id, e);
      this.expenses = Array.from(merged.values()).sort((a, b) => b.month.localeCompare(a.month) || b.createdAt.localeCompare(a.createdAt));
      this.saveLocalFile(this.expensesFilePath, this.expenses);
    }
    if (remoteConvInsights.length > 0) {
      const merged = new Map<string, OpsConversionInsight>();
      for (const ci of [...this.conversionInsights, ...remoteConvInsights]) merged.set(ci.id, ci);
      this.conversionInsights = Array.from(merged.values()).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).slice(0, 30);
      this.saveLocalFile(this.conversionInsightsFilePath, this.conversionInsights);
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

  public listChurnReasons(): OpsChurnReason[] {
    return this.churnReasons.slice().sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }

  public addChurnReason(input: Omit<OpsChurnReason, "id" | "createdAt"> & { id?: string; createdAt?: string }): OpsChurnReason {
    const entry: OpsChurnReason = {
      id: input.id || `CHN-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      uid: input.uid,
      eventType: input.eventType,
      reasonCode: input.reasonCode,
      comment: input.comment.slice(0, 400),
      koTranslation: input.koTranslation,
      appLang: input.appLang || "ko",
      countryCode: input.countryCode || "ZZ",
      subscriptionStatus: input.subscriptionStatus || "NONE",
      activeBasePlanId: input.activeBasePlanId || "none",
      daysUsed: Math.max(0, Number(input.daysUsed || 0)),
      eyeBatteryScore: Math.max(0, Math.min(100, Number(input.eyeBatteryScore || 0))),
      totalRests: Math.max(0, Number(input.totalRests || 0)),
      totalGymSessions: Math.max(0, Number(input.totalGymSessions || 0)),
      createdAt: input.createdAt || new Date().toISOString()
    };
    this.churnReasons.unshift(entry);
    this.churnReasons = this.churnReasons.slice(0, 500);
    this.saveLocalFile(this.churnFilePath, this.churnReasons);
    void this.upsertFirestoreJson("ops_churn_reasons", entry.id, entry, entry.createdAt);
    return entry;
  }

  public updateChurnTranslation(id: string, koTranslation: string): OpsChurnReason | undefined {
    const item = this.churnReasons.find((c) => c.id === id);
    if (!item) return undefined;
    item.koTranslation = koTranslation;
    this.saveLocalFile(this.churnFilePath, this.churnReasons);
    void this.upsertFirestoreJson("ops_churn_reasons", item.id, item, new Date().toISOString());
    return item;
  }

  public listExpenses(year?: string): OpsExpenseItem[] {
    const all = this.expenses.slice().sort((a, b) => b.month.localeCompare(a.month) || b.createdAt.localeCompare(a.createdAt));
    if (!year || year === "ALL") return all;
    return all.filter((e) => e.month.startsWith(`${year}-`));
  }

  public addExpense(input: Omit<OpsExpenseItem, "id" | "createdAt">): OpsExpenseItem {
    const item: OpsExpenseItem = {
      id: `EXP-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      month: input.month,
      category: input.category,
      title: input.title.slice(0, 120),
      amountKrw: Math.max(0, Math.round(Number(input.amountKrw || 0))),
      amountUsd: Math.max(0, Number(Number(input.amountUsd || 0).toFixed(2))),
      note: input.note ? input.note.slice(0, 240) : undefined,
      createdBy: input.createdBy,
      createdAt: new Date().toISOString()
    };
    this.expenses.unshift(item);
    this.expenses = this.expenses.slice(0, 500);
    this.saveLocalFile(this.expensesFilePath, this.expenses);
    void this.upsertFirestoreJson("ops_expenses", item.id, item, item.createdAt);
    return item;
  }

  public deleteExpense(id: string): boolean {
    const before = this.expenses.length;
    this.expenses = this.expenses.filter((e) => e.id !== id);
    if (this.expenses.length === before) return false;
    this.saveLocalFile(this.expensesFilePath, this.expenses);
    void this.deleteFirestoreDoc("ops_expenses", id);
    return true;
  }

  public listConversionInsights(): OpsConversionInsight[] {
    return this.conversionInsights.slice().sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }

  public getConversionInsight(id: string): OpsConversionInsight | undefined {
    return this.conversionInsights.find((i) => i.id === id);
  }

  public saveConversionInsight(insight: OpsConversionInsight): void {
    const idx = this.conversionInsights.findIndex((i) => i.id === insight.id);
    if (idx >= 0) this.conversionInsights[idx] = insight;
    else this.conversionInsights.unshift(insight);
    this.conversionInsights = this.conversionInsights.slice(0, 30);
    this.saveLocalFile(this.conversionInsightsFilePath, this.conversionInsights);
    void this.upsertFirestoreJson("ops_conversion_insights", insight.id, insight, insight.createdAt);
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
