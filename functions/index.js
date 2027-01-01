const { createHash } = require("node:crypto");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const { onMessagePublished } = require("firebase-functions/v2/pubsub");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { FieldValue, Timestamp, getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { GoogleAuth } = require("google-auth-library");

initializeApp();

const db = getFirestore();
const CHEER_MESSAGES = "cheer_messages";
const CHEER_REACTIONS = "cheer_reactions";
const USER_DEVICES = "user_devices";
const HANDLES = "handles";
const RATE_LIMITS = "cheer_rate_limits";
const COOLDOWN_MS = 10 * 1000;
const DUPLICATE_WINDOW_MS = 24 * 60 * 60 * 1000;
const NOTIFICATION_CHANNEL_ID = "irisfit_cheer_channel_v2";

function normalizeHandle(value) {
    return typeof value === "string" ? value.trim().toLowerCase() : "";
}

/** Recompute canonical keys on the trusted server; Firestore Rules cannot calculate SHA-256. */
function handleKeyFor(normalizedHandle) {
    return createHash("sha256").update(normalizedHandle, "utf8").digest("hex");
}

function safeErrorCode(error) {
    const code = typeof error?.code === "string" ? error.code : "";
    return code.replace(/[^a-zA-Z0-9_./-]/g, "").slice(0, 80) || "fcm_send_failed";
}

function asMillis(value) {
    return value && typeof value.toMillis === "function" ? value.toMillis() : 0;
}

function isValidCheer(data) {
    return typeof data.senderUid === "string" &&
        data.senderUid.length > 0 &&
        typeof data.senderHandle === "string" &&
        data.senderHandle.length > 0 &&
        data.senderHandle.length <= 21 &&
        typeof data.recipientUid === "string" &&
        data.recipientUid.length > 0 &&
        data.recipientUid !== data.senderUid &&
        typeof data.recipientHandle === "string" &&
        data.recipientHandle.length > 0 &&
        data.recipientHandle.length <= 21 &&
        typeof data.recipientHandleKey === "string" &&
        /^[0-9a-f]{64}$/.test(data.recipientHandleKey) &&
        data.recipientHandleKey === handleKeyFor(normalizeHandle(data.recipientHandle)) &&
        typeof data.message === "string" &&
        data.message.trim().length > 0 &&
        data.message.length <= 120 &&
        data.status === "pending" &&
        data.recipientAcknowledged === false &&
        typeof data.createdAt?.toMillis === "function";
}

/**
 * Claims each new cheer once, checks server-side abuse limits, and records the
 * FCM request result on the original durable message. Admin SDK writes bypass
 * Firestore Security Rules, so every client-originated field is validated here.
 */
exports.sendCheerPushNotification = onDocumentCreated(
    `${CHEER_MESSAGES}/{messageId}`,
    async (event) => {
        const snapshot = event.data;
        if (!snapshot) return;

        const messageRef = snapshot.ref;
        const messageId = event.params.messageId;
        try {
            const claim = await db.runTransaction(async (transaction) => {
                const messageSnapshot = await transaction.get(messageRef);
                if (!messageSnapshot.exists) return null;

                const current = messageSnapshot.data();
                if (current.status !== "pending") return null;

                if (!isValidCheer(current)) {
                    transaction.update(messageRef, {
                        status: "failed",
                        deliveryError: "invalid_message",
                        recipientAcknowledged: true,
                        recipientDisposition: "rejected",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                const senderRef = db.collection("users").doc(current.senderUid);
                const deviceRef = db.collection(USER_DEVICES).doc(current.recipientUid);
                const senderHandleKey = handleKeyFor(normalizeHandle(current.senderHandle));
                const senderHandleRef = db.collection(HANDLES).doc(senderHandleKey);
                const recipientHandleRef = db.collection(HANDLES).doc(current.recipientHandleKey);
                const rateRef = db.collection(RATE_LIMITS).doc(current.senderUid);
                const senderSnapshot = await transaction.get(senderRef);
                const senderHandleSnapshot = await transaction.get(senderHandleRef);
                const deviceSnapshot = await transaction.get(deviceRef);
                const recipientHandleSnapshot = await transaction.get(recipientHandleRef);
                const rateSnapshot = await transaction.get(rateRef);
                const normalizedSenderHandle = normalizeHandle(current.senderHandle);
                const normalizedRecipientHandle = normalizeHandle(current.recipientHandle);

                if (!senderSnapshot.exists ||
                    senderSnapshot.get("handle") !== current.senderHandle ||
                    senderSnapshot.get("handleKey") !== senderHandleKey ||
                    senderSnapshot.get("normalizedHandle") !== normalizedSenderHandle ||
                    !senderHandleSnapshot.exists ||
                    senderHandleSnapshot.get("uid") !== current.senderUid ||
                    senderHandleSnapshot.get("handle") !== current.senderHandle ||
                    senderHandleSnapshot.get("normalizedHandle") !== normalizedSenderHandle ||
                    !recipientHandleSnapshot.exists ||
                    recipientHandleSnapshot.get("uid") !== current.recipientUid ||
                    recipientHandleSnapshot.get("handle") !== current.recipientHandle ||
                    recipientHandleSnapshot.get("normalizedHandle") !== normalizedRecipientHandle) {
                    transaction.update(messageRef, {
                        status: "failed",
                        deliveryError: "profile_changed",
                        recipientAcknowledged: true,
                        recipientDisposition: "rejected",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                const now = Date.now();
                const rate = rateSnapshot.exists ? rateSnapshot.data() : {};
                const lastSentAt = asMillis(rate.lastSentAt);
                if (lastSentAt > 0 && now - lastSentAt < COOLDOWN_MS) {
                    transaction.update(messageRef, {
                        status: "failed",
                        deliveryError: "cooldown",
                        recipientAcknowledged: true,
                        recipientDisposition: "rejected",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                const recentRecipients = {};
                const storedRecipients = rate.recentRecipients || {};
                for (const [recipientUid, timestamp] of Object.entries(storedRecipients)) {
                    const sentAt = asMillis(timestamp);
                    if (sentAt > now - DUPLICATE_WINDOW_MS) {
                        recentRecipients[recipientUid] = timestamp;
                    }
                }
                if (asMillis(recentRecipients[current.recipientUid]) > 0) {
                    transaction.update(messageRef, {
                        status: "failed",
                        deliveryError: "duplicate_recipient",
                        recipientAcknowledged: true,
                        recipientDisposition: "rejected",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                recentRecipients[current.recipientUid] = Timestamp.fromMillis(now);
                transaction.set(rateRef, {
                    lastSentAt: Timestamp.fromMillis(now),
                    recentRecipients,
                    updatedAt: FieldValue.serverTimestamp()
                }, { merge: true });

                const installationId = deviceSnapshot.get("installationId");
                if (typeof installationId !== "string" || installationId.length === 0) {
                    transaction.update(messageRef, {
                        status: "failed",
                        deliveryError: "recipient_device_missing",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                transaction.update(messageRef, {
                    status: "sending",
                    updatedAt: FieldValue.serverTimestamp()
                });
                return { installationId, current };
            });

            if (!claim) return;

            try {
                const responseId = await getMessaging().send({
                    token: claim.installationId,
                    notification: {
                        title: "IrisFit",
                        body: claim.current.message
                    },
                    data: {
                        target_screen: "cheer",
                        notificationType: "cheer",
                        messageId,
                        senderHandle: claim.current.senderHandle,
                        message: claim.current.message
                    },
                    android: {
                        priority: "high",
                        notification: {
                            channelId: NOTIFICATION_CHANNEL_ID,
                            priority: "high",
                            defaultSound: true,
                            defaultVibrateTimings: true
                        }
                    }
                });

                await messageRef.update({
                    status: "sent",
                    sentAt: FieldValue.serverTimestamp(),
                    fcmMessageId: responseId,
                    deliveryError: FieldValue.delete(),
                    updatedAt: FieldValue.serverTimestamp()
                });
            } catch (error) {
                const errorCode = safeErrorCode(error);
                console.error("Cheer FCM send failed", { messageId, errorCode });
                await messageRef.update({
                    status: "failed",
                    deliveryError: errorCode,
                    updatedAt: FieldValue.serverTimestamp()
                });
            }
        } catch (error) {
            const errorCode = safeErrorCode(error);
            console.error("Cheer delivery processing failed", { messageId, errorCode });
            await messageRef.update({
                status: "failed",
                deliveryError: errorCode,
                updatedAt: FieldValue.serverTimestamp()
            });
        }
    }
);

/**
 * Sends a one-time thanks notification to the original sender. It creates no
 * cheer_messages document, so thank-you reactions cannot occupy inbox slots or
 * start a reply loop.
 */
exports.sendCheerReactionNotification = onDocumentCreated(
    `${CHEER_REACTIONS}/{messageId}`,
    async (event) => {
        const snapshot = event.data;
        if (!snapshot) return;

        const reactionRef = snapshot.ref;
        const messageId = event.params.messageId;
        try {
            const claim = await db.runTransaction(async (transaction) => {
                const reactionSnapshot = await transaction.get(reactionRef);
                if (!reactionSnapshot.exists || reactionSnapshot.get("status") !== "pending") return null;

                const reaction = reactionSnapshot.data();
                if (reaction.messageId !== messageId ||
                    typeof reaction.fromUid !== "string" ||
                    typeof reaction.toUid !== "string" ||
                    reaction.fromUid === reaction.toUid ||
                    reaction.reactionCode !== "thanks") {
                    transaction.update(reactionRef, {
                        status: "failed",
                        deliveryError: "invalid_reaction",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                const cheerRef = db.collection(CHEER_MESSAGES).doc(messageId);
                const cheerSnapshot = await transaction.get(cheerRef);
                if (!cheerSnapshot.exists ||
                    cheerSnapshot.get("recipientUid") !== reaction.fromUid ||
                    cheerSnapshot.get("senderUid") !== reaction.toUid ||
                    cheerSnapshot.get("recipientAcknowledged") !== true) {
                    transaction.update(reactionRef, {
                        status: "failed",
                        deliveryError: "invalid_reaction_target",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                const deviceRef = db.collection(USER_DEVICES).doc(reaction.toUid);
                const senderRef = db.collection("users").doc(reaction.fromUid);
                const deviceSnapshot = await transaction.get(deviceRef);
                const senderSnapshot = await transaction.get(senderRef);
                const installationId = deviceSnapshot.get("installationId");
                if (typeof installationId !== "string" || installationId.length === 0) {
                    transaction.update(reactionRef, {
                        status: "failed",
                        deliveryError: "recipient_device_missing",
                        updatedAt: FieldValue.serverTimestamp()
                    });
                    return null;
                }

                transaction.update(reactionRef, {
                    status: "sending",
                    updatedAt: FieldValue.serverTimestamp()
                });
                return {
                    installationId,
                    senderHandle: senderSnapshot.get("handle") || "IrisFit",
                };
            });

            if (!claim) return;

            try {
                const responseId = await getMessaging().send({
                    token: claim.installationId,
                    notification: {
                        title: "IrisFit",
                        body: `${claim.senderHandle} sent you a thank-you.`
                    },
                    data: {
                        target_screen: "cheer",
                        notificationType: "cheer_reaction",
                        messageId,
                        senderHandle: claim.senderHandle
                    },
                    android: {
                        priority: "high",
                        notification: {
                            channelId: NOTIFICATION_CHANNEL_ID,
                            priority: "high",
                            defaultSound: true
                        }
                    }
                });

                await reactionRef.update({
                    status: "sent",
                    sentAt: FieldValue.serverTimestamp(),
                    fcmMessageId: responseId,
                    deliveryError: FieldValue.delete(),
                    updatedAt: FieldValue.serverTimestamp()
                });
            } catch (error) {
                const errorCode = safeErrorCode(error);
                console.error("Cheer reaction FCM send failed", { messageId, errorCode });
                await reactionRef.update({
                    status: "failed",
                    deliveryError: errorCode,
                    updatedAt: FieldValue.serverTimestamp()
                });
            }
        } catch (error) {
            const errorCode = safeErrorCode(error);
            console.error("Cheer reaction processing failed", { messageId, errorCode });
            await reactionRef.update({
                status: "failed",
                deliveryError: errorCode,
                updatedAt: FieldValue.serverTimestamp()
            });
        }
    }
);

// ============================================================================
// Google Play Billing Subscription Verification & RTDN (billing.md §4 & §7)
// ============================================================================

const PLAY_PACKAGE_NAME = "com.irisfit.app";
const SUBSCRIPTION_TOKENS = "subscription_tokens";
const RTDN_TOPIC = "play-billing-rtdn";
const RTDN_SUBSCRIPTION_REVOKED = 12;
const VAULT_RETENTION_DAYS = 365;
const VAULT_RETENTION_MS = VAULT_RETENTION_DAYS * 24 * 60 * 60 * 1000;

const playAuth = new GoogleAuth({
    scopes: ["https://www.googleapis.com/auth/androidpublisher"]
});

function sha256Hex(value) {
    return createHash("sha256").update(String(value || ""), "utf8").digest("hex");
}

/**
 * Fetches authoritative subscription state from Google Play Developer API
 * `purchases.subscriptionsv2.get` and maps it to IrisFit's canonical 7 states.
 */
async function queryPlaySubscriptionV2(purchaseToken, notificationType = 0) {
    const client = await playAuth.getClient();
    const tokenRes = await client.getAccessToken();
    const accessToken = typeof tokenRes === "string" ? tokenRes : tokenRes?.token;
    if (!accessToken) {
        throw new Error("play_oauth_token_unavailable");
    }

    const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(PLAY_PACKAGE_NAME)}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`;
    const response = await fetch(url, {
        method: "GET",
        headers: {
            Authorization: `Bearer ${accessToken}`,
            Accept: "application/json"
        }
    });

    if (!response.ok) {
        const errBody = await response.text().catch(() => "");
        throw new Error(`play_api_http_${response.status}:${errBody.slice(0, 160)}`);
    }

    const data = await response.json();
    const lineItem = Array.isArray(data.lineItems) && data.lineItems.length > 0 ? data.lineItems[0] : {};
    const expiryTimeMillis = lineItem.expiryTime ? Date.parse(lineItem.expiryTime) || 0 : 0;
    const basePlanId = lineItem.offerDetails?.basePlanId ||
        (lineItem.productId === "irisfit_pro_yearly" ? "yearly" : "monthly");
    const offerId = lineItem.offerDetails?.offerId || "";
    const offerTags = Array.isArray(lineItem.offerDetails?.offerTags) ? lineItem.offerDetails.offerTags : [];
    const autoRenewEnabled = Boolean(lineItem.autoRenewingPlan?.autoRenewEnabled);
    const playState = data.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED";
    const now = Date.now();

    let status = "EXPIRED";
    let isInGracePeriod = false;

    if (notificationType === RTDN_SUBSCRIPTION_REVOKED) {
        status = "REFUNDED";
    } else if (playState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD") {
        status = "BILLING_RETRY";
        isInGracePeriod = true;
    } else if (playState === "SUBSCRIPTION_STATE_ON_HOLD") {
        status = "BILLING_RETRY";
        isInGracePeriod = false;
    } else if (playState === "SUBSCRIPTION_STATE_CANCELED") {
        status = expiryTimeMillis > now ? "CANCELED" : "EXPIRED";
    } else if (playState === "SUBSCRIPTION_STATE_ACTIVE") {
        const isTrialOffer = Boolean(offerId) ||
            offerTags.some((tag) => /trial|60d|free/i.test(String(tag)));
        status = isTrialOffer ? "TRIAL" : "ACTIVE";
    } else if (playState === "SUBSCRIPTION_STATE_EXPIRED") {
        const hasRevocationContext = Boolean(data.canceledStateContext?.developerInitiatedCancellation);
        status = hasRevocationContext ? "REFUNDED" : "EXPIRED";
    }

    return {
        status,
        basePlanId,
        expiryTimeMillis,
        isAutoRenewing: autoRenewEnabled && (status === "TRIAL" || status === "ACTIVE" || status === "BILLING_RETRY"),
        isInGracePeriod,
        playSubscriptionState: playState,
        obfuscatedExternalAccountId: data.externalAccountIdentifiers?.obfuscatedExternalAccountId || ""
    };
}

/**
 * Mirrors SubscriptionState.isUnlocked on the server: TRIAL/ACTIVE, CANCELED within the paid
 * period, and BILLING_RETRY in the grace period keep full entitlement. NONE, EXPIRED, REFUNDED
 * and on-hold BILLING_RETRY (outside grace) have none.
 */
function hasVaultRetentionEntitlement(status, isInGracePeriod, expiryTimeMillis) {
    switch (status) {
        case "TRIAL":
        case "ACTIVE":
            return true;
        case "CANCELED":
            return expiryTimeMillis > Date.now();
        case "BILLING_RETRY":
            return isInGracePeriod === true;
        default:
            return false;
    }
}

/**
 * Enforces the 1-year post-expiry retention rule on the cloud vault
 * `users/{uid}/vault/lumi_friends`:
 * - Entitled (active / trial / grace / resubscribed): clears `vaultExpireAt` so the TTL never deletes it.
 * - Not entitled (expired / revoked / refunded / on-hold): sets `vaultExpireAt` to now + 365 days,
 *   only when it is not already set, so repeated RTDN events never extend the deadline.
 * Actual deletion is done by the Firestore TTL policy on field `vaultExpireAt` (enabled once in
 * Firebase Console); local device data is never deleted here.
 */
async function syncVaultRetention(uid, status, isInGracePeriod, expiryTimeMillis) {
    if (!uid) return;
    const entitled = hasVaultRetentionEntitlement(status, isInGracePeriod, expiryTimeMillis);
    const vaultRef = db.collection("users").doc(uid).collection("vault").doc("lumi_friends");
    try {
        await db.runTransaction(async (tx) => {
            const snap = await tx.get(vaultRef);
            if (entitled) {
                if (snap.exists && snap.get("vaultExpireAt") !== undefined) {
                    tx.update(vaultRef, { vaultExpireAt: FieldValue.delete() });
                }
                return;
            }
            const current = snap.exists ? snap.get("vaultExpireAt") : undefined;
            if (typeof current?.toMillis === "function") return;
            tx.set(vaultRef, {
                vaultExpireAt: Timestamp.fromMillis(Date.now() + VAULT_RETENTION_MS)
            }, { merge: true });
        });
    } catch (error) {
        console.error("Vault retention update failed", { uid, errorCode: safeErrorCode(error) });
    }
}

/**
 * HTTPS endpoint invoked by the Android client immediately after purchase / restore.
 * Verifies Firebase ID token, enforces 1:1 `purchaseToken` <-> `uid` ownership, queries
 * Google Play `purchases.subscriptionsv2.get`, and writes `users/{uid}/subscription/current`.
 */
exports.verifyPlaySubscription = onRequest(async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "method_not_allowed" });
        return;
    }

    const authHeader = req.get("Authorization") || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
        res.status(401).json({ error: "missing_auth_token" });
        return;
    }

    let uid;
    try {
        const decoded = await getAuth().verifyIdToken(match[1]);
        uid = decoded.uid;
    } catch (error) {
        res.status(401).json({ error: "invalid_auth_token" });
        return;
    }

    const purchaseToken = typeof req.body?.purchaseToken === "string" ? req.body.purchaseToken.trim() : "";
    if (!purchaseToken || purchaseToken.length > 512) {
        res.status(400).json({ error: "invalid_purchase_token" });
        return;
    }

    try {
        const verified = await queryPlaySubscriptionV2(purchaseToken);
        const tokenHash = sha256Hex(purchaseToken);
        const uidHash = sha256Hex(uid);
        const tokenRef = db.collection(SUBSCRIPTION_TOKENS).doc(tokenHash);
        const subRef = db.collection("users").doc(uid).collection("subscription").doc("current");

        // Enforce 1:1 token ownership & obfuscatedExternalAccountId match (billing.md §5)
        const binding = await db.runTransaction(async (tx) => {
            const existing = await tx.get(tokenRef);
            if (existing.exists && existing.get("ownerUid") && existing.get("ownerUid") !== uid) {
                return { mismatch: true };
            }
            if (verified.obfuscatedExternalAccountId && verified.obfuscatedExternalAccountId !== uidHash) {
                return { mismatch: true };
            }

            tx.set(tokenRef, {
                ownerUid: uid,
                obfuscatedAccountId: uidHash,
                basePlanId: verified.basePlanId,
                status: verified.status,
                updatedAt: FieldValue.serverTimestamp()
            }, { merge: true });

            tx.set(subRef, {
                status: verified.status,
                basePlanId: verified.basePlanId,
                expiryTimeMillis: verified.expiryTimeMillis,
                isAutoRenewing: verified.isAutoRenewing,
                isInGracePeriod: verified.isInGracePeriod,
                purchaseToken,
                accountMismatch: false,
                playSubscriptionState: verified.playSubscriptionState,
                updatedAt: FieldValue.serverTimestamp()
            }, { merge: true });

            return { mismatch: false };
        });

        if (binding.mismatch) {
            await subRef.set({
                status: "NONE",
                accountMismatch: true,
                isAutoRenewing: false,
                isInGracePeriod: false,
                updatedAt: FieldValue.serverTimestamp()
            }, { merge: true });
            res.status(200).json({
                status: "NONE",
                basePlanId: verified.basePlanId,
                expiryTimeMillis: 0,
                isAutoRenewing: false,
                isInGracePeriod: false,
                accountMismatch: true
            });
            return;
        }

        await syncVaultRetention(uid, verified.status, verified.isInGracePeriod, verified.expiryTimeMillis);

        res.status(200).json({
            status: verified.status,
            basePlanId: verified.basePlanId,
            expiryTimeMillis: verified.expiryTimeMillis,
            isAutoRenewing: verified.isAutoRenewing,
            isInGracePeriod: verified.isInGracePeriod,
            accountMismatch: false
        });
    } catch (error) {
        const errorCode = safeErrorCode(error);
        console.error("verifyPlaySubscription failed", { uid, errorCode });
        res.status(502).json({ error: errorCode });
    }
});

/**
 * Pub/Sub listener for Google Play Real-Time Developer Notifications (RTDN).
 * Updates `users/{ownerUid}/subscription/current` whenever Play notifies renewals,
 * cancellations, billing retries/grace periods, revocations, or expirations.
 */
exports.handlePlayRtdn = onMessagePublished(RTDN_TOPIC, async (event) => {
    const rawData = event.data?.message?.data;
    if (!rawData) return;

    let payload;
    try {
        payload = JSON.parse(Buffer.from(rawData, "base64").toString("utf8"));
    } catch (error) {
        console.error("Invalid RTDN payload encoding");
        return;
    }

    const subNotif = payload.subscriptionNotification;
    if (!subNotif || typeof subNotif.purchaseToken !== "string") return;

    const purchaseToken = subNotif.purchaseToken.trim();
    const notificationType = Number(subNotif.notificationType || 0);
    const tokenHash = sha256Hex(purchaseToken);

    try {
        const tokenSnap = await db.collection(SUBSCRIPTION_TOKENS).doc(tokenHash).get();
        if (!tokenSnap.exists || !tokenSnap.get("ownerUid")) {
            console.warn("RTDN received for unbound purchaseToken", { tokenHash, notificationType });
            return;
        }
        const ownerUid = tokenSnap.get("ownerUid");
        const verified = await queryPlaySubscriptionV2(purchaseToken, notificationType);

        await db.collection("users").doc(ownerUid).collection("subscription").doc("current").set({
            status: verified.status,
            basePlanId: verified.basePlanId,
            expiryTimeMillis: verified.expiryTimeMillis,
            isAutoRenewing: verified.isAutoRenewing,
            isInGracePeriod: verified.isInGracePeriod,
            purchaseToken,
            accountMismatch: false,
            playSubscriptionState: verified.playSubscriptionState,
            lastRtdnType: notificationType,
            updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        await db.collection(SUBSCRIPTION_TOKENS).doc(tokenHash).set({
            status: verified.status,
            basePlanId: verified.basePlanId,
            updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        await syncVaultRetention(ownerUid, verified.status, verified.isInGracePeriod, verified.expiryTimeMillis);
    } catch (error) {
        console.error("handlePlayRtdn processing failed", {
            tokenHash,
            notificationType,
            errorCode: safeErrorCode(error)
        });
    }
});

// ---------------------------------------------------------------------------
// Server-Side 6하 원칙 (5W1H) Admin Error Alert Email (Non-Personal SMTP Server)
// ---------------------------------------------------------------------------
const ADMIN_ERROR_EMAILS = [
    "scyoun0101@gmail.com",
    "odrimijin07@gmail.com",
    "sizeryoun@gmail.com"
];

/**
 * Triggered whenever the Android app writes a structured 5W1H error document to
 * `error_reports/{reportId}`. Sends a formatted alert email via server SMTP
 * (configured via Firebase Functions environment/secrets: SMTP_HOST, SMTP_PORT,
 * SMTP_USER, SMTP_PASS, SMTP_FROM — never personal Gmail credentials in source).
 */
exports.sendAdminErrorReportEmail = onDocumentCreated(
    "error_reports/{reportId}",
    async (event) => {
        const snapshot = event.data;
        if (!snapshot) return;

        const data = snapshot.data() || {};
        const reportId = event.params.reportId;
        const smtpHost = process.env.SMTP_HOST || "";
        const smtpPort = Number(process.env.SMTP_PORT || 587);
        const smtpUser = process.env.SMTP_USER || "";
        const smtpPass = process.env.SMTP_PASS || "";
        const smtpFrom = process.env.SMTP_FROM || "IrisFit Alert Server <noreply@irisfit.app>";

        if (!smtpHost || !smtpUser || !smtpPass) {
            console.warn("SMTP server env vars not configured; skipping email delivery", { reportId });
            await snapshot.ref.set({
                emailStatus: "smtp_not_configured",
                processedAt: FieldValue.serverTimestamp()
            }, { merge: true });
            return;
        }

        const who = String(data.who || "알 수 없음");
        const whenKst = String(data.whenKst || data.whenIso || new Date().toISOString());
        const where = String(data.where || "알 수 없음");
        const what = String(data.what || "앱 오류 발생");
        const how = String(data.how || "경로 정보 없음");
        const why = String(data.why || "원인 정보 없음");

        const subject = `[IrisFit 오류 알림] ${what} (${where})`;
        const textBody = [
            "=== IrisFit 앱 오류 리포트 (6하 원칙) ===",
            `리포트 ID: ${reportId}`,
            "",
            `1. 누가 (Who): ${who}`,
            `2. 언제 (When): ${whenKst}`,
            `3. 어디서 (Where): ${where}`,
            `4. 무엇을 (What): ${what}`,
            `5. 어떻게 (How): ${how}`,
            `6. 왜 (Why):\n${why}`,
            "",
            "— IrisFit Server Alert System (자동 발송)"
        ].join("\n");

        const escapeHtml = (s) => s
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/\n/g, "<br/>");

        const htmlBody = `
            <div style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; max-width: 640px; padding: 20px; background: #0B1715; color: #F3FAF7; border-radius: 12px;">
              <h2 style="color: #83ECCB; margin-top: 0;">IrisFit 앱 오류 리포트 (6하 원칙)</h2>
              <p style="color: #9EB3AC; font-size: 12px;">Report ID: ${escapeHtml(reportId)}</p>
              <table style="width: 100%; border-collapse: collapse; font-size: 13px;">
                <tr><td style="padding: 8px; color: #83ECCB; width: 110px; vertical-align: top;"><b>1. 누가 (Who)</b></td><td style="padding: 8px;">${escapeHtml(who)}</td></tr>
                <tr><td style="padding: 8px; color: #83ECCB; vertical-align: top;"><b>2. 언제 (When)</b></td><td style="padding: 8px;">${escapeHtml(whenKst)}</td></tr>
                <tr><td style="padding: 8px; color: #83ECCB; vertical-align: top;"><b>3. 어디서 (Where)</b></td><td style="padding: 8px;">${escapeHtml(where)}</td></tr>
                <tr><td style="padding: 8px; color: #83ECCB; vertical-align: top;"><b>4. 무엇을 (What)</b></td><td style="padding: 8px;">${escapeHtml(what)}</td></tr>
                <tr><td style="padding: 8px; color: #83ECCB; vertical-align: top;"><b>5. 어떻게 (How)</b></td><td style="padding: 8px;">${escapeHtml(how)}</td></tr>
                <tr><td style="padding: 8px; color: #83ECCB; vertical-align: top;"><b>6. 왜 (Why)</b></td><td style="padding: 8px; font-family: monospace; font-size: 12px;">${escapeHtml(why)}</td></tr>
              </table>
              <p style="color: #6B8079; font-size: 11px; margin-top: 18px;">IrisFit Server Alert System (자동 발송 메일)</p>
            </div>
        `;

        try {
            const nodemailer = require("nodemailer");
            const transporter = nodemailer.createTransport({
                host: smtpHost,
                port: smtpPort,
                secure: smtpPort === 465,
                auth: { user: smtpUser, pass: smtpPass }
            });

            await transporter.sendMail({
                from: smtpFrom,
                to: ADMIN_ERROR_EMAILS.join(", "),
                subject,
                text: textBody,
                html: htmlBody
            });

            await snapshot.ref.set({
                emailStatus: "sent",
                recipients: ADMIN_ERROR_EMAILS,
                sentAt: FieldValue.serverTimestamp()
            }, { merge: true });
        } catch (error) {
            console.error("Failed to send admin error report email", {
                reportId,
                errorCode: safeErrorCode(error)
            });
            await snapshot.ref.set({
                emailStatus: "failed",
                errorCode: safeErrorCode(error),
                processedAt: FieldValue.serverTimestamp()
            }, { merge: true });
        }
    }
);
