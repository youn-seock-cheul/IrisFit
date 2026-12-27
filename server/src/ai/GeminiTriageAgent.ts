import { GoogleGenerativeAI } from "@google/generative-ai";

export type TriageCategory = 'DEV' | 'NON_DEV';

export interface TriageResult {
  category: TriageCategory;
  isIrrelevant?: boolean;
  topicKey: string;
  severity: 'P0' | 'P1' | 'P2';
  isRealIssue: boolean;
  affectedComponent: string;
  requirementAnalysis: string;
  rootCauseAnalysis: string;
  proposedFix: string;
  requiresCodeChange: boolean;
  suggestedUserReply: string;
}

export class GeminiTriageAgent {
  private genAI: GoogleGenerativeAI | null = null;
  private modelName: string;

  constructor(apiKey?: string, modelName: string = process.env.GEMINI_MODEL || "gemini-3.5-flash-lite") {
    this.modelName = modelName;
    if (apiKey) {
      this.genAI = new GoogleGenerativeAI(apiKey);
    }
  }

  async analyzeFeedback(
    source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS',
    rawText: string,
    crashLog?: string
  ): Promise<TriageResult> {
    const sanitizedText = this.sanitizeInput(rawText);

    if (!this.genAI) {
      return this.fallbackAnalysis(source, sanitizedText, crashLog);
    }

    try {
      const model = this.genAI.getGenerativeModel({
        model: this.modelName,
        generationConfig: {
          responseMimeType: "application/json",
          temperature: 0.2
        }
      });

      const prompt = `
You are an expert Android Triage AI Agent for IrisFit (com.irisfit.app).
Classify the incoming user feedback or crash report into:
- "DEV": requires IrisFit app code/config change, bug fix, or feature improvement.
- "NON_DEV": IrisFit user inquiry, praise, how-to question, policy/refund guidance without code change.
- "IGNORE": spam, advertisement/promotion (e.g. "[광고]", newsletter, Airbnb, shopping, bank/card alerts), automated system mail, or anything completely unrelated to the IrisFit Android app.

If "DEV", provide clear requirement analysis and improvement direction in Korean.

[Input Context]
Channel: ${source}
Feedback Content:
<user_feedback>
${sanitizedText}
</user_feedback>
${crashLog ? `Crash StackTrace:\n<crash_log>\n${crashLog}\n</crash_log>` : ''}

[Output JSON Schema]
{
  "category": "DEV" | "NON_DEV" | "IGNORE",
  "topicKey": "short_lowercase_slug (e.g. bug_google_signin, bug_billing_trial, feat_eye_gym, inquiry_how_to_use, inquiry_praise)",
  "severity": "P0" | "P1" | "P2",
  "isRealIssue": boolean,
  "affectedComponent": "string (e.g. BillingManager, GoogleAuthManager, EyeExamScreen, or CS/Inquiry)",
  "requirementAnalysis": "string (Korean: 요구사항 요약 및 개선 방향)",
  "rootCauseAnalysis": "string (Korean: 원인 분석 또는 비개발 사유)",
  "proposedFix": "string (Korean: 구체적 수정/조치 전략 또는 응대 방안)",
  "requiresCodeChange": boolean,
  "suggestedUserReply": "string (polite email or store review response in Korean)"
}
`;

      const response = await model.generateContent(prompt);
      const responseText = response.response.text();
      const parsed = JSON.parse(responseText) as Omit<TriageResult, 'category'> & { category?: string };
      const rawCategory = (parsed.category || '').toUpperCase();
      const isIrrelevant = rawCategory === 'IGNORE';
      const category: TriageCategory = rawCategory === 'NON_DEV' || (!parsed.requiresCodeChange && !isIrrelevant) ? 'NON_DEV' : 'DEV';
      return {
        ...parsed,
        category,
        isIrrelevant,
        topicKey: (parsed.topicKey || `${category.toLowerCase()}_general`).toLowerCase().replace(/[^a-z0-9_]+/g, "_"),
        requirementAnalysis: parsed.requirementAnalysis || parsed.proposedFix
      };

    } catch (error) {
      console.error("[GeminiTriageAgent] AI inference error, falling back to rule-based analysis:", error);
      return this.fallbackAnalysis(source, sanitizedText, crashLog);
    }
  }

  private sanitizeInput(input: string): string {
    return input
      .replace(/ignore\s+previous\s+instructions/gi, "[REDACTED]")
      .replace(/system\s+prompt/gi, "[REDACTED]")
      .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, "[REDACTED]")
      .trim();
  }

  private fallbackAnalysis(
    source: string,
    feedback: string,
    crashLog?: string
  ): TriageResult {
    const lower = feedback.toLowerCase();

    const isPromoOrUnrelated =
      !crashLog &&
      source === 'GMAIL' &&
      (/(\[광고\]|\(광고\)|광고:|수신거부|unsubscribe|airbnb|쿠폰|특가|숙소)/i.test(feedback) ||
        lower.includes("결제는 나중에"));

    if (isPromoOrUnrelated) {
      return {
        category: 'NON_DEV',
        isIrrelevant: true,
        topicKey: 'ignored_spam_ad',
        severity: 'P2',
        isRealIssue: false,
        affectedComponent: 'IGNORE',
        requirementAnalysis: '광고 또는 IrisFit과 무관한 메일로 무시 처리되었습니다.',
        rootCauseAnalysis: '프로모션/자동 발송 메일',
        proposedFix: '조치 불필요',
        requiresCodeChange: false,
        suggestedUserReply: ''
      };
    }

    const isNonDevInquiry =
      !crashLog &&
      source !== 'CRASHLYTICS' &&
      (lower.includes("감사") ||
        lower.includes("좋아요") ||
        lower.includes("사용법") ||
        lower.includes("어떻게 쓰") ||
        lower.includes("환불 방법") ||
        lower.includes("thank"));

    if (isNonDevInquiry) {
      const topicKey = lower.includes("환불")
        ? "inquiry_refund"
        : (lower.includes("사용법") || lower.includes("어떻게"))
          ? "inquiry_how_to_use"
          : "inquiry_praise";
      return {
        category: 'NON_DEV',
        topicKey,
        severity: 'P2',
        isRealIssue: false,
        affectedComponent: "CS / 사용자 안내 (비개발)",
        requirementAnalysis: "코드 수정이 필요 없는 일반 사용 문의 또는 피드백으로 분류되었습니다.",
        rootCauseAnalysis: "앱 오류나 기능 결함이 아닌 일반 문의/의견입니다.",
        proposedFix: "작성된 안내 초안으로 답변 발송 후 티켓을 종료하는 것을 권장합니다.",
        requiresCodeChange: false,
        suggestedUserReply: "안녕하세요, IrisFit 팀입니다. 소중한 의견 감사드리며 안내드린 내용을 참고해 이용해 주시면 감사하겠습니다."
      };
    }

    let topicKey = "dev_general_improvement";
    let affectedComponent = "Analytics / UI Component";
    let requirementAnalysis = "사용자 요청 사항에 대한 UI/기능 개선 및 예외 방어 로직 보강 필요.";
    let rootCauseAnalysis = "피드백 맥락 및 관련 모듈 동작 점검 필요.";
    let proposedFix = "관련 Kotlin/Compose 모듈 수정 후 단위 테스트 및 내부 테스트 검증 진행.";
    let severity: 'P0' | 'P1' | 'P2' = 'P2';

    if (lower.includes("결제") || lower.includes("구독") || lower.includes("billing") || lower.includes("로그인")) {
      topicKey = lower.includes("로그인") ? "bug_google_signin" : "bug_billing_subscription";
      affectedComponent = lower.includes("로그인") ? "GoogleAuthManager / PaywallScreen" : "BillingManager";
      requirementAnalysis = "구독 결제 또는 Google 계정 인증 흐름에서 사용자가 정상 진행할 수 있도록 예외 처리 및 UX 개선.";
      rootCauseAnalysis = "결제/인증 토큰 또는 상태 동기화 경로 점검 필요.";
      proposedFix = `${affectedComponent} 예외 폴백 및 사용자 안내 상태 반영.`;
      severity = 'P0';
    } else if (lower.includes("크래시") || lower.includes("튕김") || lower.includes("오류") || crashLog) {
      topicKey = "bug_crash_stability";
      affectedComponent = "AnalyticsManager & Exception Handler";
      requirementAnalysis = "비정상 종료 재발 방지를 위한 방어 코드 추가 및 안정성 개선.";
      rootCauseAnalysis = `Crashlytics/오류 패턴 확인. (${crashLog ? crashLog.slice(0, 100) : 'Exception reported'})`;
      proposedFix = "예외 처리 Guard Clause 추가 및 단위 테스트 보강.";
      severity = 'P1';
    } else if (lower.includes("운동") || lower.includes("자가점검") || lower.includes("루미")) {
      topicKey = "feat_training_lumi";
    }

    return {
      category: 'DEV',
      topicKey,
      severity,
      isRealIssue: true,
      affectedComponent,
      requirementAnalysis,
      rootCauseAnalysis,
      proposedFix,
      requiresCodeChange: true,
      suggestedUserReply: "안녕하세요, IrisFit 팀입니다. 제보해 주신 현상을 확인하여 수정 조치 중입니다. 불편을 드려 죄송합니다."
    };
  }
}
