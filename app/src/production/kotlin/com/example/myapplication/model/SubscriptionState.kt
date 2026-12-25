package com.example.myapplication.model

/**
 * Authoritative 7-state subscription model backed by Google Play Billing & RTDN / subscriptionsv2.get
 * (billing.md §4-2).
 */
enum class SubscriptionStatus {
    NONE,
    TRIAL,
    ACTIVE,
    CANCELED,
    BILLING_RETRY,
    EXPIRED,
    REFUNDED
}

enum class PlanType {
    FREE,
    FREE_TRIAL,
    FAMILY_HOST,
    FAMILY_MEMBER,
    EXPIRED
}

data class SubscriptionState(
    val planType: PlanType = PlanType.FREE,
    val status: SubscriptionStatus = defaultStatusFor(planType),
    val activeBasePlanId: String? = null,
    val activePurchaseToken: String? = null,
    val isAutoRenewing: Boolean = false,
    val installTimestamp: Long = System.currentTimeMillis(),
    val trialDaysRemaining: Int = 0,
    val hostEmail: String? = null,
    val memberEmails: List<String> = emptyList(),
    val inviteCode: String? = null,
    val expiresAtTimestamp: Long = 0L,
    val isInGracePeriod: Boolean = false,
    val isOfflineLocked: Boolean = false,
    val hasAccountMismatch: Boolean = false
) {
    /**
     * Full-access entitlement check (billing.md §2-3 & §4-2):
     * - Free/paid feature boundaries are abolished; valid subscription unlocks 100% of IrisFit features.
     * - TRIAL, ACTIVE, CANCELED (until expiryTimeMillis), and BILLING_RETRY (in grace period) grant access.
     * - NONE, EXPIRED, REFUNDED, offline-locked, or account-mismatch states route to the Paywall gate.
     */
    val isUnlocked: Boolean
        get() {
            if (isOfflineLocked || hasAccountMismatch) return false
            val now = System.currentTimeMillis()
            return when (status) {
                SubscriptionStatus.TRIAL ->
                    (expiresAtTimestamp > now) || (expiresAtTimestamp == 0L && trialDaysRemaining > 0)
                SubscriptionStatus.ACTIVE ->
                    expiresAtTimestamp == 0L || expiresAtTimestamp > now
                SubscriptionStatus.CANCELED ->
                    (expiresAtTimestamp > now) || (expiresAtTimestamp == 0L && trialDaysRemaining > 0)
                SubscriptionStatus.BILLING_RETRY ->
                    isInGracePeriod
                SubscriptionStatus.NONE,
                SubscriptionStatus.EXPIRED,
                SubscriptionStatus.REFUNDED -> false
            }
        }

    val isPaidOrTrialMember: Boolean
        get() = status == SubscriptionStatus.TRIAL ||
            status == SubscriptionStatus.ACTIVE ||
            (status == SubscriptionStatus.CANCELED && isUnlocked) ||
            (status == SubscriptionStatus.BILLING_RETRY && isInGracePeriod)

    val canUpgradeMonthlyToYearly: Boolean
        get() = isUnlocked &&
            activeBasePlanId != "yearly" &&
            !activePurchaseToken.isNullOrBlank()

    /**
     * Formats the exact start ~ end date range (`yyyy.MM.dd ~ yyyy.MM.dd`) for the active period.
     */
    fun formattedPeriodRange(): String? {
        if (expiresAtTimestamp <= 0L) return null
        val days = when {
            status == SubscriptionStatus.TRIAL -> 60L
            activeBasePlanId == "yearly" -> 365L
            else -> 30L
        }
        val startMs = (expiresAtTimestamp - java.util.concurrent.TimeUnit.DAYS.toMillis(days))
            .coerceAtLeast(installTimestamp.takeIf { it > 0L && it < expiresAtTimestamp } ?: 0L)
        val fmt = java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.getDefault())
        return "${fmt.format(java.util.Date(startMs))} ~ ${fmt.format(java.util.Date(expiresAtTimestamp))}"
    }

    companion object {
        fun defaultStatusFor(planType: PlanType): SubscriptionStatus = when (planType) {
            PlanType.FREE_TRIAL -> SubscriptionStatus.TRIAL
            PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> SubscriptionStatus.ACTIVE
            PlanType.EXPIRED -> SubscriptionStatus.EXPIRED
            PlanType.FREE -> SubscriptionStatus.NONE
        }
    }
}
