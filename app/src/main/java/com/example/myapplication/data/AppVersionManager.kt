package com.example.myapplication.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.example.myapplication.session.AppLocalization

object AppVersionManager {
    fun getCurrentVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
            ?: AppLocalization.get(LanguageManager.effectiveLanguage(context), "version_unknown")

    /** The store determines availability; no invented remote version or APK sideloading. */
    fun openStoreListing(context: Context) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW,
                    "https://play.google.com/store/apps/details?id=${context.packageName}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
                val msg = AppLocalization.get(LanguageManager.effectiveLanguage(context), "err_cannot_open_store")
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
