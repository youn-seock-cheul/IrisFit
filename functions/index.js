const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

/**
 * Firestore cheer_messages/{messageId} 문서 생성 시 자동 발동되는 Cloud Function
 * 수신자의 고유 핸들(닉네임#태그) 및 닉네임을 기준으로 users 컬렉션에서 FCM 토큰 조회 후 푸시 전송
 */
exports.sendCheerPushNotification = onDocumentCreated("cheer_messages/{messageId}", async (event) => {
    const snapshot = event.data;
    if (!snapshot) {
        console.log("No data associated with event.");
        return;
    }

    const data = snapshot.data();
    const recipientRaw = (data.recipientId || "").trim().toLowerCase().replace(/^#/, "");
    const baseName = recipientRaw.split("#")[0].split("@")[0];
    const senderId = data.senderId || "눈송이 친구";
    const message = data.message || "따뜻한 눈송이가 도착했어요! ❄️";

    if (!recipientRaw && !baseName) {
        console.log("recipientId is missing in document.");
        return;
    }

    const db = getFirestore();
    let fcmToken = null;

    // 1. 고유 핸들 문서 직접 조회 (예: users/제다이#9395)
    let userDoc = await db.collection("users").doc(recipientRaw).get();
    if (userDoc.exists) {
        fcmToken = userDoc.data().fcmToken;
    }

    // 2. 닉네임 문서 직접 조회 (예: users/제다이)
    if (!fcmToken && baseName) {
        userDoc = await db.collection("users").doc(baseName).get();
        if (userDoc.exists) {
            fcmToken = userDoc.data().fcmToken;
        }
    }

    // 3. handle 필드 쿼리 조회
    if (!fcmToken) {
        const querySnapshot = await db.collection("users")
            .where("handle", "==", recipientRaw)
            .limit(1)
            .get();

        if (!querySnapshot.empty) {
            fcmToken = querySnapshot.docs[0].data().fcmToken;
        }
    }

    // 4. baseName 필드 쿼리 조회
    if (!fcmToken && baseName) {
        const querySnapshot = await db.collection("users")
            .where("baseName", "==", baseName)
            .limit(1)
            .get();

        if (!querySnapshot.empty) {
            fcmToken = querySnapshot.docs[0].data().fcmToken;
        }
    }

    if (!fcmToken) {
        console.log(`No FCM token found for recipient: ${recipientRaw} / ${baseName}`);
        return;
    }

    const payload = {
        token: fcmToken,
        notification: {
            title: "누군가 당신에게 따뜻한 눈송이를 보냈어요! ❄️",
            body: `${senderId}: ${message}`
        },
        data: {
            target_screen: "cheer",
            senderId: senderId,
            message: message
        },
        android: {
            priority: "high",
            notification: {
                channelId: "irisfit_cheer_channel",
                priority: "high",
                defaultSound: true,
                defaultVibrateTimings: true
            }
        }
    };

    try {
        const response = await getMessaging().send(payload);
        console.log(`Successfully sent FCM push to ${recipientRaw} (${fcmToken}):`, response);
    } catch (error) {
        console.error(`Error sending FCM push to ${recipientRaw}:`, error);
    }
});
