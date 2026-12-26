package com.example.myapplication

import com.example.myapplication.billing.BillingManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.reminder.SubscriptionRenewalReminderScheduler
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class EntitlementManagerTest {

    @Test
    fun noneState_isLocked_onFreshInstallWithoutPlayTrial() {
        val state = SubscriptionState(
            planType = PlanType.FREE,
            status = SubscriptionStatus.NONE,
            trialDaysRemaining = 0
        )
        assertFalse(state.isUnlocked)
        assertFalse(state.isPaidOrTrialMember)
    }

    @Test
    fun trialState_60Days_isUnlocked_andEligibleForDeferredAnnualUpgrade() {
        val futureExpiry = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(60)
        val state = SubscriptionState(
            planType = PlanType.FREE_TRIAL,
            status = SubscriptionStatus.TRIAL,
            activeBasePlanId = BillingManager.BASE_PLAN_MONTHLY,
            activePurchaseToken = "token_trial_123",
            isAutoRenewing = true,
            trialDaysRemaining = 60,
            expiresAtTimestamp = futureExpiry
        )
        assertTrue(state.isUnlocked)
        assertTrue(state.isPaidOrTrialMember)
        assertTrue(state.canUpgradeMonthlyToYearly)
    }

    @Test
    fun activeMonthlyAndYearly_areUnlocked_andOnlyMonthlyCanUpgradeToYearly() {
        val futureExpiry = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)
        val monthly = SubscriptionState(
            planType = PlanType.FAMILY_HOST,
            status = SubscriptionStatus.ACTIVE,
            activeBasePlanId = BillingManager.BASE_PLAN_MONTHLY,
            activePurchaseToken = "token_monthly_1",
            isAutoRenewing = true,
            expiresAtTimestamp = futureExpiry
        )
        val yearly = monthly.copy(activeBasePlanId = BillingManager.BASE_PLAN_YEARLY)

        assertTrue(monthly.isUnlocked)
        assertTrue(monthly.canUpgradeMonthlyToYearly)
        assertTrue(yearly.isUnlocked)
        assertFalse(yearly.canUpgradeMonthlyToYearly)
    }

    @Test
    fun canceledState_remainsUnlockedUntilExpiry_andLocksAfterExpiry() {
        val now = System.currentTimeMillis()
        val stillValid = SubscriptionState(
            status = SubscriptionStatus.CANCELED,
            isAutoRenewing = false,
            expiresAtTimestamp = now + TimeUnit.DAYS.toMillis(5)
        )
        val elapsed = SubscriptionState(
            status = SubscriptionStatus.CANCELED,
            isAutoRenewing = false,
            expiresAtTimestamp = now - TimeUnit.MINUTES.toMillis(5)
        )
        assertTrue(stillValid.isUnlocked)
        assertFalse(elapsed.isUnlocked)
    }

    @Test
    fun billingRetry_unlocksOnlyDuringGracePeriod() {
        val inGrace = SubscriptionState(
            status = SubscriptionStatus.BILLING_RETRY,
            isInGracePeriod = true
        )
        val onHold = SubscriptionState(
            status = SubscriptionStatus.BILLING_RETRY,
            isInGracePeriod = false
        )
        assertTrue(inGrace.isUnlocked)
        assertFalse(onHold.isUnlocked)
    }

    @Test
    fun expiredRefundedAndAccountMismatch_areLocked() {
        val futureExpiry = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)
        val expired = SubscriptionState(status = SubscriptionStatus.EXPIRED)
        val refunded = SubscriptionState(status = SubscriptionStatus.REFUNDED)
        val mismatched = SubscriptionState(
            status = SubscriptionStatus.ACTIVE,
            expiresAtTimestamp = futureExpiry,
            hasAccountMismatch = true
        )
        assertFalse(expired.isUnlocked)
        assertFalse(refunded.isUnlocked)
        assertFalse(mismatched.isUnlocked)
    }

    @Test
    fun renewalReminderOffsets_scheduleExactNineDaysSequence() {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val expiry = 100L * dayMs
        val now = 40L * dayMs // 60 days before expiry

        assertEquals(listOf(30, 15, 7, 6, 5, 4, 3, 2, 1), SubscriptionRenewalReminderScheduler.REMINDER_OFFSETS_DAYS)

        // Walk the full chain from D-30 down to D-1
        val expected = listOf(30, 15, 7, 6, 5, 4, 3, 2, 1)
        var lastSent = Int.MAX_VALUE
        var cursorNow = now
        val observed = mutableListOf<Int>()
        while (true) {
            val target = SubscriptionRenewalReminderScheduler.computeNextReminderTarget(
                nowEpochMillis = cursorNow,
                expiryTimeMillis = expiry,
                lastSentDaysBefore = lastSent
            ) ?: break
            observed += target.daysBeforeExpiry
            lastSent = target.daysBeforeExpiry
            cursorNow = target.triggerAtEpochMillis + 1_000L
        }
        assertEquals(expected, observed)

        // Expired timestamp schedules nothing
        assertNull(
            SubscriptionRenewalReminderScheduler.computeNextReminderTarget(
                nowEpochMillis = expiry + 1_000L,
                expiryTimeMillis = expiry
            )
        )
    }

    @Test
    fun billingManager_parsesIso60DayTrialPeriodsAccurately() {
        assertEquals(60, BillingManager.parseIsoPeriodToDays("P60D"))
        assertEquals(60, BillingManager.parseIsoPeriodToDays("P2M"))
        assertEquals(14, BillingManager.parseIsoPeriodToDays("P2W"))
        assertEquals(365, BillingManager.parseIsoPeriodToDays("P1Y"))
        assertNull(BillingManager.parseIsoPeriodToDays("INVALID"))
    }

    @Test
    fun entitlementManager_whitelistsExactThreeAdminEmailsCaseInsensitively() {
        assertTrue(com.example.myapplication.billing.EntitlementManager.isAdminEmail("scyoun0101@gmail.com"))
        assertTrue(com.example.myapplication.billing.EntitlementManager.isAdminEmail("  ODRIMIJIN07@GMAIL.COM "))
        assertTrue(com.example.myapplication.billing.EntitlementManager.isAdminEmail("sizeryoun@gmail.com"))
        assertFalse(com.example.myapplication.billing.EntitlementManager.isAdminEmail("garam.youn1@gmail.com"))
        assertFalse(com.example.myapplication.billing.EntitlementManager.isAdminEmail("other@gmail.com"))
        assertFalse(com.example.myapplication.billing.EntitlementManager.isAdminEmail(null))
    }
}
