package com.example.myapplication.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import java.util.concurrent.TimeUnit

data class RenewalReminderScheduleTarget(
    val daysBeforeExpiry: Int,
    val triggerAtEpochMillis: Long
)

/**
 * Schedules local renewal advance notices at D-30, D-15, D-7, D-6, D-5, D-4, D-3, D-2, D-1
 * before a subscription's authoritative expiryTimeMillis (billing.md §4-3).
 *
 * Automatically cancels all pending reminders whenever auto-renewal is off (CANCELED/EXPIRED/REFUNDED/NONE).
 */
class SubscriptionRenewalReminderScheduler(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun sync(
        expiryTimeMillis: Long,
        isAutoRenewing: Boolean,
        isTrial: Boolean,
        basePlanId: String?,
        nowEpochMillis: Long = System.currentTimeMillis()
    ) {
        alarms?.cancel(alarmIntent())
        if (!isAutoRenewing || expiryTimeMillis <= nowEpochMillis) {
            prefs.edit()
                .putBoolean(KEY_ACTIVE, false)
                .remove(KEY_EXPIRY_MS)
                .remove(KEY_NEXT_DAYS)
                .remove(KEY_NEXT_TRIGGER_MS)
                .apply()
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }

        val lastSentDays = prefs.getInt(KEY_LAST_SENT_DAYS, Int.MAX_VALUE)
        val savedExpiry = prefs.getLong(KEY_EXPIRY_MS, 0L)
        val effectiveLastSent = if (savedExpiry == expiryTimeMillis) lastSentDays else Int.MAX_VALUE

        val nextTarget = computeNextReminderTarget(
            nowEpochMillis = nowEpochMillis,
            expiryTimeMillis = expiryTimeMillis,
            lastSentDaysBefore = effectiveLastSent
        )

        prefs.edit()
            .putBoolean(KEY_ACTIVE, nextTarget != null)
            .putLong(KEY_EXPIRY_MS, expiryTimeMillis)
            .putBoolean(KEY_IS_TRIAL, isTrial)
            .putString(KEY_BASE_PLAN, basePlanId ?: "monthly")
            .putInt(KEY_LAST_SENT_DAYS, effectiveLastSent)
            .apply()

        if (nextTarget == null) {
            prefs.edit().remove(KEY_NEXT_DAYS).remove(KEY_NEXT_TRIGGER_MS).apply()
            return
        }

        scheduleTarget(nextTarget, nowEpochMillis)
    }

    fun restore(nowEpochMillis: Long = System.currentTimeMillis()) {
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        val expiryMs = prefs.getLong(KEY_EXPIRY_MS, 0L)
        if (!active || expiryMs <= nowEpochMillis) return
        sync(
            expiryTimeMillis = expiryMs,
            isAutoRenewing = true,
            isTrial = prefs.getBoolean(KEY_IS_TRIAL, false),
            basePlanId = prefs.getString(KEY_BASE_PLAN, "monthly"),
            nowEpochMillis = nowEpochMillis
        )
    }

    fun cancelAll() {
        alarms?.cancel(alarmIntent())
        prefs.edit().clear().apply()
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun deliver(nowEpochMillis: Long = System.currentTimeMillis()) {
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        val expiryMs = prefs.getLong(KEY_EXPIRY_MS, 0L)
        val scheduledDays = prefs.getInt(KEY_NEXT_DAYS, -1)
        if (!active || expiryMs <= nowEpochMillis || scheduledDays <= 0) {
            cancelAll()
            return
        }

        val isTrial = prefs.getBoolean(KEY_IS_TRIAL, false)
        val basePlan = prefs.getString(KEY_BASE_PLAN, "monthly") ?: "monthly"

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        ) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager != null) {
                ensureChannel(manager)
                val lang = com.example.myapplication.data.LanguageManager.effectiveLanguage(context)
                val tr: (String) -> String = { key ->
                    com.example.myapplication.session.AppLocalization.get(lang, key)
                }

                val title = if (isTrial) {
                    tr("renewal_notif_trial_title_fmt").format(scheduledDays)
                } else {
                    tr("renewal_notif_paid_title_fmt").format(scheduledDays)
                }
                val body = if (isTrial) {
                    tr("renewal_notif_trial_body_fmt").format(scheduledDays)
                } else if (basePlan == "yearly") {
                    tr("renewal_notif_yearly_body_fmt").format(scheduledDays)
                } else {
                    tr("renewal_notif_monthly_body_fmt").format(scheduledDays)
                }

                val openAppIntent = PendingIntent.getActivity(
                    context,
                    41,
                    Intent(context, MainActivity::class.java).putExtra("target_screen", "home"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val manageUri = Uri.Builder()
                    .scheme("https")
                    .authority("play.google.com")
                    .path("store/account/subscriptions")
                    .appendQueryParameter("package", context.packageName)
                    .build()
                val manageSubIntent = PendingIntent.getActivity(
                    context,
                    42,
                    Intent(Intent.ACTION_VIEW, manageUri),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    manager.notify(
                        NOTIFICATION_ID,
                        NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_stat_irisfit)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                            .setContentIntent(openAppIntent)
                            .addAction(0, tr("billing_manage_sub_short"), manageSubIntent)
                            .setAutoCancel(true)
                            .setOnlyAlertOnce(true)
                            .build()
                    )
                } catch (error: SecurityException) {
                    Log.w(TAG, "Notification permission revoked during renewal notice delivery", error)
                }
            }
        }

        // Mark this offset delivered and schedule the next upcoming offset (e.g. D-15 -> D-7 -> ... -> D-1)
        prefs.edit().putInt(KEY_LAST_SENT_DAYS, scheduledDays).apply()
        sync(
            expiryTimeMillis = expiryMs,
            isAutoRenewing = true,
            isTrial = isTrial,
            basePlanId = basePlan,
            nowEpochMillis = nowEpochMillis
        )
    }

    private fun scheduleTarget(target: RenewalReminderScheduleTarget, nowEpochMillis: Long) {
        val delayMs = (target.triggerAtEpochMillis - nowEpochMillis).coerceAtLeast(1_000L)
        val elapsedTrigger = SystemClock.elapsedRealtime() + delayMs
        prefs.edit()
            .putInt(KEY_NEXT_DAYS, target.daysBeforeExpiry)
            .putLong(KEY_NEXT_TRIGGER_MS, target.triggerAtEpochMillis)
            .apply()
        runCatching {
            alarms?.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                elapsedTrigger,
                alarmIntent()
            )
        }.onFailure { error ->
            Log.w(TAG, "Failed to schedule renewal reminder alarm", error)
        }
    }

    private fun ensureChannel(manager: NotificationManager) {
        val lang = com.example.myapplication.data.LanguageManager.effectiveLanguage(context)
        val channelName = com.example.myapplication.session.AppLocalization.get(lang, "renewal_notif_channel_name")
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        40,
        Intent(context, SubscriptionRenewalReminderReceiver::class.java).setAction(ACTION_RENEWAL_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        private const val TAG = "RenewalReminder"
        private const val PREFS_NAME = "subscription_renewal_reminders"
        private const val KEY_ACTIVE = "active"
        private const val KEY_EXPIRY_MS = "expiry_ms"
        private const val KEY_IS_TRIAL = "is_trial"
        private const val KEY_BASE_PLAN = "base_plan"
        private const val KEY_LAST_SENT_DAYS = "last_sent_days"
        private const val KEY_NEXT_DAYS = "next_days"
        private const val KEY_NEXT_TRIGGER_MS = "next_trigger_ms"

        const val CHANNEL_ID = "subscription_renewal_reminders"
        const val ACTION_RENEWAL_REMIND = "com.irisfit.app.SUBSCRIPTION_RENEWAL_REMIND"
        private const val NOTIFICATION_ID = 2020

        /** Exact renewal advance reminder offsets required by billing.md §2-1 & §4-3. */
        val REMINDER_OFFSETS_DAYS: List<Int> = listOf(30, 15, 7, 6, 5, 4, 3, 2, 1)

        /**
         * Pure scheduling helper: picks the next upcoming reminder trigger strictly after nowEpochMillis
         * and strictly smaller than lastSentDaysBefore.
         */
        fun computeNextReminderTarget(
            nowEpochMillis: Long,
            expiryTimeMillis: Long,
            lastSentDaysBefore: Int = Int.MAX_VALUE,
            offsetsDays: List<Int> = REMINDER_OFFSETS_DAYS
        ): RenewalReminderScheduleTarget? {
            if (expiryTimeMillis <= nowEpochMillis) return null
            return offsetsDays
                .sortedDescending()
                .filter { it < lastSentDaysBefore }
                .mapNotNull { days ->
                    val triggerAt = expiryTimeMillis - TimeUnit.DAYS.toMillis(days.toLong())
                    if (triggerAt > nowEpochMillis) {
                        RenewalReminderScheduleTarget(daysBeforeExpiry = days, triggerAtEpochMillis = triggerAt)
                    } else {
                        null
                    }
                }
                .minByOrNull { it.triggerAtEpochMillis }
        }

        fun cancel(context: Context) {
            runCatching { SubscriptionRenewalReminderScheduler(context).cancelAll() }
        }
    }
}

class SubscriptionRenewalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduler = SubscriptionRenewalReminderScheduler(context)
        when (intent.action) {
            SubscriptionRenewalReminderScheduler.ACTION_RENEWAL_REMIND -> scheduler.deliver()
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> scheduler.restore()
        }
    }
}
