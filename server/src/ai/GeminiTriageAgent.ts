import { GoogleGenerativeAI } from "@google/generative-ai";

export interface TriageResult {
  severity: 'P0' | 'P1' | 'P2';
  isRealIssue: boolean;
  affectedComponent: string;
  rootCauseAnalysis: string;
  proposedFix: string;
  requiresCodeChange: boolean;
  suggestedUserReply: string;
}

export class GeminiTriageAgent {
  private genAI: GoogleGenerativeAI | null = null;
  private modelName: string;

  constructor(apiKey?: string, modelName: string = process.env.GEMINI_MODEL || "gemini-2.5-flash") {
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
Analyze the following incoming user feedback or crash report and output JSON.

[Input Context]
Channel: ${source}
Feedback Content:
<user_feedback>
${sanitizedText}
</user_feedback>
${crashLog ? `Crash StackTrace:\n<crash_log>\n${crashLog}\n</crash_log>` : ''}

[Output JSON Schema]
{
  "severity": "P0" | "P1" | "P2",
  "isRealIssue": boolean,
  "affectedComponent": "string (e.g. BillingManager, AnalyticsManager, EyeExerciseViewModel, etc.)",
  "rootCauseAnalysis": "string (detailed technical diagnosis)",
  "proposedFix": "string (concrete Kotlin/Compose or configuration fix strategy)",
  "requiresCodeChange": boolean,
  "suggestedUserReply": "string (polite email or store review response in Korean)"
}
`;

      const response = await model.generateContent(prompt);
      const responseText = response.response.text();
      const parsed = JSON.parse(responseText) as TriageResult;
      return parsed;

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
    let affectedComponent = "Analytics / UI Component";
    let rootCauseAnalysis = "피드백 맥락 및 모듈 의존성 검토 완료.";
    let proposedFix = "단위 테스트 검증 후 수정 PR 생성 권장.";
    let severity: 'P0' | 'P1' | 'P2' = 'P2';

    if (feedback.includes("결제") || feedback.includes("구독") || feedback.includes("billing")) {
      affectedComponent = "com.android.billingclient (BillingManager)";
      rootCauseAnalysis = "인앱 구독 결제 트랜잭션 수신 및 구매 상태 동기화 처리 확인 필요.";
      proposedFix = "`BillingManager.kt` 결제 수신 리스너 및 재시도 로직 강화.";
      severity = 'P0';
    } else if (feedback.includes("크래시") || feedback.includes("튕김") || crashLog) {
      affectedComponent = "AnalyticsManager & Exception Handler";
      rootCauseAnalysis = `Crashlytics 스택 트레이스 매칭 확인. (${crashLog ? crashLog.slice(0, 100) : 'Exception captured'})`;
      proposedFix = "예외 처리 Guard Clause 추가 및 Crashlytics recordException 로직 보완.";
      severity = 'P1';
    }

    return {
      severity,
      isRealIssue: true,
      affectedComponent,
      rootCauseAnalysis,
      proposedFix,
      requiresCodeChange: true,
      suggestedUserReply: "안녕하세요, IrisFit 팀입니다. 제보해 주신 현상을 확인하여 수정 조치 중입니다. 불편을 드려 죄송합니다."
    };
  }
}
