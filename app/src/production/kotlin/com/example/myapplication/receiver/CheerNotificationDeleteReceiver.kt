package com.example.myapplication.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.myapplication.data.FirebaseCheerRepository

/**
 * BroadcastReceiver triggered when a user swipes away or clears a cheer notification
 * from the Android status bar (`setDeleteIntent`).
 * Immediately deletes the associated `cheer_messages` document from Firestore DB
 * so no orphaned or lingering messages remain in Firestore.
 */
class CheerNotificationDeleteReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val messageId = intent.getStringExtra("message_id")
        if (!messageId.isNullOrBlank()) {
            Log.i(TAG, "Notification swiped/cleared by user, deleting cheer message: $messageId")
            FirebaseCheerRepository.deleteCheerMessage(context, messageId)
        }
    }

    companion object {
        private const val TAG = "CheerDeleteReceiver"
    }
}
