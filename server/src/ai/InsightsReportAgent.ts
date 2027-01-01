import { GoogleGenerativeAI } from "@google/generative-ai";
import type { OpsTicket } from "../orchestrator/AgentOrchestrator.js";
import type {
  OpsBugItem,
  OpsChurnReason,
  OpsConversionAction,
  OpsConversionInsight,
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

  public async generateConversionChurnInsights(params: {
    funnel: {
      totalUsers: number;
      trialUsers: number;
      paidUsers: number;
      paidMonthly: number;
      paidYearly: number;
      expiredUsers: number;
      conversionRatePct: number;
      churnRatePct: number;
    };
    byReason: Record<string, number>;
    usageSummary: {
      avgEyeBattery: number;
      avgRests: number;
      avgGymSessions: number;
      outingAdoptionPct: number;
      avgLumiFriends: number;
    };
    recentComments: OpsChurnReason[];
    createdBy: string;
  }): Promise<OpsConversionInsight> {
    const now = new Date();
    const id = `CNV-${now.toISOString().slice(0, 10).replace(/-/g, "")}-${Math.floor(100 + Math.random() * 900)}`;

    let headline = "";
    let summary = "";
    let conversionFindings: string[] = [];
    let churnFindings: string[] = [];
    let actionPlans: OpsConversionAction[] = [];

    const reasonNamesKo: Record<string, string> = {
      PRICE: "가격 부담",
      LOW_USAGE: "사용 빈도 저조",
      MISSING_FEATURE: "원하는 기능 부족",
      BUG_OR_UX: "오류·UX 불편",
      OTHER: "기타"
    };

    const hasSignal = params.funnel.totalUsers > 0 || params.recentComments.length > 0;
    if (this.genAI && hasSignal) {
      const commentLines = params.recentComments
        .slice(0, 25)
        .map(
          (c, i) =>
            `${i + 1}. [${c.eventType}/${c.reasonCode}/${c.appLang}/${c.activeBasePlanId}] 사용일 ${c.daysUsed}일, 휴식 ${c.totalRests}회, 배터리 ${c.eyeBatteryScore}%: "${(c.koTranslation || c.comment || "(사유 선택만)").slice(0, 140)}"`
        )
        .join("\n");

      const prompt = `당신은 글로벌 구독형 눈 웰니스 앱 "IrisFit"의 그로스(Growth) 및 구독 전환/이탈 분석 총괄 PM입니다.
아래 유료 전환 퍼널, 다각적 앱 사용 패턴, 그리고 해지/이탈 사유 데이터를 종합 분석해 한국어로 JSON 응답을 작성하세요.
의료적 진단/치료 표현은 절대 금지하고, 웰니스·습관·UX·가격/플랜 경험 관점에서 실행 가능한 개선 방안을 제시하세요.

[전환 퍼널]
- 전체 사용자: ${params.funnel.totalUsers}명 (무료체험 ${params.funnel.trialUsers}명 / 유료구독 ${params.funnel.paidUsers}명 [월간 ${params.funnel.paidMonthly}, 연간 ${params.funnel.paidYearly}] / 만료 ${params.funnel.expiredUsers}명)
- 체험→유료 전환율: ${params.funnel.conversionRatePct}%
- 이탈 이벤트 비율: ${params.funnel.churnRatePct}%

[사용 패턴 평균]
- 평균 눈 배터리: ${params.usageSummary.avgEyeBattery}%, 평균 눈 휴식: ${params.usageSummary.avgRests}회, 평균 눈 운동: ${params.usageSummary.avgGymSessions}회
- 눈먼지 외출모드 사용률: ${params.usageSummary.outingAdoptionPct}%, 평균 루미프렌즈 수집: ${params.usageSummary.avgLumiFriends}종

[이탈 사유 분포]
${JSON.stringify(params.byReason)}

[최근 이탈 코멘트]
${commentLines || "(코멘트 없음)"}

반드시 아래 JSON 스키마만 출력하세요:
{
  "headline": "한 줄 핵심 인사이트 제목",
  "summary": "2~3문장의 전환율·이탈 원인 종합 요약",
  "conversionFindings": ["무료→유료 전환율 개선 포인트 2~3개"],
  "churnFindings": ["유료/체험 이탈 핵심 원인 2~3개"],
  "actionPlans": [
    {
      "id": "ACT-1",
      "title": "구체적 개선 과제 제목",
      "priority": "P0|P1|P2",
      "expectedImpact": "예: 체험→유료 전환율 +3~5%p 또는 30일 유지율 개선",
      "component": "PaywallScreen|HomeTab|GymTab|SettingsTab|OutingMode|Onboarding",
      "detail": "앱에서 바로 적용할 수 있는 구체적 실행 방안"
    }
  ]
}`;

      const raw = await this.generateText(prompt, true);
      if (raw) {
        try {
          const parsed = JSON.parse(raw);
          headline = String(parsed.headline || "");
          summary = String(parsed.summary || "");
          if (Array.isArray(parsed.conversionFindings)) {
            conversionFindings = parsed.conversionFindings.slice(0, 4).map(String);
          }
          if (Array.isArray(parsed.churnFindings)) {
            churnFindings = parsed.churnFindings.slice(0, 4).map(String);
          }
          if (Array.isArray(parsed.actionPlans)) {
            actionPlans = parsed.actionPlans.slice(0, 5).map((a: any, idx: number) => ({
              id: String(a.id || `CNV-ACT-${idx + 1}`),
              title: String(a.title || "전환/이탈 개선 과제"),
              priority: (["P0", "P1", "P2"].includes(a.priority) ? a.priority : "P1") as "P0" | "P1" | "P2",
              expectedImpact: String(a.expectedImpact || "전환율·리텐션 개선"),
              component: String(a.component || "PaywallScreen"),
              detail: String(a.detail || "")
            }));
          }
        } catch (err) {
          console.warn("[InsightsReportAgent] conversion insights JSON parse fallback:", err);
        }
      }
    }

    // Deterministic fallback
    if (!headline) {
      const topReasonEntry = Object.entries(params.byReason).sort((a, b) => b[1] - a[1])[0];
      const topReasonLabel = topReasonEntry ? `${reasonNamesKo[topReasonEntry[0]] || topReasonEntry[0]}(${topReasonEntry[1]}건)` : "데이터 수집 대기";
      headline = params.recentComments.length > 0
        ? `최다 이탈 사유 '${topReasonLabel}' 집중 개선 및 체험 D-7 리마인드 강화`
        : "초기 전환·이탈 데이터 수집 준비 완료 — 출시 직후 7일 리텐션·페이월 점검 권장";
    }
    if (!summary) {
      summary = `현재 추적된 전체 사용자 ${params.funnel.totalUsers}명 기준 체험→유료 전환율은 ${params.funnel.conversionRatePct}%, 누적 이탈 피드백은 ${params.recentComments.length}건입니다. 눈먼지 외출모드 사용률(${params.usageSummary.outingAdoptionPct}%)과 1주차 루틴 안착 여부가 유료 전환의 핵심 선행 지표로 작동합니다.`;
    }
    if (conversionFindings.length === 0) {
      conversionFindings = [
        `무료체험(${params.funnel.trialUsers}명) 중 눈 휴식·외출모드(사용률 ${params.usageSummary.outingAdoptionPct}%)를 첫 3일 내 경험한 사용자의 전환 가능성이 높습니다.`,
        `유료 구독 중 연간 플랜 비중(${params.funnel.paidUsers > 0 ? Math.round((params.funnel.paidYearly / params.funnel.paidUsers) * 100) : 0}%)을 높이기 위해 체험 D-7 시점 월간 vs 연간 절약 비교 안내를 강화할 수 있습니다.`
      ];
    }
    if (churnFindings.length === 0) {
      const topReasonEntry = Object.entries(params.byReason).sort((a, b) => b[1] - a[1])[0];
      churnFindings = topReasonEntry
        ? [
            `이탈 피드백 중 '${reasonNamesKo[topReasonEntry[0]] || topReasonEntry[0]}' 비중이 가장 높습니다(${topReasonEntry[1]}건).`,
            `평균 눈 휴식 횟수(${params.usageSummary.avgRests}회)가 낮은 구간에서 해지가 발생하기 쉬워 20초 즉석 휴식 리마인드 최적화가 효과적입니다.`
          ]
        : [
            "아직 수집된 이탈 사유가 없습니다. 앱의 구독 관리·데이터 초기화 화면에서 1-Tap 선택형 사유가 자동 수집됩니다."
          ];
    }
    if (actionPlans.length === 0) {
      actionPlans = [
        {
          id: "CNV-ACT-1",
          title: "무료체험 D-3 핵심 기능(눈먼지·위젯) 안착 가이드 강화",
          priority: "P1",
          expectedImpact: "초기 이탈률 감소 및 체험→유료 전환율 개선",
          component: "HomeTab",
          detail: "첫 3일 동안 홈 위젯 추가와 눈먼지 외출모드 체험을 완료한 사용자에게 루미 축하 배너와 맞춤형 눈 배터리 리포트를 노출합니다."
        },
        {
          id: "CNV-ACT-2",
          title: "가격 부담 이탈군 대상 연간 48% 절약 리마인드 안내",
          priority: "P2",
          expectedImpact: "월간→연간 업그레이드 전환 확대",
          component: "PaywallScreen",
          detail: "체험 만료 3일 전 D-3 시점에 하루 커피 한 잔보다 저렴한 연간 플랜 혜택을 투명하게 안내합니다."
        }
      ];
    }

    return {
      id,
      createdAt: now.toISOString(),
      createdBy: params.createdBy,
      headline,
      summary,
      conversionFindings,
      churnFindings,
      actionPlans
    };
  }

  /**
   * Translates Korean announcement/maintenance copy into all 6 IrisFit languages (ko/en/ja/es/zh/fr)
   * in a single JSON call. Falls back cleanly to Korean if Gemini is unavailable.
   */
  public async translateToAllSixLanguages(koreanText: string): Promise<Record<string, string>> {
    const clean = (koreanText || "").trim().slice(0, 1200);
    const fallback: Record<string, string> = {
      ko: clean,
      en: clean,
      ja: clean,
      es: clean,
      zh: clean,
      fr: clean
    };
    if (!clean || !this.genAI) return fallback;

    const prompt = `Translate the following Korean in-app notice for the eye wellness app "IrisFit" (mascot "Lumi") into natural, concise, polite copy in English (en), Japanese (ja), Spanish (es), Simplified Chinese (zh), and French (fr).
Never include medical diagnosis or treatment claims.
Return ONLY valid JSON with keys: ko, en, ja, es, zh, fr.

Korean text:
${clean}`;

    const raw = await this.generateText(prompt, true);
    if (!raw) return fallback;
    try {
      const parsed = JSON.parse(raw);
      return {
        ko: clean,
        en: String(parsed.en || clean).trim(),
        ja: String(parsed.ja || clean).trim(),
        es: String(parsed.es || clean).trim(),
        zh: String(parsed.zh || clean).trim(),
        fr: String(parsed.fr || clean).trim()
      };
    } catch {
      return fallback;
    }
  }
}
