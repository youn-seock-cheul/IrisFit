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

export interface OpsTelegramLog {
  id: string;
  direction: "OUTGOING" | "INCOMING_ACTION";
  ticketId?: string;
  action?: string;
  actor?: string;
  text: string;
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
  isTestBot?: boolean;
  botReason?: string;
}

const TEST_BOT_DEVICE_PATTERN =
  /sdk_gphone|emulator|generic|goldfish|ranchu|cuttlefish|vbox|genymotion|android sdk built for|robolectric|test-keys/i;

export function classifyTestBotUser(u: Pick<OpsUserSummary, "deviceManufacturer" | "deviceModel">): {
  isTestBot: boolean;
  botReason?: string;
} {
  const deviceSig = `${u.deviceManufacturer || ""} ${u.deviceModel || ""}`.trim();
  if (deviceSig && TEST_BOT_DEVICE_PATTERN.test(deviceSig)) {
    return {
      isTestBot: true,
      botReason: `Google Play / 에뮬레이터 테스트 기기 (${deviceSig})`
    };
  }
  return { isTestBot: false };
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

export interface OpsKillSwitches {
  enableLumiCloudChat: boolean;
  enableGlobalCheer: boolean;
  enableOutingMode: boolean;
  enableChurnSurvey: boolean;
}

export interface OpsRemoteConfig {
  version: number;
  minVersionCode: number;
  recommendedVersionCode: number;
  playStoreUrl: string;
  maintenanceMode: boolean;
  maintenanceMessages: Record<string, string>;
  killSwitches: OpsKillSwitches;
  dailyCloudAiLimit: number;
  updatedAt: string;
  updatedBy: string;
  changeNote: string;
}

export interface OpsConfigSnapshot {
  id: string;
  savedAt: string;
  savedBy: string;
  changeNote: string;
  config: OpsRemoteConfig;
}

export interface OpsAnnouncement {
  id: string;
  active: boolean;
  style: "BANNER" | "MODAL";
  targetSegment: "ALL" | "TRIAL" | "PAID" | "FREE";
  targetLangs: string[];
  minVersionCode: number;
  maxVersionCode: number;
  titles: Record<string, string>;
  bodies: Record<string, string>;
  ctaUrl?: string;
  ctaLabels?: Record<string, string>;
  startsAt?: string;
  endsAt?: string;
  createdAt: string;
  createdBy: string;
}

export interface OpsCompPass {
  id: string;
  targetEmail: string;
  targetUid?: string;
  days: number;
  expiresAt: string;
  reason: string;
  active: boolean;
  grantedBy: string;
  grantedAt: string;
}

export const DEFAULT_REMOTE_CONFIG: OpsRemoteConfig = {
  version: 1,
  minVersionCode: 0,
  recommendedVersionCode: 0,
  playStoreUrl: "https://play.google.com/store/apps/details?id=com.irisfit.app",
  maintenanceMode: false,
  maintenanceMessages: {
    ko: "보다 안정적인 눈 케어 서비스를 위해 잠시 점검 중입니다. 잠시 후 다시 이용해 주세요.",
    en: "IrisFit is undergoing brief maintenance for better eye care. Please check back shortly.",
    ja: "より安定したサービスのためメンテナンス中です。しばらくしてから再度お試しください。",
    es: "IrisFit está en mantenimiento breve para mejorar el servicio. Vuelve a intentarlo pronto.",
    zh: "IrisFit 正在进行短暂维护以提供更稳定的护眼体验，请稍后再试。",
    fr: "IrisFit est en courte maintenance pour améliorer le service. Veuillez réessayer bientôt."
  },
  killSwitches: {
    enableLumiCloudChat: true,
    enableGlobalCheer: true,
    enableOutingMode: true,
    enableChurnSurvey: true
  },
  dailyCloudAiLimit: 30,
  updatedAt: new Date(0).toISOString(),
  updatedBy: "system",
  changeNote: "초기 기본값"
};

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
  private remoteConfigFilePath: string;
  private configHistoryFilePath: string;
  private announcementsFilePath: string;
  private compPassesFilePath: string;
  private opsUsersFilePath: string;
  private telegramLogsFilePath: string;
  private projectId: string;
  private firestoreReady: boolean = false;
  private firestoreLastError: string | null = null;
  private firestoreServiceAccountEmail: string | null = null;
  private googleAuth: InstanceType<typeof google.auth.GoogleAuth> | null = null;
  private reports: OpsInsightReport[] = [];
  private auditLogs: OpsAuditLog[] = [];
  private churnReasons: OpsChurnReason[] = [];
  private expenses: OpsExpenseItem[] = [];
  private conversionInsights: OpsConversionInsight[] = [];
  private remoteConfig: OpsRemoteConfig = structuredClone(DEFAULT_REMOTE_CONFIG);
  private configHistory: OpsConfigSnapshot[] = [];
  private announcements: OpsAnnouncement[] = [];
  private compPasses: OpsCompPass[] = [];
  private opsUsers: Map<string, OpsUserSummary> = new Map();
  private telegramLogs: OpsTelegramLog[] = [];
  private cachedUsers: { fetchedAt: number; users: OpsUserSummary[]; source: "firestore" | "telemetry_local" } | null = null;

  constructor(dataDir?: string) {
    this.dataDir = dataDir || path.resolve(process.cwd(), "data");
    this.reportsFilePath = path.join(this.dataDir, "ops_reports.json");
    this.auditFilePath = path.join(this.dataDir, "ops_audit_logs.json");
    this.churnFilePath = path.join(this.dataDir, "ops_churn_reasons.json");
    this.expensesFilePath = path.join(this.dataDir, "ops_expenses.json");
    this.conversionInsightsFilePath = path.join(this.dataDir, "ops_conversion_insights.json");
    this.remoteConfigFilePath = path.join(this.dataDir, "ops_remote_config.json");
    this.configHistoryFilePath = path.join(this.dataDir, "ops_config_history.json");
    this.announcementsFilePath = path.join(this.dataDir, "ops_announcements.json");
    this.compPassesFilePath = path.join(this.dataDir, "ops_comp_passes.json");
    this.opsUsersFilePath = path.join(this.dataDir, "ops_users.json");
    this.telegramLogsFilePath = path.join(this.dataDir, "ops_telegram_logs.json");
    // Cloud Run does not automatically set GOOGLE_CLOUD_PROJECT; default to IrisFit Firebase project on Cloud Run
    this.projectId = (
      process.env.FIREBASE_PROJECT_ID ||
      process.env.GOOGLE_CLOUD_PROJECT ||
      (process.env.K_SERVICE ? "irisfit-c05e5" : "")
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
        const parsedSa = JSON.parse(saJson);
        authOptions.credentials = parsedSa;
        if (parsedSa?.client_email) {
          this.firestoreServiceAccountEmail = String(parsedSa.client_email);
        }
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

  public getFirestoreDiagnostics(): {
    enabled: boolean;
    projectId: string;
    serviceAccountEmail: string | null;
    lastError: string | null;
  } {
    return {
      enabled: this.isFirestoreEnabled(),
      projectId: this.projectId,
      serviceAccountEmail: this.firestoreServiceAccountEmail,
      lastError: this.firestoreLastError
    };
  }

  private async getAccessToken(): Promise<string | null> {
    if (!this.googleAuth) return null;
    try {
      if (!this.firestoreServiceAccountEmail) {
        try {
          const creds = await this.googleAuth.getCredentials();
          if (creds?.client_email) {
            this.firestoreServiceAccountEmail = String(creds.client_email);
          }
        } catch {
          // ignore metadata lookup failures
        }
      }
      const token = await this.googleAuth.getAccessToken();
      return typeof token === "string" ? token : null;
    } catch (err: any) {
      this.firestoreLastError = `액세스 토큰 발급 실패: ${String(err?.message || err).slice(0, 180)}`;
      return null;
    }
  }

  private extractFirestoreErrorDetail(status: number, collection: string, rawBody: string): string {
    let reason = "";
    try {
      const parsed = JSON.parse(rawBody);
      reason = String(parsed?.error?.message || "").trim();
    } catch {
      reason = rawBody.trim();
    }
    const compact = reason.replace(/\s+/g, " ").slice(0, 240);
    return `Firestore HTTP ${status} (${this.projectId}/${collection})${compact ? `: ${compact}` : ""}`;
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
        const detail = this.extractFirestoreErrorDetail(resp.status, `${collection}/${docId}`, body);
        this.firestoreLastError = detail;
        console.warn(`[OpsStore] ${detail}`);
      } else {
        this.firestoreLastError = null;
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
      if (!resp.ok) {
        const body = await resp.text().catch(() => "");
        this.firestoreLastError = this.extractFirestoreErrorDetail(resp.status, collection, body);
        return [];
      }
      this.firestoreLastError = null;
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
      if (!token) {
        this.firestoreLastError = "액세스 토큰 발급 실패 (ADC/서비스 계정 확인 필요)";
        return [];
      }
      const resp = await fetch(this.listUrl(collection, pageSize), {
        headers: { "Authorization": `Bearer ${token}` }
      });
      if (!resp.ok) {
        const body = await resp.text().catch(() => "");
        this.firestoreLastError = this.extractFirestoreErrorDetail(resp.status, collection, body);
        return [];
      }
      this.firestoreLastError = null;
      const data: any = await resp.json();
      return Array.isArray(data?.documents) ? data.documents : [];
    } catch (err: any) {
      this.firestoreLastError = String(err?.message || err).slice(0, 180);
      console.warn(`[OpsStore] Firestore raw list failed (${collection}):`, err?.message || err);
      return [];
    }
  }

  public upsertAppUser(input: Partial<OpsUserSummary> & { uid: string; rawEmail?: string }): OpsUserSummary {
    const uid = input.uid.trim().slice(0, 80);
    const prev = this.opsUsers.get(uid);
    const now = new Date().toISOString();
    const rawMasked = input.rawEmail ? this.maskEmail(input.rawEmail) : "";
    const inputMasked = input.emailMasked && input.emailMasked !== "-" ? input.emailMasked : "";
    const prevMasked = prev?.emailMasked && prev.emailMasked !== "-" ? prev.emailMasked : "";
    const masked = rawMasked || inputMasked || prevMasked || "-";

    // If a real Firebase UID arrives with a known email, absorb & clean up any temporary `email_*` placeholder row
    let absorbedPrev = prev;
    if (!uid.startsWith("email_") && masked !== "-") {
      for (const [otherUid, other] of this.opsUsers.entries()) {
        if (otherUid.startsWith("email_") && other.emailMasked === masked) {
          if (!absorbedPrev) absorbedPrev = other;
          this.opsUsers.delete(otherUid);
          void this.deleteFirestoreDoc("ops_users", otherUid);
        }
      }
    }

    const pickPositiveOrPrev = (incoming: number | undefined, fallback: number | undefined): number => {
      if (incoming === undefined) return fallback ?? 0;
      const n = Number(incoming);
      if (n === 0 && (fallback ?? 0) > 0) return fallback!;
      return n;
    };

    const mergedBase: OpsUserSummary = {
      uid,
      emailMasked: masked,
      appLang: (input.appLang || absorbedPrev?.appLang || "ko").toLowerCase().slice(0, 8),
      countryCode: (input.countryCode && input.countryCode !== "ZZ" ? input.countryCode : (absorbedPrev?.countryCode || "ZZ")).toUpperCase().slice(0, 8),
      appVersionCode: input.appVersionCode && input.appVersionCode > 0 ? Number(input.appVersionCode) : (absorbedPrev?.appVersionCode || 0),
      appVersionName: input.appVersionName && input.appVersionName !== "-" ? String(input.appVersionName).slice(0, 24) : (absorbedPrev?.appVersionName || "-"),
      subscriptionStatus: (input.subscriptionStatus && input.subscriptionStatus !== "NONE" ? input.subscriptionStatus : (absorbedPrev?.subscriptionStatus || input.subscriptionStatus || "NONE")).toUpperCase().slice(0, 32),
      activeBasePlanId: (input.activeBasePlanId && input.activeBasePlanId !== "none" ? input.activeBasePlanId : (absorbedPrev?.activeBasePlanId || "none")).toLowerCase().slice(0, 32),
      eyeBatteryScore: pickPositiveOrPrev(input.eyeBatteryScore, absorbedPrev?.eyeBatteryScore),
      totalRests: pickPositiveOrPrev(input.totalRests, absorbedPrev?.totalRests),
      totalGymSessions: pickPositiveOrPrev(input.totalGymSessions, absorbedPrev?.totalGymSessions),
      totalCheckups: pickPositiveOrPrev(input.totalCheckups, absorbedPrev?.totalCheckups),
      streakDays: pickPositiveOrPrev(input.streakDays, absorbedPrev?.streakDays),
      fontScaleStep: (input.fontScaleStep || absorbedPrev?.fontScaleStep || "NORMAL").toUpperCase().slice(0, 24),
      colorTone: (input.colorTone || absorbedPrev?.colorTone || "WHITE").toUpperCase().slice(0, 24),
      lumiFriendsCount: pickPositiveOrPrev(input.lumiFriendsCount, absorbedPrev?.lumiFriendsCount),
      outingModeEnabled: input.outingModeEnabled !== undefined ? Boolean(input.outingModeEnabled) : (absorbedPrev?.outingModeEnabled ?? false),
      geminiNanoState: input.geminiNanoState && input.geminiNanoState !== "UNKNOWN" ? String(input.geminiNanoState) : (absorbedPrev?.geminiNanoState || "UNKNOWN"),
      deviceManufacturer: input.deviceManufacturer && input.deviceManufacturer !== "-" ? String(input.deviceManufacturer).slice(0, 40) : (absorbedPrev?.deviceManufacturer || "-"),
      deviceModel: input.deviceModel && input.deviceModel !== "-" ? String(input.deviceModel).slice(0, 64) : (absorbedPrev?.deviceModel || "-"),
      sdkInt: input.sdkInt && input.sdkInt > 0 ? Number(input.sdkInt) : (absorbedPrev?.sdkInt ?? 0),
      lastActiveAt: input.lastActiveAt || now
    };
    const bot = classifyTestBotUser(mergedBase);
    const merged: OpsUserSummary = { ...mergedBase, ...bot };

    this.opsUsers.set(uid, merged);
    this.cachedUsers = null;
    this.saveLocalFile(this.opsUsersFilePath, Array.from(this.opsUsers.values()).slice(0, 500));
    void this.upsertFirestoreJson("ops_users", uid, merged, merged.lastActiveAt);
    return merged;
  }

  public async listAppUsersFromFirestore(forceRefresh: boolean = false): Promise<{
    users: OpsUserSummary[];
    source: "firestore" | "telemetry_local";
  }> {
    const now = Date.now();
    if (!forceRefresh && this.cachedUsers && now - this.cachedUsers.fetchedAt < 15_000) {
      return { users: this.cachedUsers.users, source: this.cachedUsers.source };
    }

    const mergedMap = new Map<string, OpsUserSummary>();
    for (const u of this.opsUsers.values()) {
      mergedMap.set(u.uid, u);
    }

    let source: "firestore" | "telemetry_local" = "telemetry_local";
    if (this.isFirestoreEnabled()) {
      source = "firestore";
      const [opsUserDocs, rawUserDocs] = await Promise.all([
        this.loadFirestoreCollection<OpsUserSummary>("ops_users", 300),
        this.loadRawFirestoreCollection("users", 300)
      ]);
      for (const u of opsUserDocs) {
        if (!u?.uid) continue;
        const local = mergedMap.get(u.uid);
        if (!local || (u.lastActiveAt || "") > (local.lastActiveAt || "")) {
          mergedMap.set(u.uid, u);
          this.opsUsers.set(u.uid, u);
        }
      }
      for (const doc of rawUserDocs) {
        const { docId, fields } = this.parseFirestoreDocFields(doc);
        if (!docId) continue;
        const existing = mergedMap.get(docId);
        const docUpdated = String(fields.lastActiveAt || fields.updatedAt || fields._updateTime || "");
        if (!existing) {
          mergedMap.set(docId, {
            uid: docId,
            emailMasked: fields.email ? this.maskEmail(String(fields.email)) : (fields.handle ? `@${String(fields.handle)}` : "-"),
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
            lastActiveAt: docUpdated
          });
        } else {
          if (docUpdated > (existing.lastActiveAt || "")) {
            existing.lastActiveAt = docUpdated;
          }
          if ((!existing.emailMasked || existing.emailMasked === "-") && (fields.email || fields.handle)) {
            existing.emailMasked = fields.email ? this.maskEmail(String(fields.email)) : `@${String(fields.handle)}`;
          }
        }
      }
    }

    const users = Array.from(mergedMap.values())
      .map((u) => ({ ...u, ...classifyTestBotUser(u) }))
      .sort((a, b) => (b.lastActiveAt || "").localeCompare(a.lastActiveAt || ""));
    this.cachedUsers = { fetchedAt: now, users, source };
    return { users, source };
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
    try {
      if (fs.existsSync(this.remoteConfigFilePath)) {
        const parsed = JSON.parse(fs.readFileSync(this.remoteConfigFilePath, "utf8")) as Partial<OpsRemoteConfig>;
        this.remoteConfig = {
          ...structuredClone(DEFAULT_REMOTE_CONFIG),
          ...parsed,
          killSwitches: { ...DEFAULT_REMOTE_CONFIG.killSwitches, ...(parsed.killSwitches || {}) },
          maintenanceMessages: { ...DEFAULT_REMOTE_CONFIG.maintenanceMessages, ...(parsed.maintenanceMessages || {}) }
        };
      }
    } catch {
      this.remoteConfig = structuredClone(DEFAULT_REMOTE_CONFIG);
    }
    try {
      if (fs.existsSync(this.configHistoryFilePath)) {
        this.configHistory = JSON.parse(fs.readFileSync(this.configHistoryFilePath, "utf8")) as OpsConfigSnapshot[];
      }
    } catch {
      this.configHistory = [];
    }
    try {
      if (fs.existsSync(this.announcementsFilePath)) {
        this.announcements = JSON.parse(fs.readFileSync(this.announcementsFilePath, "utf8")) as OpsAnnouncement[];
      }
    } catch {
      this.announcements = [];
    }
    try {
      if (fs.existsSync(this.compPassesFilePath)) {
        this.compPasses = JSON.parse(fs.readFileSync(this.compPassesFilePath, "utf8")) as OpsCompPass[];
      }
    } catch {
      this.compPasses = [];
    }
    try {
      if (fs.existsSync(this.opsUsersFilePath)) {
        const list = JSON.parse(fs.readFileSync(this.opsUsersFilePath, "utf8")) as OpsUserSummary[];
        for (const u of list) {
          if (u?.uid) this.opsUsers.set(u.uid, u);
        }
      }
    } catch {
      this.opsUsers.clear();
    }
    try {
      if (fs.existsSync(this.telegramLogsFilePath)) {
        this.telegramLogs = JSON.parse(fs.readFileSync(this.telegramLogsFilePath, "utf8")) as OpsTelegramLog[];
      }
    } catch {
      this.telegramLogs = [];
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
    const [
      remoteTickets,
      remoteReports,
      remoteLogs,
      rawChurnDocs,
      remoteExpenses,
      remoteConvInsights,
      remoteConfigList,
      remoteHistory,
      remoteAnnouncements,
      remoteCompPasses,
      remoteTelegramLogs,
      remoteOpsUsers
    ] = await Promise.all([
      this.loadFirestoreCollection<OpsTicket>("ops_tickets", 300),
      this.loadFirestoreCollection<OpsInsightReport>("ops_reports", 50),
      this.loadFirestoreCollection<OpsAuditLog>("ops_audit_logs", 100),
      this.loadRawFirestoreCollection("ops_churn_reasons", 200),
      this.loadFirestoreCollection<OpsExpenseItem>("ops_expenses", 200),
      this.loadFirestoreCollection<OpsConversionInsight>("ops_conversion_insights", 30),
      this.loadFirestoreCollection<OpsRemoteConfig>("ops_app_config", 10),
      this.loadFirestoreCollection<OpsConfigSnapshot>("ops_config_history", 30),
      this.loadFirestoreCollection<OpsAnnouncement>("ops_announcements", 50),
      this.loadFirestoreCollection<OpsCompPass>("ops_comp_passes", 100),
      this.loadFirestoreCollection<OpsTelegramLog>("ops_telegram_logs", 150),
      this.loadFirestoreCollection<OpsUserSummary>("ops_users", 300)
    ]);

    if (remoteOpsUsers.length > 0) {
      for (const u of remoteOpsUsers) {
        if (!u?.uid) continue;
        const local = this.opsUsers.get(u.uid);
        if (!local || (u.lastActiveAt || "") >= (local.lastActiveAt || "")) {
          this.opsUsers.set(u.uid, { ...u, ...classifyTestBotUser(u) });
        }
      }
      this.saveLocalFile(this.opsUsersFilePath, Array.from(this.opsUsers.values()).slice(0, 500));
    }

    if (remoteTelegramLogs.length > 0) {
      const merged = new Map<string, OpsTelegramLog>();
      for (const l of [...this.telegramLogs, ...remoteTelegramLogs]) merged.set(l.id, l);
      this.telegramLogs = Array.from(merged.values())
        .sort((a, b) => b.timestamp.localeCompare(a.timestamp))
        .slice(0, 200);
      this.saveLocalFile(this.telegramLogsFilePath, this.telegramLogs);
    }

    if (remoteConfigList.length > 0) {
      const latest = remoteConfigList.sort((a, b) => (b.version || 0) - (a.version || 0))[0];
      if ((latest.version || 0) >= (this.remoteConfig.version || 0)) {
        this.remoteConfig = {
          ...structuredClone(DEFAULT_REMOTE_CONFIG),
          ...latest,
          killSwitches: { ...DEFAULT_REMOTE_CONFIG.killSwitches, ...(latest.killSwitches || {}) },
          maintenanceMessages: { ...DEFAULT_REMOTE_CONFIG.maintenanceMessages, ...(latest.maintenanceMessages || {}) }
        };
        this.saveLocalFile(this.remoteConfigFilePath, this.remoteConfig);
      }
    }
    if (remoteHistory.length > 0) {
      const merged = new Map<string, OpsConfigSnapshot>();
      for (const h of [...this.configHistory, ...remoteHistory]) merged.set(h.id, h);
      this.configHistory = Array.from(merged.values()).sort((a, b) => b.savedAt.localeCompare(a.savedAt)).slice(0, 25);
      this.saveLocalFile(this.configHistoryFilePath, this.configHistory);
    }
    if (remoteAnnouncements.length > 0) {
      const merged = new Map<string, OpsAnnouncement>();
      for (const a of [...this.announcements, ...remoteAnnouncements]) merged.set(a.id, a);
      this.announcements = Array.from(merged.values()).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).slice(0, 50);
      this.saveLocalFile(this.announcementsFilePath, this.announcements);
    }
    if (remoteCompPasses.length > 0) {
      const merged = new Map<string, OpsCompPass>();
      for (const cp of [...this.compPasses, ...remoteCompPasses]) merged.set(cp.id, cp);
      this.compPasses = Array.from(merged.values()).sort((a, b) => b.grantedAt.localeCompare(a.grantedAt)).slice(0, 100);
      this.saveLocalFile(this.compPassesFilePath, this.compPasses);
    }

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

  // --- Phase 3: Remote App Control, 6-Language Announcements & VIP Comp Passes ---

  public getRemoteConfig(): OpsRemoteConfig {
    return structuredClone(this.remoteConfig);
  }

  public listConfigHistory(): OpsConfigSnapshot[] {
    return this.configHistory.slice().sort((a, b) => b.savedAt.localeCompare(a.savedAt));
  }

  public updateRemoteConfig(
    patch: Partial<OpsRemoteConfig>,
    adminEmail: string,
    changeNote: string
  ): { config: OpsRemoteConfig; snapshot: OpsConfigSnapshot } {
    const now = new Date().toISOString();
    const prevSnapshot: OpsConfigSnapshot = {
      id: `CFG-${Date.now()}-${Math.random().toString(36).slice(2, 5)}`,
      savedAt: now,
      savedBy: adminEmail,
      changeNote: this.remoteConfig.changeNote || `v${this.remoteConfig.version} 백업`,
      config: structuredClone(this.remoteConfig)
    };
    this.configHistory.unshift(prevSnapshot);
    this.configHistory = this.configHistory.slice(0, 25);
    this.saveLocalFile(this.configHistoryFilePath, this.configHistory);
    void this.upsertFirestoreJson("ops_config_history", prevSnapshot.id, prevSnapshot, prevSnapshot.savedAt);

    const next: OpsRemoteConfig = {
      ...this.remoteConfig,
      ...patch,
      version: (this.remoteConfig.version || 1) + 1,
      minVersionCode: Math.max(0, Number(patch.minVersionCode ?? this.remoteConfig.minVersionCode)),
      recommendedVersionCode: Math.max(0, Number(patch.recommendedVersionCode ?? this.remoteConfig.recommendedVersionCode)),
      dailyCloudAiLimit: Math.max(0, Math.min(500, Number(patch.dailyCloudAiLimit ?? this.remoteConfig.dailyCloudAiLimit))),
      killSwitches: {
        ...this.remoteConfig.killSwitches,
        ...(patch.killSwitches || {})
      },
      maintenanceMessages: {
        ...this.remoteConfig.maintenanceMessages,
        ...(patch.maintenanceMessages || {})
      },
      updatedAt: now,
      updatedBy: adminEmail,
      changeNote: (changeNote || "원격 통제 설정 업데이트").slice(0, 160)
    };
    this.remoteConfig = next;
    this.saveLocalFile(this.remoteConfigFilePath, this.remoteConfig);
    void this.upsertFirestoreJson("ops_app_config", "global", this.remoteConfig, now);
    return { config: structuredClone(next), snapshot: prevSnapshot };
  }

  public rollbackRemoteConfig(snapshotId: string, adminEmail: string): OpsRemoteConfig | null {
    const snap = this.configHistory.find((h) => h.id === snapshotId);
    if (!snap) return null;
    const { config } = this.updateRemoteConfig(
      {
        minVersionCode: snap.config.minVersionCode,
        recommendedVersionCode: snap.config.recommendedVersionCode,
        playStoreUrl: snap.config.playStoreUrl,
        maintenanceMode: snap.config.maintenanceMode,
        maintenanceMessages: snap.config.maintenanceMessages,
        killSwitches: snap.config.killSwitches,
        dailyCloudAiLimit: snap.config.dailyCloudAiLimit
      },
      adminEmail,
      `롤백 복구 ← ${snap.id} (v${snap.config.version})`
    );
    return config;
  }

  public listAnnouncements(): OpsAnnouncement[] {
    return this.announcements.slice().sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }

  public saveAnnouncement(input: Omit<OpsAnnouncement, "id" | "createdAt"> & { id?: string }): OpsAnnouncement {
    const now = new Date().toISOString();
    const existing = input.id ? this.announcements.find((a) => a.id === input.id) : undefined;
    const item: OpsAnnouncement = {
      id: existing?.id || `ANN-${Date.now()}-${Math.random().toString(36).slice(2, 5)}`,
      active: Boolean(input.active),
      style: input.style === "MODAL" ? "MODAL" : "BANNER",
      targetSegment: (["ALL", "TRIAL", "PAID", "FREE"].includes(input.targetSegment) ? input.targetSegment : "ALL") as OpsAnnouncement["targetSegment"],
      targetLangs: Array.isArray(input.targetLangs) && input.targetLangs.length ? input.targetLangs : ["ALL"],
      minVersionCode: Math.max(0, Number(input.minVersionCode || 0)),
      maxVersionCode: Math.max(0, Number(input.maxVersionCode || 0)),
      titles: input.titles || {},
      bodies: input.bodies || {},
      ctaUrl: input.ctaUrl ? String(input.ctaUrl).trim().slice(0, 300) : undefined,
      ctaLabels: input.ctaLabels,
      startsAt: input.startsAt || undefined,
      endsAt: input.endsAt || undefined,
      createdAt: existing?.createdAt || now,
      createdBy: input.createdBy
    };
    const idx = this.announcements.findIndex((a) => a.id === item.id);
    if (idx >= 0) this.announcements[idx] = item;
    else this.announcements.unshift(item);
    this.announcements = this.announcements.slice(0, 50);
    this.saveLocalFile(this.announcementsFilePath, this.announcements);
    void this.upsertFirestoreJson("ops_announcements", item.id, item, now);
    return item;
  }

  public toggleAnnouncement(id: string, active: boolean): OpsAnnouncement | null {
    const item = this.announcements.find((a) => a.id === id);
    if (!item) return null;
    item.active = active;
    this.saveLocalFile(this.announcementsFilePath, this.announcements);
    void this.upsertFirestoreJson("ops_announcements", item.id, item, new Date().toISOString());
    return item;
  }

  public deleteAnnouncement(id: string): boolean {
    const before = this.announcements.length;
    this.announcements = this.announcements.filter((a) => a.id !== id);
    if (this.announcements.length === before) return false;
    this.saveLocalFile(this.announcementsFilePath, this.announcements);
    void this.deleteFirestoreDoc("ops_announcements", id);
    return true;
  }

  public listCompPasses(): OpsCompPass[] {
    return this.compPasses.slice().sort((a, b) => b.grantedAt.localeCompare(a.grantedAt));
  }

  public grantCompPass(input: {
    targetEmail: string;
    targetUid?: string;
    days: number;
    reason: string;
    grantedBy: string;
  }): OpsCompPass {
    const nowMs = Date.now();
    const clampedDays = Math.max(1, Math.min(365, Math.round(Number(input.days || 30))));
    const item: OpsCompPass = {
      id: `VIP-${nowMs}-${Math.random().toString(36).slice(2, 5)}`,
      targetEmail: input.targetEmail.trim().toLowerCase().slice(0, 120),
      targetUid: input.targetUid ? input.targetUid.trim().slice(0, 80) : undefined,
      days: clampedDays,
      expiresAt: new Date(nowMs + clampedDays * 24 * 60 * 60 * 1000).toISOString(),
      reason: input.reason.trim().slice(0, 160),
      active: true,
      grantedBy: input.grantedBy,
      grantedAt: new Date(nowMs).toISOString()
    };
    this.compPasses.unshift(item);
    this.compPasses = this.compPasses.slice(0, 100);
    this.saveLocalFile(this.compPassesFilePath, this.compPasses);
    void this.upsertFirestoreJson("ops_comp_passes", item.id, item, item.grantedAt);
    return item;
  }

  public revokeCompPass(id: string): boolean {
    const item = this.compPasses.find((p) => p.id === id);
    if (!item) return false;
    item.active = false;
    this.saveLocalFile(this.compPassesFilePath, this.compPasses);
    void this.upsertFirestoreJson("ops_comp_passes", item.id, item, new Date().toISOString());
    return true;
  }

  public findActiveCompPass(uid?: string, email?: string): OpsCompPass | null {
    const normEmail = (email || "").trim().toLowerCase();
    const normUid = (uid || "").trim();
    if (!normEmail && !normUid) return null;
    const nowMs = Date.now();
    let best: OpsCompPass | null = null;
    for (const p of this.compPasses) {
      if (!p.active) continue;
      const expMs = Date.parse(p.expiresAt);
      if (Number.isNaN(expMs) || expMs <= nowMs) continue;
      const matchEmail = normEmail && p.targetEmail && p.targetEmail === normEmail;
      const matchUid = normUid && p.targetUid && p.targetUid === normUid;
      if (matchEmail || matchUid) {
        if (!best || expMs > Date.parse(best.expiresAt)) {
          best = p;
        }
      }
    }
    return best;
  }

  public async loadPollerState(): Promise<{ seenGmailIds: string[]; seenReviewIds: string[] } | null> {
    if (!this.isFirestoreEnabled()) return null;
    const docs = await this.loadFirestoreCollection<{ seenGmailIds?: string[]; seenReviewIds?: string[] }>("ops_poller_state", 5);
    const first = docs[0];
    if (!first) return null;
    return {
      seenGmailIds: Array.isArray(first.seenGmailIds) ? first.seenGmailIds : [],
      seenReviewIds: Array.isArray(first.seenReviewIds) ? first.seenReviewIds : []
    };
  }

  public savePollerState(state: { seenGmailIds: string[]; seenReviewIds: string[] }): void {
    void this.upsertFirestoreJson("ops_poller_state", "global", state, new Date().toISOString());
  }

  public recordTelegramLog(input: Omit<OpsTelegramLog, "id" | "timestamp">): OpsTelegramLog {
    const entry: OpsTelegramLog = {
      id: `TGL-${Date.now()}-${Math.random().toString(36).slice(2, 5)}`,
      direction: input.direction,
      ticketId: input.ticketId,
      action: input.action,
      actor: input.actor,
      text: input.text.slice(0, 1200),
      timestamp: new Date().toISOString()
    };
    this.telegramLogs.unshift(entry);
    this.telegramLogs = this.telegramLogs.slice(0, 200);
    this.saveLocalFile(this.telegramLogsFilePath, this.telegramLogs);
    void this.upsertFirestoreJson("ops_telegram_logs", entry.id, entry, entry.timestamp);
    return entry;
  }

  public listTelegramLogs(limit: number = 80, ticketId?: string): OpsTelegramLog[] {
    const filtered = ticketId
      ? this.telegramLogs.filter((l) => l.ticketId === ticketId || l.text.includes(ticketId))
      : this.telegramLogs;
    return filtered
      .slice()
      .sort((a, b) => b.timestamp.localeCompare(a.timestamp))
      .slice(0, limit);
  }
}
