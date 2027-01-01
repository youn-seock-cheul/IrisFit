import { GoogleGenerativeAI } from "@google/generative-ai";
import type { OpsTicket } from "../orchestrator/AgentOrchestrator.js";
import type {
  OpsBugItem,
  OpsFeatureCluster,
  OpsImprovementAction,
  OpsInsightReport
} from "../services/OpsStore.js";

const DEFAULT_MODEL = process.env.GEMINI_MODEL || "gemini-2.5-flash";

export function detectFeedbackLanguage(text: string): string {
  const s = text || "";
  if (/[가-힣]/.test(s)) return "ko";
  if (/[ぁ-んァ-ン]/.test(s)) return "ja";
  if (/[\u4e00-\u9fff]/.test(s)) return "zh";
  if (/[¿¡ñáéíóúü]/i.test(s) || /\b(hola|gracias|pantalla|ojos|batería|suscripción|error)\b/i.test(s)) return "es";
  if (/[àâçéèêëîïôûùüÿœ]/i.test(s) || /\b(bonjour|merci|yeux|écran|abonnement|problème)\b/i.test(s)) return "fr";
  return "en";
}

export function languageLabelKo(lang: string): string {
  switch (lang) {
    case "ko": return "한국어";
    case "en": return "영어";
    case "ja": return "일본어";
    case "es": return "스페인어";
    case "zh": return "중국어";
    case "fr": return "프랑스어";
    default: return lang.toUpperCase();
  }
}

export class InsightsReportAgent {
  private genAI: GoogleGenerativeAI | null = null;

  constructor(apiKey?: string) {
    const key = apiKey || process.env.GEMINI_API_KEY;
    if (key && key !== "dummy_key") {
      this.genAI = new GoogleGenerativeAI(key);
    }
  }

  private async generateText(prompt: string, jsonMode: boolean = false): Promise<string | null> {
    if (!this.genAI) return null;
    const candidates = Array.from(new Set([DEFAULT_MODEL, "gemini-2.5-flash", "gemini-2.0-flash"]));
    for (const modelId of candidates) {
      try {
        const model = this.genAI.getGenerativeModel({
          model: modelId,
          generationConfig: {
            temperature: 0.2,
            ...(jsonMode ? { responseMimeType: "application/json" } : {})
          }
        });
        const res = await model.generateContent(prompt);
        const text = res.response.text()?.trim();
        if (text) return text;
      } catch (err: any) {
        console.warn(`[InsightsReportAgent] model ${modelId} failed:`, String(err?.message || err).slice(0, 120));
      }
    }
    return null;
  }

  public async translateFeedbackToKorean(rawText: string): Promise<{ lang: string; koTranslation: string }> {
    const lang = detectFeedbackLanguage(rawText);
    if (lang === "ko") {
      return { lang: "ko", koTranslation: rawText };
    }
    const prompt = `Translate the following IrisFit mobile app user feedback into clear, natural Korean for the product operations team. Output ONLY the Korean translation.\n\nText:\n${rawText.slice(0, 2500)}`;
    const translated = await this.generateText(prompt, false);
    return {
      lang,
      koTranslation: translated || rawText
    };
  }

  public async translateAdminReply(koreanReply: string, targetLang: string): Promise<string> {
    if (targetLang === "ko" || !koreanReply.trim()) {
      return koreanReply.trim();
    }
    const langName = {
      en: "English",
      ja: "Japanese",
      es: "Spanish",
      zh: "Simplified Chinese",
      fr: "French"
    }[targetLang] || "English";

    const prompt = `You are IrisFit's friendly, professional global customer support lead.
Translate the following Korean support reply into natural, polite ${langName}.
Keep app name "IrisFit" and character name "Lumi" unchanged. Never make medical diagnosis claims.
Output ONLY the translated reply text.

Korean reply:
${koreanReply.slice(0, 2000)}`;
    const translated = await this.generateText(prompt, false);
    return translated || koreanReply;
  }

  public async generateComprehensiveReport(params: {
    tickets: OpsTicket[];
    periodType: "WEEKLY" | "MONTHLY" | "CUSTOM";
    periodDays: number;
    createdBy: string;
  }): Promise<OpsInsightReport> {
    const now = new Date();
    const cutoffMs = params.periodDays > 0 ? now.getTime() - params.periodDays * 24 * 60 * 60 * 1000 : 0;
    const leaders = params.tickets.filter((t) => !t.groupLeaderId);
    const inPeriod = leaders.filter((t) => {
      if (cutoffMs <= 0) return true;
      const ts = Date.parse(t.createdAt || t.updatedAt || "");
      return Number.isNaN(ts) || ts >= cutoffMs;
    });

    const resolvedStatuses = new Set(["COMPLETED", "DEPLOYED", "RELEASE_APPROVED"]);
    const resolved = inPeriod.filter((t) => resolvedStatuses.has(t.status)).length;
    const open = inPeriod.length - resolved;
    const resolvedRatePct = inPeriod.length > 0 ? Math.round((resolved / inPeriod.length) * 100) : 100;

    const bySource: Record<string, number> = {};
    const byCategory: Record<string, number> = {};
    const byLanguage: Record<string, number> = {};
    const bySeverity: Record<string, number> = {};

    for (const t of inPeriod) {
      bySource[t.source] = (bySource[t.source] || 0) + 1;
      const cat = t.category || "DEV";
      byCategory[cat] = (byCategory[cat] || 0) + 1;
      const lang = t.lang || detectFeedbackLanguage(t.rawFeedback);
      byLanguage[lang] = (byLanguage[lang] || 0) + 1;
      const sev = t.severity || "P2";
      bySeverity[sev] = (bySeverity[sev] || 0) + 1;
    }

    const rangeStart = cutoffMs > 0 ? new Date(cutoffMs).toISOString().slice(0, 10) : "ALL";
    const rangeEnd = now.toISOString().slice(0, 10);
    const periodLabel =
      params.periodType === "WEEKLY"
        ? `주간 종합 리포트 (${rangeStart} ~ ${rangeEnd})`
        : params.periodType === "MONTHLY"
          ? `월간 종합 리포트 (${rangeStart} ~ ${rangeEnd})`
          : `전체 누적 종합 리포트 (~ ${rangeEnd})`;

    let executiveSummary = "";
    let topBugs: OpsBugItem[] = [];
    let featureClusters: OpsFeatureCluster[] = [];
    let improvementRoadmap: OpsImprovementAction[] = [];

    if (inPeriod.length > 0) {
      const compactList = inPeriod.slice(0, 60).map((t) => ({
        id: t.id,
        source: t.source,
        lang: t.lang || detectFeedbackLanguage(t.rawFeedback),
        category: t.category || "DEV",
        severity: t.severity || "P2",
        status: t.status,
        component: t.affectedComponent || "기타",
        feedback: (t.koTranslation || t.rawFeedback).slice(0, 260),
        analysis: (t.requirementAnalysis || t.proposedFix || "").slice(0, 180)
      }));

      const prompt = `당신은 글로벌 안드로이드 눈 건강 웰니스 앱 IrisFit의 수석 PM 겸 운영 전략가입니다.
아래 기간(${rangeStart} ~ ${rangeEnd})에 접수된 글로벌 사용자 피드백·버그·리뷰 ${inPeriod.length}건을 종합 분석하여, 한국어 경영·제품 개선 리포트 JSON을 작성하세요.

[접수 데이터]
${JSON.stringify(compactList, null, 2)}

반드시 아래 JSON 스키마만 반환하세요:
{
  "executiveSummary": "3~4문장의 핵심 요약 (전체 품질 추이, 글로벌 언어별 특징, 최우선 개선 방향)",
  "topBugs": [
    {
      "title": "핵심 버그/오류 제목",
      "count": 1,
      "severity": "P0 | P1 | P2",
      "component": "영향 화면/모듈명",
      "statusSummary": "처리 현황 요약"
    }
  ],
  "featureClusters": [
    {
      "topic": "개선 의견 / 기능 요청 주제",
      "count": 1,
      "sentiment": "POSITIVE | NEUTRAL | NEGATIVE | MIXED",
      "sampleQuote": "대표 사용자 의견 요약"
    }
  ],
  "improvementRoadmap": [
    {
      "id": "ACT-1",
      "title": "구체적인 개선 과제명",
      "priority": "P0 | P1 | P2",
      "impact": "HIGH | MEDIUM | LOW",
      "effort": "LOW | MEDIUM | HIGH",
      "component": "대상 화면/파일 힌트",
      "rationale": "왜 이 개선이 필요한지 (데이터 근거)",
      "actionPlan": "실행 가능한 구체적 개선 방안 (DevAgent 또는 개발자 실행용)"
    }
  ]
}`;

      const rawJson = await this.generateText(prompt, true);
      if (rawJson) {
        try {
          const parsed = JSON.parse(rawJson.replace(/^```json\s*/i, "").replace(/```$/i, "").trim());
          executiveSummary = String(parsed.executiveSummary || "").trim();
          if (Array.isArray(parsed.topBugs)) topBugs = parsed.topBugs.slice(0, 5);
          if (Array.isArray(parsed.featureClusters)) featureClusters = parsed.featureClusters.slice(0, 6);
          if (Array.isArray(parsed.improvementRoadmap)) {
            improvementRoadmap = parsed.improvementRoadmap.slice(0, 6).map((a: any, idx: number) => ({
              id: String(a.id || `ACT-${idx + 1}`),
              title: String(a.title || "개선 과제"),
              priority: (["P0", "P1", "P2"].includes(a.priority) ? a.priority : "P1") as "P0" | "P1" | "P2",
              impact: (["HIGH", "MEDIUM", "LOW"].includes(a.impact) ? a.impact : "MEDIUM") as "HIGH" | "MEDIUM" | "LOW",
              effort: (["LOW", "MEDIUM", "HIGH"].includes(a.effort) ? a.effort : "MEDIUM") as "LOW" | "MEDIUM" | "HIGH",
              component: String(a.component || "앱 전반"),
              rationale: String(a.rationale || ""),
              actionPlan: String(a.actionPlan || "")
            }));
          }
        } catch (err) {
          console.warn("[InsightsReportAgent] JSON parse fallback:", err);
        }
      }
    }

    // Deterministic fallback so report generation NEVER fails even with 0 tickets or Gemini quota issues
    if (!executiveSummary) {
      if (inPeriod.length === 0) {
        executiveSummary = `${rangeStart} ~ ${rangeEnd} 기간 동안 신규 접수된 버그 및 사용자 VOC가 0건입니다. 앱 안정성이 양호하며, 출시 후 Play Store 리뷰 및 인앱 피드백이 유입되면 자동으로 주간/월간 개선 방안이 도출됩니다.`;
      } else {
        const topComp = Object.entries(
          inPeriod.reduce<Record<string, number>>((acc, t) => {
            const c = t.affectedComponent || "기타";
            acc[c] = (acc[c] || 0) + 1;
            return acc;
          }, {})
        ).sort((a, b) => b[1] - a[1])[0];
        executiveSummary = `기간 내 총 ${inPeriod.length}건의 글로벌 VOC/버그가 접수되었으며, 현재 해결률은 ${resolvedRatePct}% (해결 ${resolved}건 / 미처리 ${open}건)입니다. 가장 많은 이슈가 집중된 영역은 '${topComp?.[0] || "앱 전반"}'(${topComp?.[1] || 0}건)입니다.`;
      }
    }

    if (topBugs.length === 0 && inPeriod.length > 0) {
      const devTickets = inPeriod.filter((t) => (t.category || "DEV") === "DEV").slice(0, 5);
      topBugs = devTickets.map((t) => ({
        title: (t.requirementAnalysis || t.rawFeedback).slice(0, 70),
        count: 1,
        severity: t.severity || "P2",
        component: t.affectedComponent || "기타",
        statusSummary: t.status
      }));
    }

    if (improvementRoadmap.length === 0 && inPeriod.length > 0) {
      const openTickets = inPeriod.filter((t) => !resolvedStatuses.has(t.status)).slice(0, 4);
      improvementRoadmap = openTickets.map((t, idx) => ({
        id: `ACT-${idx + 1}`,
        title: `[${t.affectedComponent || "일반"}] ${(t.requirementAnalysis || t.rawFeedback).slice(0, 55)}`,
        priority: t.severity || "P1",
        impact: t.severity === "P0" ? "HIGH" : "MEDIUM",
        effort: "MEDIUM",
        component: t.affectedComponent || "기타",
        rationale: `미처리 티켓 ${t.id} (${t.source}) 근거`,
        actionPlan: t.proposedFix || "원인 확인 후 수정 패치 및 다국어 검수 진행"
      }));
    }

    const reportId = `RPT-${now.toISOString().slice(0, 10).replace(/-/g, "")}-${Math.floor(100 + Math.random() * 900)}`;
    const report: OpsInsightReport = {
      id: reportId,
      periodType: params.periodType,
      periodLabel,
      rangeStart,
      rangeEnd,
      createdAt: now.toISOString(),
      createdBy: params.createdBy,
      stats: {
        total: inPeriod.length,
        resolved,
        open,
        resolvedRatePct,
        bySource,
        byCategory,
        byLanguage,
        bySeverity
      },
      executiveSummary,
      topBugs,
      featureClusters,
      improvementRoadmap,
      markdownReport: ""
    };
    report.markdownReport = this.buildMarkdown(report);
    return report;
  }

  private buildMarkdown(r: OpsInsightReport): string {
    const langSummary = Object.entries(r.stats.byLanguage)
      .map(([k, v]) => `${languageLabelKo(k)}(${v})`)
      .join(", ") || "없음";
    const bugRows = r.topBugs.length
      ? r.topBugs.map((b, i) => `${i + 1}. **[${b.severity}] ${b.title}** (${b.component} · ${b.count}건 · ${b.statusSummary})`).join("\n")
      : "- 기간 내 주요 버그 없음";
    const clusterRows = r.featureClusters.length
      ? r.featureClusters.map((c) => `- **${c.topic}** (${c.count}건 · ${c.sentiment}): "${c.sampleQuote}"`).join("\n")
      : "- 기간 내 기능/개선 의견 클러스터 없음";
    const roadmapRows = r.improvementRoadmap.length
      ? r.improvementRoadmap
          .map((a) => `| ${a.priority} | ${a.title} | ${a.component} | ${a.impact} / ${a.effort} | ${a.actionPlan} |`)
          .join("\n")
      : "| - | 신규 개선 과제 없음 | - | - | - |";

    return `# ${r.periodLabel}

- **리포트 ID:** ${r.id}
- **생성 시각:** ${r.createdAt} (작성: ${r.createdBy})
- **총 접수:** ${r.stats.total}건 (해결 ${r.stats.resolved}건 / 미처리 ${r.stats.open}건 · 해결률 ${r.stats.resolvedRatePct}%)
- **언어별 분포:** ${langSummary}

## 1. 핵심 요약
${r.executiveSummary}

## 2. 주요 버그 TOP 5
${bugRows}

## 3. 글로벌 개선 의견 & 요청 클러스터
${clusterRows}

## 4. 우선순위 개선 방안 로드맵
| 우선순위 | 개선 과제 | 대상 컴포넌트 | 영향도 / 난이도 | 실행 방안 |
|---|---|---|---|---|
${roadmapRows}
`;
  }
}
