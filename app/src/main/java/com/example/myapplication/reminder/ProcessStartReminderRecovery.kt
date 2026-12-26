package com.example.myapplication.reminder

import android.content.Context

/** Re-registers active care & break reminders cleanly on process start without resetting remaining time. */
object ProcessStartReminderRecovery {
    private var restoredThisProcess = false

    fun observe(context: Context) {
        if (restoredThisProcess) return
        restoredThisProcess = true
        val appContext = context.applicationContext
        runCatching { CareReminderScheduler(appContext).restore() }
        runCatching { SubscriptionRenewalReminderScheduler(appContext).restore() }
        val breakScheduler = BreakReminderScheduler(appContext)
        try {
            breakScheduler.restorePendingReminder()
        } catch (_: RuntimeException) {
            breakScheduler.cancel()
        }
    }
}
