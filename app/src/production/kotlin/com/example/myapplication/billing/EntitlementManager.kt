package com.example.myapplication.billing

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.BuildConfig
import com.example.myapplication.model.PlanType
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.reminder.SubscriptionRenewalReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

/**
 * Authoritative local cache & reactive state holder for IrisFit's full-access subscription model
 * (billing.md §2 & §4):
 * - No local free-trial bypass: fresh installs start in SubscriptionStatus.NONE until Google Play
 *   confirms a 60-day Free Trial Offer or paid Monthly/Annual subscription.
 * - Free/paid feature boundaries are abolished: valid subscription unlocks 100% of app features.
 * - Transient network errors never strip a cached valid entitlement before expiryTimeMillis.
 * - Automatically syncs or cancels D-30..D-1 renewal advance reminders on every state update.
 */
class EntitlementManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _subscriptionState = MutableStateFlow(computeInitialState())
    val subscriptionState: StateFlow<SubscriptionState> = _subscriptionState.asStateFlow()

    private val _billingSyncSettled = MutableStateFlow(false)
    val billingSyncSettled: StateFlow<Boolean> = _billingSyncSettled.asStateFlow()

    init {
        refreshState()
    }

    private fun getInstallTimestamp(): Long {
        val savedTime = prefs.getLong(KEY_FIRST_INSTALL_TIME, 0L)
        if (savedTime > 0L) return savedTime

        val installTime = try {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
        prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, installTime).apply()
        return installTime
    }

    private fun computeInitialState(): SubscriptionState {
        val now = System.currentTimeMillis()
        val installTime = getInstallTimestamp()

        val rawStatusName = prefs.getString(KEY_SUB_STATUS, null)
        var status = rawStatusName?.let {
            runCatching { SubscriptionStatus.valueOf(it) }.getOrNull()
        } ?: inferLegacyStatus()

        val basePlanId = prefs.getString(KEY_BASE_PLAN_ID, null)
        val purchaseToken = prefs.getString(KEY_PURCHASE_TOKEN, null)
        val isAutoRenewing = prefs.getBoolean(KEY_IS_AUTO_RENEWING, false)
        val isInGrace = prefs.getBoolean(KEY_IS_GRACE_PERIOD, false)
        val isOfflineLocked = prefs.getBoolean(KEY_IS_OFFLINE_LOCKED, false)
        val hasAccountMismatch = prefs.getBoolean(KEY_ACCOUNT_MISMATCH, false)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT_TIMESTAMP, 0L)

        // Transition elapsed TRIAL/CANCELED/ACTIVE locally once authoritative expiryTimeMillis passes
        if (expiresAt > 0L && now >= expiresAt &&
            (status == SubscriptionStatus.TRIAL || status == SubscriptionStatus.CANCELED || status == SubscriptionStatus.ACTIVE)
        ) {
            status = SubscriptionStatus.EXPIRED
        }

        val daysRemaining = if (expiresAt > now) {
            ceil((expiresAt - now).toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()).toInt().coerceAtLeast(1)
        } else {
            prefs.getInt(KEY_DEBUG_TRIAL_DAYS, 0).takeIf { BuildConfig.DEBUG && status == SubscriptionStatus.TRIAL } ?: 0
        }

        val planType = when (status) {
            SubscriptionStatus.TRIAL -> PlanType.FREE_TRIAL
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.CANCELED,
            SubscriptionStatus.BILLING_RETRY -> PlanType.FAMILY_HOST
            SubscriptionStatus.EXPIRED,
            SubscriptionStatus.REFUNDED -> PlanType.EXPIRED
            SubscriptionStatus.NONE -> PlanType.FREE
        }

        return SubscriptionState(
            planType = planType,
            status = status,
            activeBasePlanId = basePlanId,
            activePurchaseToken = purchaseToken,
            isAutoRenewing = isAutoRenewing,
            installTimestamp = installTime,
            trialDaysRemaining = daysRemaining,
            hostEmail = prefs.getString(KEY_HOST_EMAIL, null),
            memberEmails = emptyList(),
            inviteCode = prefs.getString(KEY_INVITE_CODE, null),
            expiresAtTimestamp = expiresAt,
            isInGracePeriod = isInGrace,
            isOfflineLocked = isOfflineLocked,
            hasAccountMismatch = hasAccountMismatch
        )
    }

    private fun inferLegacyStatus(): SubscriptionStatus {
        val isHost = prefs.getBoolean(KEY_IS_HOST, false)
        val isRevoked = prefs.getBoolean(KEY_IS_REVOKED, false)
        return when {
            isRevoked -> SubscriptionStatus.EXPIRED
            isHost -> SubscriptionStatus.ACTIVE
            else -> SubscriptionStatus.NONE
        }
    }

    fun checkOfflineAndExpirationStatus() {
        val now = System.currentTimeMillis()
        val current = computeInitialState()
        if (current.isUnlocked) {
            if (prefs.getBoolean(KEY_IS_OFFLINE_LOCKED, false)) {
                prefs.edit().putBoolean(KEY_IS_OFFLINE_LOCKED, false).apply()
            }
            prefs.edit().putLong(KEY_LAST_KNOWN_SERVER_TIME, now).apply()
            refreshState()
            return
        }
        prefs.edit().putLong(KEY_LAST_KNOWN_SERVER_TIME, now).apply()
        refreshState()
    }

    fun refreshState() {
        val next = computeInitialState()
        _subscriptionState.value = next
        syncRenewalReminders(next)
    }

    private fun syncRenewalReminders(state: SubscriptionState) {
        val shouldSchedule = state.isAutoRenewing &&
            (state.status == SubscriptionStatus.TRIAL || state.status == SubscriptionStatus.ACTIVE) &&
            state.expiresAtTimestamp > System.currentTimeMillis() &&
            !state.hasAccountMismatch
        runCatching {
            SubscriptionRenewalReminderScheduler(context).sync(
                expiryTimeMillis = state.expiresAtTimestamp,
                isAutoRenewing = shouldSchedule,
                isTrial = state.status == SubscriptionStatus.TRIAL,
                basePlanId = state.activeBasePlanId
            )
        }
    }

    /**
     * Immediate client-side update from Google Play Billing queryPurchasesAsync / purchase completion.
     * Preserves authoritative server fields (expiryTimeMillis, exact TRIAL vs ACTIVE) when present,
     * and never strips a valid cached entitlement on transient network errors.
     */
    fun updateFromPlayBillingPurchase(
        hasActivePurchase: Boolean,
        isAutoRenewing: Boolean = false,
        purchaseToken: String? = null,
        basePlanId: String? = null,
        isTrialOfferHint: Boolean = false,
        isTransientError: Boolean = false
    ) {
        val debugOverride = BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_ADMIN_OVERRIDE, false)
        if (debugOverride || isRegisteredFreeTrialActive()) {
            _billingSyncSettled.value = true
            refreshState()
            return
        }

        if (isTransientError) {
            // billing.md §5: never alter entitlement solely due to transient network error
            _billingSyncSettled.value = true
            refreshState()
            return
        }

        val now = System.currentTimeMillis()
        val prevStatus = prefs.getString(KEY_SUB_STATUS, null)?.let {
            runCatching { SubscriptionStatus.valueOf(it) }.getOrNull()
        } ?: SubscriptionStatus.NONE
        val prevExpiry = prefs.getLong(KEY_EXPIRES_AT_TIMESTAMP, 0L)

        if (hasActivePurchase) {
            val resolvedStatus = when {
                !isAutoRenewing -> SubscriptionStatus.CANCELED
                prevStatus == SubscriptionStatus.TRIAL && prevExpiry > now -> SubscriptionStatus.TRIAL
                isTrialOfferHint -> SubscriptionStatus.TRIAL
                else -> SubscriptionStatus.ACTIVE
            }
            val fallbackExpiry = if (prevExpiry > now) {
                prevExpiry
            } else if (resolvedStatus == SubscriptionStatus.TRIAL) {
                now + TimeUnit.DAYS.toMillis(TRIAL_DURATION_DAYS.toLong())
            } else {
                0L
            }
            prefs.edit().apply {
                putString(KEY_SUB_STATUS, resolvedStatus.name)
                putBoolean(KEY_IS_HOST, true)
                putBoolean(KEY_IS_REVOKED, false)
                putBoolean(KEY_IS_OFFLINE_LOCKED, false)
                putBoolean(KEY_IS_AUTO_RENEWING, isAutoRenewing)
                putBoolean(KEY_IS_GRACE_PERIOD, false)
                if (!purchaseToken.isNullOrBlank()) putString(KEY_PURCHASE_TOKEN, purchaseToken)
                if (!basePlanId.isNullOrBlank()) putString(KEY_BASE_PLAN_ID, basePlanId)
                if (fallbackExpiry > 0L) putLong(KEY_EXPIRES_AT_TIMESTAMP, fallbackExpiry)
                putLong(KEY_LAST_ONLINE_TIME, now)
            }.apply()
        } else {
            val nextStatus = when (prevStatus) {
                SubscriptionStatus.TRIAL,
                SubscriptionStatus.ACTIVE,
                SubscriptionStatus.CANCELED,
                SubscriptionStatus.BILLING_RETRY,
                SubscriptionStatus.EXPIRED -> SubscriptionStatus.EXPIRED
                SubscriptionStatus.REFUNDED -> SubscriptionStatus.REFUNDED
                SubscriptionStatus.NONE -> SubscriptionStatus.NONE
            }
            prefs.edit().apply {
                putString(KEY_SUB_STATUS, nextStatus.name)
                putBoolean(KEY_IS_HOST, false)
                putBoolean(KEY_IS_AUTO_RENEWING, false)
                putBoolean(KEY_IS_GRACE_PERIOD, false)
                putBoolean(KEY_ACCOUNT_MISMATCH, false)
                remove(KEY_PURCHASE_TOKEN)
                putLong(KEY_LAST_ONLINE_TIME, now)
            }.apply()
        }

        _billingSyncSettled.value = true
        refreshState()
    }

    /** Legacy convenience wrapper kept for binary/test compatibility. */
    fun updatePlayBillingStatus(hasActivePlaySubscription: Boolean) {
        updateFromPlayBillingPurchase(
            hasActivePurchase = hasActivePlaySubscription,
            isAutoRenewing = hasActivePlaySubscription
        )
    }

    /**
     * Authoritative subscription update from Cloud Function (`verifyPlaySubscription` / RTDN Firestore doc).
     */
    fun syncFromServerSubscription(
        status: SubscriptionStatus,
        basePlanId: String?,
        expiryTimeMillis: Long,
        isAutoRenewing: Boolean,
        isInGracePeriod: Boolean,
        purchaseToken: String?,
        hasAccountMismatch: Boolean
    ) {
        val debugOverride = BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_ADMIN_OVERRIDE, false)
        if (debugOverride || isRegisteredFreeTrialActive()) return

        val now = System.currentTimeMillis()
        prefs.edit().apply {
            putString(KEY_SUB_STATUS, status.name)
            putBoolean(
                KEY_IS_HOST,
                status == SubscriptionStatus.TRIAL ||
                    status == SubscriptionStatus.ACTIVE ||
                    status == SubscriptionStatus.CANCELED ||
                    (status == SubscriptionStatus.BILLING_RETRY && isInGracePeriod)
            )
            putBoolean(KEY_IS_REVOKED, status == SubscriptionStatus.REFUNDED)
            putBoolean(KEY_IS_AUTO_RENEWING, isAutoRenewing)
            putBoolean(KEY_IS_GRACE_PERIOD, isInGracePeriod)
            putBoolean(KEY_IS_OFFLINE_LOCKED, false)
            putBoolean(KEY_ACCOUNT_MISMATCH, hasAccountMismatch)
            if (!basePlanId.isNullOrBlank()) putString(KEY_BASE_PLAN_ID, basePlanId)
            if (!purchaseToken.isNullOrBlank()) putString(KEY_PURCHASE_TOKEN, purchaseToken)
            if (expiryTimeMillis > 0L) putLong(KEY_EXPIRES_AT_TIMESTAMP, expiryTimeMillis)
            putLong(KEY_LAST_ONLINE_TIME, now)
            putLong(KEY_LAST_KNOWN_SERVER_TIME, now)
        }.apply()

        _billingSyncSettled.value = true
        refreshState()
    }

    /**
     * Applies a remote VIP / CS compensation Pro pass granted from `/admin` Control Tower.
     * Never overrides an active Play subscription that already expires later.
     */
    fun syncRemoteCompPass(active: Boolean, expiresAtMillis: Long) {
        if (!active) return
        val now = System.currentTimeMillis()
        if (expiresAtMillis <= now) return
        val currentExpiry = prefs.getLong(KEY_EXPIRES_AT_TIMESTAMP, 0L)
        val currentStatus = prefs.getString(KEY_SUB_STATUS, null)?.let {
            runCatching { SubscriptionStatus.valueOf(it) }.getOrNull()
        } ?: SubscriptionStatus.NONE
        if (currentStatus == SubscriptionStatus.ACTIVE && currentExpiry >= expiresAtMillis) {
            return
        }
        prefs.edit()
            .putString(KEY_SUB_STATUS, SubscriptionStatus.ACTIVE.name)
            .putString(KEY_BASE_PLAN_ID, "vip_comp")
            .putBoolean(KEY_IS_HOST, true)
            .putBoolean(KEY_IS_REVOKED, false)
            .putBoolean(KEY_IS_OFFLINE_LOCKED, false)
            .putBoolean(KEY_IS_AUTO_RENEWING, false)
            .putBoolean(KEY_IS_GRACE_PERIOD, false)
            .putBoolean(KEY_ACCOUNT_MISMATCH, false)
            .putLong(KEY_EXPIRES_AT_TIMESTAMP, expiresAtMillis)
            .putLong(KEY_LAST_ONLINE_TIME, now)
            .apply()
        refreshState()
    }

    fun setDebugAdminOverride(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putBoolean(KEY_DEBUG_ADMIN_OVERRIDE, enabled).apply()
    }

    fun setDebugSubscriptionStatus(
        status: SubscriptionStatus,
        basePlanId: String = "monthly",
        daysRemaining: Int = TRIAL_DURATION_DAYS,
        isAutoRenewing: Boolean = (status == SubscriptionStatus.TRIAL || status == SubscriptionStatus.ACTIVE),
        hasAccountMismatch: Boolean = false
    ) {
        if (!BuildConfig.DEBUG) return
        val clampedDays = daysRemaining.coerceIn(0, 365)
        val expiryMs = if (clampedDays > 0 && status != SubscriptionStatus.NONE && status != SubscriptionStatus.EXPIRED && status != SubscriptionStatus.REFUNDED) {
            System.currentTimeMillis() + TimeUnit.DAYS.toMillis(clampedDays.toLong())
        } else {
            0L
        }
        prefs.edit()
            .putBoolean(KEY_DEBUG_ADMIN_OVERRIDE, true)
            .putBoolean(KEY_FREE_TRIAL_REGISTERED, status == SubscriptionStatus.TRIAL)
            .putBoolean(KEY_FREE_TRIAL_USED, status == SubscriptionStatus.EXPIRED || status == SubscriptionStatus.REFUNDED)
            .putString(KEY_SUB_STATUS, status.name)
            .putString(KEY_BASE_PLAN_ID, basePlanId)
            .putString(KEY_PURCHASE_TOKEN, if (status == SubscriptionStatus.NONE || status == SubscriptionStatus.EXPIRED || status == SubscriptionStatus.REFUNDED) null else "debug_token_mock")
            .putBoolean(KEY_IS_AUTO_RENEWING, isAutoRenewing)
            .putBoolean(KEY_IS_GRACE_PERIOD, status == SubscriptionStatus.BILLING_RETRY)
            .putBoolean(KEY_IS_HOST, status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.TRIAL || status == SubscriptionStatus.CANCELED)
            .putBoolean(KEY_IS_REVOKED, status == SubscriptionStatus.REFUNDED)
            .putBoolean(KEY_IS_OFFLINE_LOCKED, false)
            .putBoolean(KEY_ACCOUNT_MISMATCH, hasAccountMismatch)
            .putInt(KEY_DEBUG_TRIAL_DAYS, clampedDays)
            .putLong(KEY_EXPIRES_AT_TIMESTAMP, expiryMs)
            .apply()
        refreshState()
    }

    fun setDebugTrialDaysRemaining(daysRemaining: Int) {
        if (!BuildConfig.DEBUG) return
        val clamped = daysRemaining.coerceIn(0, TRIAL_DURATION_DAYS)
        if (clamped == 0) {
            setDebugSubscriptionStatus(SubscriptionStatus.EXPIRED, daysRemaining = 0, isAutoRenewing = false)
        } else {
            setDebugSubscriptionStatus(SubscriptionStatus.TRIAL, basePlanId = "monthly", daysRemaining = clamped, isAutoRenewing = true)
        }
    }

    fun setDebugMemberCount(count: Int) {
        if (!BuildConfig.DEBUG) return
        val safeCount = count.coerceIn(0, 3)
        val fakeEmails = (1..safeCount).map { "companion$it@irisfit.app" }
        _subscriptionState.value = _subscriptionState.value.copy(memberEmails = fakeEmails)
    }

    fun updateFamilySubscriptionStatus(
        isHost: Boolean = false,
        isMember: Boolean = false,
        hostEmail: String? = null,
        inviteCode: String? = null,
        isRevoked: Boolean = false
    ) {
        val nextStatus = when {
            isRevoked -> SubscriptionStatus.EXPIRED
            isHost || isMember -> SubscriptionStatus.ACTIVE
            else -> SubscriptionStatus.NONE
        }
        prefs.edit()
            .putString(KEY_SUB_STATUS, nextStatus.name)
            .putBoolean(KEY_IS_HOST, isHost)
            .putBoolean(KEY_IS_MEMBER, isMember)
            .putBoolean(KEY_IS_REVOKED, isRevoked)
            .putBoolean(KEY_IS_AUTO_RENEWING, isHost)
            .putString(KEY_HOST_EMAIL, hostEmail)
            .putString(KEY_INVITE_CODE, inviteCode)
            .apply()
        refreshState()
    }

    fun restoreHostPrivilege(hostEmail: String? = null) {
        val currentCode = _subscriptionState.value.inviteCode
        updateFamilySubscriptionStatus(
            isHost = true,
            isMember = false,
            hostEmail = hostEmail ?: _subscriptionState.value.hostEmail ?: "host@irisfit.app",
            inviteCode = currentCode
        )
    }

    fun revokeFamilySubscription() {
        updateFamilySubscriptionStatus(isRevoked = true)
    }

    fun updateSubscriptionStatus(isSubscribed: Boolean, isCompanion: Boolean = false, primaryEmail: String? = null, ownerEmail: String? = null) {
        updateFamilySubscriptionStatus(
            isHost = isSubscribed,
            isMember = isCompanion,
            hostEmail = ownerEmail ?: primaryEmail
        )
    }

    // --- Unified Full-Access Gating (billing.md §2-3: No per-feature Free/Pro split) ---

    fun isFocusShiftUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isSmoothPursuitUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isHealthConnectUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isColorToneUnlocked(toneIndex: Int): Boolean = _subscriptionState.value.isUnlocked

    /**
     * One-time 30-day free trial registration for fresh users (NONE) without Play Billing popup.
     * Strictly refuses to re-grant a free trial once expired/used (applies equally to all accounts,
     * including admins — admins have no subscription bypass).
     */
    fun startFreeTrialRegistration(email: String?): Boolean {
        val currentStatus = _subscriptionState.value.status
        if (hasUsedFreeTrial() ||
            currentStatus == SubscriptionStatus.EXPIRED ||
            currentStatus == SubscriptionStatus.REFUNDED
        ) {
            return false
        }
        val normalized = email?.trim()?.lowercase(java.util.Locale.US)?.takeIf { it.isNotBlank() }
        val now = System.currentTimeMillis()
        val expiryMs = now + TimeUnit.DAYS.toMillis(TRIAL_DURATION_DAYS.toLong())
        prefs.edit()
            .putBoolean(KEY_FREE_TRIAL_REGISTERED, true)
            .putBoolean(KEY_FREE_TRIAL_USED, true)
            .putString(KEY_SUB_STATUS, SubscriptionStatus.TRIAL.name)
            .putString(KEY_BASE_PLAN_ID, "monthly")
            .apply {
                if (normalized != null) putString(KEY_HOST_EMAIL, normalized)
            }
            .putBoolean(KEY_IS_HOST, true)
            .putBoolean(KEY_IS_REVOKED, false)
            .putBoolean(KEY_IS_OFFLINE_LOCKED, false)
            .putBoolean(KEY_IS_AUTO_RENEWING, false)
            .putBoolean(KEY_IS_GRACE_PERIOD, false)
            .putBoolean(KEY_ACCOUNT_MISMATCH, false)
            .putLong(KEY_EXPIRES_AT_TIMESTAMP, expiryMs)
            .putLong(KEY_LAST_ONLINE_TIME, now)
            .apply()
        _billingSyncSettled.value = true
        refreshState()
        return true
    }

    fun hasUsedFreeTrial(): Boolean = prefs.getBoolean(KEY_FREE_TRIAL_USED, false)

    fun isRegisteredFreeTrialActive(): Boolean {
        if (!prefs.getBoolean(KEY_FREE_TRIAL_REGISTERED, false)) return false
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT_TIMESTAMP, 0L)
        return expiresAt > System.currentTimeMillis()
    }

    companion object {
        private const val PREFS_NAME = "irisfit_subscription_prefs"
        private const val KEY_FIRST_INSTALL_TIME = "first_install_time"
        private const val KEY_SUB_STATUS = "subscription_status"
        private const val KEY_BASE_PLAN_ID = "active_base_plan_id"
        private const val KEY_PURCHASE_TOKEN = "active_purchase_token"
        private const val KEY_IS_AUTO_RENEWING = "is_auto_renewing"
        private const val KEY_IS_HOST = "is_family_host"
        private const val KEY_IS_MEMBER = "is_family_member"
        private const val KEY_IS_REVOKED = "is_revoked"
        private const val KEY_HOST_EMAIL = "host_email"
        private const val KEY_INVITE_CODE = "invite_code"
        private const val KEY_IS_GRACE_PERIOD = "is_grace_period"
        private const val KEY_IS_OFFLINE_LOCKED = "is_offline_locked"
        private const val KEY_ACCOUNT_MISMATCH = "has_account_mismatch"
        private const val KEY_EXPIRES_AT_TIMESTAMP = "expires_at_timestamp"
        private const val KEY_LAST_KNOWN_SERVER_TIME = "last_known_server_time"
        private const val KEY_LAST_ONLINE_TIME = "last_online_time"
        private const val KEY_DEBUG_ADMIN_OVERRIDE = "debug_admin_override"
        private const val KEY_DEBUG_TRIAL_DAYS = "debug_trial_days"
        private const val KEY_FREE_TRIAL_REGISTERED = "free_trial_registered"
        private const val KEY_FREE_TRIAL_USED = "free_trial_used"
        const val TRIAL_DURATION_DAYS = 30

        /** Admin accounts used strictly for server error-alert emails & admin mode (no subscription bypass). */
        val ADMIN_WHITELIST_EMAILS: Set<String> = setOf(
            "scyoun0101@gmail.com",
            "odrimijin07@gmail.com",
            "sizeryoun@gmail.com"
        )

        fun isAdminEmail(email: String?): Boolean {
            val normalized = email?.trim()?.lowercase(java.util.Locale.US) ?: return false
            return normalized in ADMIN_WHITELIST_EMAILS
        }
    }
}
