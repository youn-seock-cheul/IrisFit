import { google } from "googleapis";

export interface UserReplyRequest {
  ticketId: string;
  source: "GMAIL" | "PLAY_STORE" | "CRASHLYTICS";
  userContact?: string;
  reviewId?: string;
  replyText: string;
}

export interface UserReplyResult {
  sent: boolean;
  channel: string;
  detail: string;
}

export class ReplyService {
  async sendCompletionReply(req: UserReplyRequest): Promise<UserReplyResult> {
    if (req.source === "CRASHLYTICS") {
      return {
        sent: false,
        channel: "INTERNAL_ONLY",
        detail: "시스템 크래시 알림 티켓으로 외부 사용자 회신 대상이 아닙니다."
      };
    }

    if (req.source === "GMAIL") {
      return this.sendGmailReply(req);
    }

    if (req.source === "PLAY_STORE") {
      return this.sendPlayReviewReply(req);
    }

    return { sent: false, channel: "UNKNOWN", detail: "지원하지 않는 회신 채널입니다." };
  }

  private async sendGmailReply(req: UserReplyRequest): Promise<UserReplyResult> {
    const clientId = process.env.GMAIL_CLIENT_ID;
    const clientSecret = process.env.GMAIL_CLIENT_SECRET;
    const refreshToken = process.env.GMAIL_REFRESH_TOKEN;
    const senderEmail = process.env.GMAIL_SENDER_EMAIL || "me";

    if (!req.userContact || !req.userContact.includes("@")) {
      return {
        sent: false,
        channel: "GMAIL",
        detail: "수신자 이메일 주소가 없어 회신 초안만 기록했습니다."
      };
    }

    if (!clientId || !clientSecret || !refreshToken) {
      return {
        sent: false,
        channel: "GMAIL_DRAFT",
        detail: `Gmail OAuth 설정 미완료로 초안 보관 (${req.userContact}): "${req.replyText}"`
      };
    }

    try {
      const oauth2Client = new google.auth.OAuth2(clientId, clientSecret);
      oauth2Client.setCredentials({ refresh_token: refreshToken });
      const gmail = google.gmail({ version: "v1", auth: oauth2Client });

      const subject = `[IrisFit] 소중한 의견이 정상적으로 접수되었습니다 (#${req.ticketId})`;
      const rawMessage = [
        `From: ${senderEmail}`,
        `To: ${req.userContact}`,
        `Subject: =?UTF-8?B?${Buffer.from(subject).toString("base64")}?=`,
        "MIME-Version: 1.0",
        "Content-Type: text/plain; charset=UTF-8",
        "",
        req.replyText
      ].join("\r\n");

      const encoded = Buffer.from(rawMessage)
        .toString("base64")
        .replace(/\+/g, "-")
        .replace(/\//g, "_")
        .replace(/=+$/, "");

      await gmail.users.messages.send({
        userId: "me",
        requestBody: { raw: encoded }
      });

      return {
        sent: true,
        channel: "GMAIL",
        detail: `${req.userContact}로 완료 안내 메일 발송 완료`
      };
    } catch (err: any) {
      return {
        sent: false,
        channel: "GMAIL_ERROR",
        detail: `Gmail 발송 실패: ${err?.message || err}`
      };
    }
  }

  private async sendPlayReviewReply(req: UserReplyRequest): Promise<UserReplyResult> {
    const serviceAccountJson = process.env.SERVICE_ACCOUNT_JSON;
    const packageName = process.env.ANDROID_PACKAGE_NAME || "com.irisfit.app";

    if (!req.reviewId) {
      return {
        sent: false,
        channel: "PLAY_STORE_DRAFT",
        detail: `Play Store reviewId가 없어 답글 초안만 기록했습니다: "${req.replyText}"`
      };
    }

    if (!serviceAccountJson) {
      return {
        sent: false,
        channel: "PLAY_STORE_DRAFT",
        detail: `SERVICE_ACCOUNT_JSON 미설정으로 리뷰 답글 초안 보관 (reviewId=${req.reviewId})`
      };
    }

    try {
      const credentials = JSON.parse(serviceAccountJson);
      const auth = new google.auth.GoogleAuth({
        credentials,
        scopes: ["https://www.googleapis.com/auth/androidpublisher"]
      });
      const androidpublisher = google.androidpublisher({ version: "v3", auth });

      await androidpublisher.reviews.reply({
        packageName,
        reviewId: req.reviewId,
        requestBody: {
          replyText: req.replyText.slice(0, 350)
        }
      });

      return {
        sent: true,
        channel: "PLAY_STORE",
        detail: `Google Play 리뷰(${req.reviewId}) 답글 등록 완료`
      };
    } catch (err: any) {
      return {
        sent: false,
        channel: "PLAY_STORE_ERROR",
        detail: `Play 리뷰 답글 등록 실패: ${err?.message || err}`
      };
    }
  }
}
