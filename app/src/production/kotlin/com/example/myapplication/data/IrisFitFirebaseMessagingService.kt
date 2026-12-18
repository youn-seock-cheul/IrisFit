package com.example.myapplication.data

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class IrisFitFirebaseMessagingService : FirebaseMessagingService() {
    override fun onRegistered(installationId: String) {
        FirebaseCheerRepository.saveInstallationId(applicationContext, installationId)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val senderHandle = data["senderHandle"].orEmpty()
        val body = message.notification?.body ?: data["message"].orEmpty()
        if (body.isBlank()) return

        GlobalCheerManager.init(applicationContext)
        GlobalCheerManager.showCheerNotification(
            context = applicationContext,
            senderMaskedId = senderHandle.ifBlank { getString(com.example.myapplication.R.string.app_name) },
            countryFlag = "",
            messageText = body
        )
    }
}
