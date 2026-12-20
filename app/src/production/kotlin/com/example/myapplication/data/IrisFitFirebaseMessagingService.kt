package com.example.myapplication.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class IrisFitFirebaseMessagingService : FirebaseMessagingService() {

    @Suppress("DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i("FCM", "New FCM registration token received: $token")
        FirebaseCheerRepository.saveInstallationId(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val senderHandle = data["senderHandle"].orEmpty()
        val body = message.notification?.body ?: data["message"].orEmpty()
        if (body.isBlank()) return

        val messageId = data["messageId"] ?: data["cheerId"] ?: message.messageId.orEmpty()
        GlobalCheerManager.init(applicationContext)
        GlobalCheerManager.showCheerNotification(
            context = applicationContext,
            senderMaskedId = senderHandle.ifBlank { getString(com.example.myapplication.R.string.app_name) },
            countryFlag = "",
            messageText = body,
            messageId = messageId
        )
    }
}
