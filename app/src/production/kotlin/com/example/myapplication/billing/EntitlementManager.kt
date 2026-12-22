package com.example.myapplication.billing

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.BuildConfig
import com.example.myapplication.model.PlanType
import com.example.myapplication.model.SubscriptionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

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
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
        prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, installTime).apply()
        return installTime
    }

    private fun computeInitialState(): SubscriptionState {
        val installTime = getInstallTimestamp()
        val elapsedMillis = System.currentTimeMillis() - installTime
        val elapsedDays = TimeUnit.MILLISECONDS.toDays(elapsedMillis).toInt()
        val daysRemaining = (TRIAL_DURATION_DAYS - elapsedDays).coerceAtLeast(0)

        val isHost = prefs.getBoolean(KEY_IS_HOST, false)
        val isMember = prefs.getBoolean(KEY_IS_MEMBER, false)
        val isRevoked = prefs.getBoolean(KEY_IS_REVOKED, false)
        val isInGrace = prefs.getBoolean(KEY_IS_GRACE_PERIOD, false)
        val isOfflineLocked = prefs.getBoolean(KEY_IS_OFFLINE_LOCKED, false)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT_TIMESTAMP, 0L)

        val planType = when {
            isRevoked -> PlanType.FREE
            isHost -> PlanType.FAMILY_HOST
            isMember -> PlanType.FAMILY_MEMBER
            daysRemaining > 0 -> PlanType.FREE_TRIAL
            else -> PlanType.EXPIRED
        }

        return SubscriptionState(
            planType = planType,
            installTimestamp = installTime,
            trialDaysRemaining = daysRemaining,
            hostEmail = prefs.getString(KEY_HOST_EMAIL, null),
            inviteCode = prefs.getString(KEY_INVITE_CODE, null),
            expiresAtTimestamp = expiresAt,
            isInGracePeriod = isInGrace,
            isOfflineLocked = isOfflineLocked
        )
    }

    fun checkOfflineAndExpirationStatus() {
        val now = System.currentTimeMillis()
        val isPaidSubscriber = prefs.getBoolean(KEY_IS_HOST, false)
        if (isPaidSubscriber) {
            if (prefs.getBoolean(KEY_IS_OFFLINE_LOCKED, false)) {
                prefs.edit().putBoolean(KEY_IS_OFFLINE_LOCKED, false).apply()
            }
            refreshState()
            return
        }

        val lastKnownTime = prefs.getLong(KEY_LAST_KNOWN_SERVER_TIME, now)
        if (now < lastKnownTime) {
            prefs.edit().putBoolean(KEY_IS_OFFLINE_LOCKED, true).apply()
            refreshState()
            return
        }
        prefs.edit().putLong(KEY_LAST_KNOWN_SERVER_TIME, now).apply()

        val lastOnlineTime = prefs.getLong(KEY_LAST_ONLINE_TIME, now)
        val isExceeded72h = (now - lastOnlineTime) > 72 * 60 * 60 * 1000L
        if (isExceeded72h) {
            prefs.edit().putBoolean(KEY_IS_OFFLINE_LOCKED, true).apply()
        }

        refreshState()
    }

    fun refreshState() {
        _subscriptionState.value = computeInitialState()
    }

    /**
     * Updates subscription status specifically from Google Play Billing query results
     * without clobbering debug QA overrides or member/revoked states.
     */
    fun updatePlayBillingStatus(hasActivePlaySubscription: Boolean) {
        val debugOverride = BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_ADMIN_OVERRIDE, false)
        if (!debugOverride) {
            prefs.edit().apply {
                putBoolean(KEY_IS_HOST, hasActivePlaySubscription)
                if (hasActivePlaySubscription) {
                    putBoolean(KEY_IS_REVOKED, false)
                    putBoolean(KEY_IS_OFFLINE_LOCKED, false)
                }
            }.apply()
        }
        _billingSyncSettled.value = true
        refreshState()
    }

    fun setDebugAdminOverride(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putBoolean(KEY_DEBUG_ADMIN_OVERRIDE, enabled).apply()
    }

    fun setDebugTrialDaysRemaining(daysRemaining: Int) {
        if (!BuildConfig.DEBUG) return
        val clamped = daysRemaining.coerceIn(0, TRIAL_DURATION_DAYS)
        val elapsedDays = (TRIAL_DURATION_DAYS - clamped).toLong()
        val fakeInstallTime = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(elapsedDays)
        prefs.edit()
            .putLong(KEY_FIRST_INSTALL_TIME, fakeInstallTime)
            .putBoolean(KEY_IS_HOST, false)
            .putBoolean(KEY_IS_MEMBER, false)
            .putBoolean(KEY_IS_REVOKED, false)
            .apply()
        refreshState()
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
        prefs.edit()
            .putBoolean(KEY_IS_HOST, isHost)
            .putBoolean(KEY_IS_MEMBER, isMember)
            .putBoolean(KEY_IS_REVOKED, isRevoked)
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

    // --- Feature Gating Functions ---

    fun isFocusShiftUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isSmoothPursuitUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isHealthConnectUnlocked(): Boolean = _subscriptionState.value.isUnlocked

    fun isColorToneUnlocked(toneIndex: Int): Boolean {
        return if (toneIndex == 0) true else _subscriptionState.value.isUnlocked
    }

    companion object {
        private const val PREFS_NAME = "irisfit_subscription_prefs"
        private const val KEY_FIRST_INSTALL_TIME = "first_install_time"
        private const val KEY_IS_HOST = "is_family_host"
        private const val KEY_IS_MEMBER = "is_family_member"
        private const val KEY_IS_REVOKED = "is_revoked"
        private const val KEY_HOST_EMAIL = "host_email"
        private const val KEY_INVITE_CODE = "invite_code"
        private const val KEY_IS_GRACE_PERIOD = "is_grace_period"
        private const val KEY_IS_OFFLINE_LOCKED = "is_offline_locked"
        private const val KEY_EXPIRES_AT_TIMESTAMP = "expires_at_timestamp"
        private const val KEY_LAST_KNOWN_SERVER_TIME = "last_known_server_time"
        private const val KEY_LAST_ONLINE_TIME = "last_online_time"
        private const val KEY_DEBUG_ADMIN_OVERRIDE = "debug_admin_override"
        const val TRIAL_DURATION_DAYS = 90
    }
}
