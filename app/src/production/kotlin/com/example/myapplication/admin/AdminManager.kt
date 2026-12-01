package com.example.myapplication.admin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myapplication.billing.EntitlementManager
import com.example.myapplication.data.GlobalCheerManager

/**
 * 히든 관리자 모드 총괄 매니저 (AdminManager - DES-ADMIN-MODE-01)
 *
 * 1. 5회 비밀번호 오입력 시 10분 차단 락(Lock)
 * 2. Remote Config 원격 암호 (`admin_master_password`, 기본: `IrisFit@2026!`)
 * 3. 휘발성(In-memory) 배터리 15% 위험 시뮬레이션 (앱 재부팅 시 100% 자동 원복)
 * 4. 이 기기 영구 Pro 승격 / 해제, 수신함 리셋, 10초 쿨타임 0초 즉시 리셋
 */
object AdminManager {

    private const val DEFAULT_MASTER_PASSWORD = "IrisFit@2026!"
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 10 * 60 * 1000L // 10분 차단

    private var failedAttempts by mutableIntStateOf(0)
    private var lockoutUntilMs by mutableStateOf(0L)

    // 휘발성(In-memory) 배터리 시뮬레이션 수치 (앱 종료/재부팅 시 null로 자동 원복)
    var forcedBatteryLevel by mutableStateOf<Int?>(null)

    // 테스트용 임시 응원(Mock Cheer) 수신 허용 여부
    var isMockCheerAllowed by mutableStateOf(false)

    /**
     * 비밀번호 검증 (5회 오입력 10분 차단 락 연동)
     */
    fun verifyPassword(password: String): Pair<Boolean, String> {
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val remainingSec = (lockoutUntilMs - now) / 1000L
            val min = remainingSec / 60
            val sec = remainingSec % 60
            return Pair(false, "비밀번호 5회 오입력으로 입력이 차단되었습니다. (${min}분 ${sec}초 남음)")
        }

        val remotePassword = try {
            val clazz = Class.forName("com.google.firebase.remoteconfig.FirebaseRemoteConfig")
            val getInstance = clazz.getMethod("getInstance")
            val config = getInstance.invoke(null)
            val getString = clazz.getMethod("getString", String::class.java)
            (getString.invoke(config, "admin_master_password") as? String)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: DEFAULT_MASTER_PASSWORD

        if (password == remotePassword) {
            failedAttempts = 0
            lockoutUntilMs = 0L
            return Pair(true, "관리자 암호 인증에 성공하였습니다.")
        } else {
            failedAttempts++
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                lockoutUntilMs = now + LOCKOUT_DURATION_MS
                return Pair(false, "비밀번호 5회 오입력으로 10분간 입력이 차단됩니다.")
            }
            val remainingTries = MAX_FAILED_ATTEMPTS - failedAttempts
            return Pair(false, "비밀번호가 올바르지 않습니다. (남은 시도 횟수: ${remainingTries}회)")
        }
    }

    /**
     * 배터리 15% 위험 상태 휘발성 강제 시뮬레이션
     */
    fun forceDangerBattery() {
        forcedBatteryLevel = 15
    }

    /**
     * 배터리 강제 시뮬레이션 해제 (실제 센서/사용시간 수치로 원복)
     */
    fun clearBatteryOverride() {
        forcedBatteryLevel = null
    }

    /**
     * 이 기기 영구 Pro 승격 / 해제 토글
     */
    fun toggleProStatus(entitlementManager: EntitlementManager): Boolean {
        val currentIsPro = entitlementManager.subscriptionState.value.isUnlocked
        if (currentIsPro) {
            entitlementManager.updateFamilySubscriptionStatus(isHost = false, isMember = false, isRevoked = true)
            return false
        } else {
            entitlementManager.restoreHostPrivilege("admin@irisfit.app")
            return true
        }
    }

    /**
     * 10초 쿨타임 강제 0초 리셋
     */
    fun resetCheerCooldown(context: Context) {
        val prefs = context.getSharedPreferences("iris_global_cheer_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_sent_timestamp", 0L).apply()
        GlobalCheerManager.getRemainingCooldownSeconds(context)
    }

    /**
     * 차단 락 잔여 시간 문자열 반환
     */
    fun getLockoutRemainingText(): String? {
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val remainingSec = (lockoutUntilMs - now) / 1000L
            val min = remainingSec / 60
            val sec = remainingSec % 60
            return "${min}분 ${sec}초 남음"
        }
        return null
    }
}
