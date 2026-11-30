package com.example.myapplication.service

import android.util.Log
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "Refreshed FCM token: $token")
        syncFcmTokenToFirestore(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d("FCM", "From: ${remoteMessage.from}")

        val body = remoteMessage.notification?.body ?: remoteMessage.data["message"] ?: "따뜻한 응원이 도착했습니다!"
        val sender = remoteMessage.data["senderId"] ?: "눈송이 친구"

        GlobalCheerManager.showCheerNotification(
            context = applicationContext,
            senderMaskedId = sender,
            countryFlag = "❄️",
            messageText = body
        )
    }

    private fun syncFcmTokenToFirestore(token: String) {
        val prefs = PreferencesManager(applicationContext)
        val nickname = prefs.userNickname.ifBlank { "눈동자" }
        val tagCode = prefs.userTagCode.ifBlank { "4821" }
        val fullHandle = "$nickname#$tagCode".trim().lowercase().removePrefix("#")
        val baseName = nickname.trim().lowercase().removePrefix("#").split("#")[0]

        val userData = mapOf(
            "handle" to fullHandle,
            "nickname" to nickname,
            "baseName" to baseName,
            "tagCode" to tagCode,
            "fcmToken" to token,
            "updatedAt" to System.currentTimeMillis()
        )

        try {
            val db = FirebaseFirestore.getInstance()
            // 1. 고유 핸들 문서 저장 (예: users/제다이#9395) - 동명이인 충돌 방지
            db.collection("users").document(fullHandle).set(userData)
            // 2. 닉네임 문서 백업 저장 (예: users/제다이) - 닉네임만 검색 시 Fallback
            db.collection("users").document(baseName).set(userData)
        } catch (e: Exception) {
            Log.e("FCM", "Failed to sync token to Firestore", e)
        }
    }
}
