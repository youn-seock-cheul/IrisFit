import fs from "node:fs";
import path from "node:path";
import { google } from "googleapis";

export interface PolledFeedback {
  source: "GMAIL" | "PLAY_STORE";
  rawFeedback: string;
  userContact?: string;
  reviewId?: string;
}

interface PollerState {
  seenGmailIds: string[];
  seenReviewIds: string[];
}

export class IntakePoller {
  private stateFilePath: string;
  private state: PollerState = { seenGmailIds: [], seenReviewIds: [] };
  private timer: NodeJS.Timeout | null = null;
  private onFeedback: (item: PolledFeedback) => Promise<void>;

  constructor(onFeedback: (item: PolledFeedback) => Promise<void>, storeDir?: string) {
    this.onFeedback = onFeedback;
    const dir = storeDir || path.resolve(process.cwd(), "data");
    this.stateFilePath = path.join(dir, "poller_state.json");
    this.loadState();
  }

  private loadState(): void {
    try {
      if (!fs.existsSync(this.stateFilePath)) return;
      const parsed = JSON.parse(fs.readFileSync(this.stateFilePath, "utf8")) as Partial<PollerState>;
      this.state = {
        seenGmailIds: parsed.seenGmailIds || [],
        seenReviewIds: parsed.seenReviewIds || []
      };
    } catch (err) {
      console.warn("[IntakePoller] Failed to load state:", err);
    }
  }

  private saveState(): void {
    try {
      fs.mkdirSync(path.dirname(this.stateFilePath), { recursive: true });
      // Keep bounded history (last 500 IDs each)
      const trimmed: PollerState = {
        seenGmailIds: this.state.seenGmailIds.slice(-500),
        seenReviewIds: this.state.seenReviewIds.slice(-500)
      };
      fs.writeFileSync(this.stateFilePath, JSON.stringify(trimmed, null, 2), "utf8");
    } catch (err) {
      console.warn("[IntakePoller] Failed to save state:", err);
    }
  }

  start(intervalMinutes: number = Number(process.env.POLL_INTERVAL_MINUTES || 5)): void {
    if (this.timer) return;
    const intervalMs = Math.max(1, intervalMinutes) * 60 * 1000;
    console.log(`[IntakePoller] Started 5-min polling loop (every ${intervalMinutes}m).`);
    this.timer = setInterval(() => {
      this.pollOnce().catch((err) => console.warn("[IntakePoller] Poll cycle failed:", err));
    }, intervalMs);
  }

  stop(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }

  async pollOnce(): Promise<{ gmailCount: number; playReviewCount: number }> {
    const gmailCount = await this.pollGmail();
    const playReviewCount = await this.pollPlayReviews();
    if (gmailCount > 0 || playReviewCount > 0) {
      this.saveState();
    }
    return { gmailCount, playReviewCount };
  }

  private async pollGmail(): Promise<number> {
    const clientId = process.env.GMAIL_CLIENT_ID;
    const clientSecret = process.env.GMAIL_CLIENT_SECRET;
    const refreshToken = process.env.GMAIL_REFRESH_TOKEN;
    if (!clientId || !clientSecret || !refreshToken) {
      return 0;
    }

    let ingested = 0;
    try {
      const oauth2Client = new google.auth.OAuth2(clientId, clientSecret);
      oauth2Client.setCredentials({ refresh_token: refreshToken });
      const gmail = google.gmail({ version: "v1", auth: oauth2Client });

      const gmailQuery =
        process.env.GMAIL_POLL_QUERY ||
        "is:unread newer_than:7d category:primary -from:noreply -from:no-reply";

      const listRes = await gmail.users.messages.list({
        userId: "me",
        q: gmailQuery,
        maxResults: 10
      });

      const messages = listRes.data.messages || [];
      for (const m of messages) {
        const msgId = m.id;
        if (!msgId || this.state.seenGmailIds.includes(msgId)) continue;

        const detail = await gmail.users.messages.get({ userId: "me", id: msgId, format: "full" });
        const headers = detail.data.payload?.headers || [];
        const getHeader = (name: string) =>
          headers.find((h) => h.name?.toLowerCase() === name.toLowerCase())?.value || "";

        const subject = getHeader("subject") || "(제목 없음)";
        const from = getHeader("from");
        const listUnsubscribe = getHeader("list-unsubscribe");
        const precedence = getHeader("precedence").toLowerCase();
        const autoSubmitted = getHeader("auto-submitted").toLowerCase();

        const isAutomatedOrPromo =
          Boolean(listUnsubscribe) ||
          precedence === "bulk" ||
          precedence === "list" ||
          (Boolean(autoSubmitted) && autoSubmitted !== "no") ||
          /noreply|no-reply|newsletter|marketing|mailer-daemon|discover@/i.test(from) ||
          /^\s*(\[광고\]|\(광고\)|광고:|AD:)/i.test(subject);

        if (isAutomatedOrPromo) {
          console.log(`[IntakePoller] Skipped promotional/automated email: ${subject} (${from})`);
          this.state.seenGmailIds.push(msgId);
          this.saveState();
          continue;
        }

        const emailMatch = from.match(/<([^>]+)>/);
        const userContact = emailMatch ? emailMatch[1] : from;
        const snippet = detail.data.snippet || "";

        await this.onFeedback({
          source: "GMAIL",
          rawFeedback: `[제목: ${subject}] ${snippet}`,
          userContact
        });

        await this.markGmailAsRead(gmail, msgId);
        this.state.seenGmailIds.push(msgId);
        ingested += 1;
      }
    } catch (err) {
      console.warn("[IntakePoller] Gmail poll failed:", err);
    }
    return ingested;
  }

  private async markGmailAsRead(
    gmail: ReturnType<typeof google.gmail>,
    msgId: string
  ): Promise<void> {
    try {
      await gmail.users.messages.modify({
        userId: "me",
        id: msgId,
        requestBody: {
          removeLabelIds: ["UNREAD"]
        }
      });
    } catch (err: any) {
      console.warn(
        `[IntakePoller] Failed to mark Gmail ${msgId} as read (ensure https://www.googleapis.com/auth/gmail.modify scope is granted):`,
        err?.message || err
      );
    }
  }

  private async pollPlayReviews(): Promise<number> {
    const serviceAccountJson = process.env.SERVICE_ACCOUNT_JSON;
    const packageName = process.env.ANDROID_PACKAGE_NAME || "com.irisfit.app";
    if (!serviceAccountJson) {
      return 0;
    }

    let ingested = 0;
    try {
      const credentials = JSON.parse(serviceAccountJson);
      const auth = new google.auth.GoogleAuth({
        credentials,
        scopes: ["https://www.googleapis.com/auth/androidpublisher"]
      });
      const androidpublisher = google.androidpublisher({ version: "v3", auth });

      const res = await androidpublisher.reviews.list({
        packageName,
        maxResults: 20
      });

      const reviews = res.data.reviews || [];
      for (const rev of reviews) {
        const reviewId = rev.reviewId;
        if (!reviewId || this.state.seenReviewIds.includes(reviewId)) continue;

        const userComment = rev.comments?.[0]?.userComment;
        const hasDeveloperReply = rev.comments?.some((c) => Boolean(c.developerComment));
        if (!userComment?.text || hasDeveloperReply) {
          this.state.seenReviewIds.push(reviewId);
          continue;
        }

        const rating = userComment.starRating ?? 0;
        await this.onFeedback({
          source: "PLAY_STORE",
          rawFeedback: `[별점: ${rating}점] ${userComment.text}`,
          userContact: rev.authorName || "Play User",
          reviewId
        });

        this.state.seenReviewIds.push(reviewId);
        ingested += 1;
      }
    } catch (err) {
      console.warn("[IntakePoller] Play Store review poll failed:", err);
    }
    return ingested;
  }
}
