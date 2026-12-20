package com.example.myapplication.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.service.IrisBuddyOverlayService

class IrisOutingRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = PreferencesManager(context)
            if (prefs.isLumiOutingEnabled && IrisBuddyOverlayService.canDrawOverlays(context)) {
                runCatching {
                    IrisBuddyOverlayService.start(context)
                }
            }
        }
    }
}
