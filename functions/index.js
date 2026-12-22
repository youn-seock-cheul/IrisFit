const { createHash } = require("node:crypto");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { FieldValue, Timestamp, getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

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
