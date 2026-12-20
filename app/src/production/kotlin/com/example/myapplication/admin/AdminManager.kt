package com.example.myapplication.admin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myapplication.BuildConfig
import com.example.myapplication.billing.EntitlementManager
import java.security.MessageDigest

/**
 * Debug-Only QA / Admin Control Manager.
 * Strictly disabled in Release builds (BuildConfig.DEBUG == false) so no hardcoded password
 * or Play Billing bypass exists in production APKs.
 */
object AdminManager {

    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 10 * 60 * 1000L
    private const val DEBUG_QA_PASSWORD_SHA256 =
        "8f40436a02a086b2ae14cbe3d3d20f7110c337fa119b339466cfa27c89936253"

    private var failedAttempts by mutableIntStateOf(0)
    private var lockoutUntilMs by mutableStateOf(0L)

    var isSessionAuthenticated by mutableStateOf(false)
        private set

    var forcedBatteryLevel by mutableStateOf<Int?>(null)

    var isMockCheerAllowed by mutableStateOf(false)

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String): Pair<Boolean, String> {
        if (!BuildConfig.DEBUG) {
            return Pair(false, "")
        }

        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val remainingSec = (lockoutUntilMs - now) / 1000L
            val min = remainingSec / 60
            val sec = remainingSec % 60
            return Pair(false, "Too many attempts (${min}m ${sec}s remaining)")
        }

        val isMatched = sha256Hex(password.trim()) == DEBUG_QA_PASSWORD_SHA256
        if (isMatched) {
            failedAttempts = 0
            lockoutUntilMs = 0L
            isSessionAuthenticated = true
            return Pair(true, "Debug QA session unlocked.")
        } else {
            failedAttempts++
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                lockoutUntilMs = now + LOCKOUT_DURATION_MS
                return Pair(false, "Locked for 10 minutes after 5 failed attempts.")
            }
            val remainingTries = MAX_FAILED_ATTEMPTS - failedAttempts
            return Pair(false, "Invalid debug QA password ($remainingTries attempts left)")
        }
    }

    fun forceDangerBattery() {
        if (!BuildConfig.DEBUG || !isSessionAuthenticated) return
        forcedBatteryLevel = 15
    }

    fun clearBatteryOverride() {
        forcedBatteryLevel = null
    }

    fun toggleProStatus(entitlementManager: EntitlementManager): Boolean {
        if (!BuildConfig.DEBUG || !isSessionAuthenticated) {
            return entitlementManager.subscriptionState.value.isUnlocked
        }
        val currentIsPro = entitlementManager.subscriptionState.value.isUnlocked
        entitlementManager.setDebugAdminOverride(true)
        return if (currentIsPro) {
            entitlementManager.updateFamilySubscriptionStatus(isHost = false, isMember = false, isRevoked = true)
            false
        } else {
            entitlementManager.restoreHostPrivilege("qa-debug@irisfit.app")
            true
        }
    }

    fun resetCheerCooldown(context: Context) {
        if (!BuildConfig.DEBUG || !isSessionAuthenticated) return
        com.example.myapplication.data.GlobalCheerManager.resetCooldownAtomic(context)
        com.example.myapplication.data.GlobalCheerManager.getRemainingCooldownSeconds(context)
    }

    fun resetDailyCheerLimit(context: Context) {
        if (!BuildConfig.DEBUG || !isSessionAuthenticated) return
        com.example.myapplication.data.GlobalCheerManager.resetSentCountForTesting(context)
        com.example.myapplication.data.GlobalCheerManager.resetCooldownAtomic(context)
    }

    fun getLockoutRemainingText(): String? {
        if (!BuildConfig.DEBUG) return null
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val remainingSec = (lockoutUntilMs - now) / 1000L
            val min = remainingSec / 60
            val sec = remainingSec % 60
            return "${min}m ${sec}s"
        }
        return null
    }
}
