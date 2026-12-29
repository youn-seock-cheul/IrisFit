package com.example.myapplication.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.myapplication.session.EyeBatterySnapshot
import com.example.myapplication.session.EyeBatteryStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * EyeBattery 데이터 레이어 싱글톤 어댑터 (EyeBatteryRepository)
 *
 * 담당 저장소 (100% 원위치 보존):
 * 1. "eye_battery_measurement_v1" (EyeBatterySnapshotStore 및 GuidedSessionViewModel 공동 사용)
 */
object EyeBatteryRepository {

    private const val TAG = "EyeBatteryRepo"
    private const val PREFERENCES = "eye_battery_measurement_v1"

    private val _currentSnapshotFlow = MutableStateFlow<EyeBatterySnapshot?>(null)
    val currentSnapshotFlow: StateFlow<EyeBatterySnapshot?> = _currentSnapshotFlow.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    }

    /**
     * 자정 날짜 봉인(Seal) + 당일 스냅샷 단일 Editor 커밋 배치 저장 (Dispatchers.IO 메인 스레드 락 차단 방지)
     */
    suspend fun saveSnapshotAtomic(context: Context, stats: EyeBatteryStats): Boolean = withContext(Dispatchers.IO) {
        RepositoryLock.withLock {
            val today = LocalDate.now().toString()
            val prefs = getPrefs(context)

            val lastObserved = prefs.getString("last_observed_day", today) ?: today

            if (today < lastObserved || prefs.getBoolean("snapshot_${today}_confirmed", false)) {
                return@withLock false
            }

            // 단일 Editor 객체에 자정 봉인 + last_observed_day 갱신 + 당일 수치를 100% 한꺼번에 배치(Batch)
            val editor = prefs.edit()
            if (today > lastObserved) {
                editor.putBoolean("snapshot_${lastObserved}_confirmed", true)
                editor.putString("last_observed_day", today)
            }

            editor.putBoolean("snapshot_${today}_measured", stats.screenTimeMeasured)
            editor.putInt("snapshot_${today}_score", stats.eyeHealthScore)
            editor.putInt("snapshot_${today}_screen_minutes", stats.screenTimeMinutes)

            // 동기식 commit() 및 3회 재시도 루프
            var success = false
            var attempt = 0
            while (attempt < 3 && !success) {
                success = editor.commit()
                if (!success) {
                    attempt++
                    try { Thread.sleep(50) } catch (_: Exception) {}
                }
            }

            if (success) {
                _currentSnapshotFlow.value = EyeBatterySnapshot(stats.eyeHealthScore, stats.screenTimeMinutes, false)
            } else {
                Log.e(TAG, "Failed to commit battery snapshot to disk after 3 attempts. Memory state flow not updated.")
            }
            success
        }
    }

    /**
     * 오늘 스냅샷 안전 읽기 (위젯 및 UI 용 non-blocking read: tryLock 기반 ANR 0% 보장)
     */
    fun readToday(context: Context): EyeBatterySnapshot? {
        if (RepositoryLock.tryLock()) {
            try {
                val prefs = getPrefs(context)
                val today = LocalDate.now().toString()
                if (!prefs.getBoolean("snapshot_${today}_measured", false)) return EyeBatterySnapshot(-1, 0, false)
                val score = prefs.getInt("snapshot_${today}_score", -1)
                if (score !in 0..100 && score != -1) return EyeBatterySnapshot(-1, 0, false)
                val mins = prefs.getInt("snapshot_${today}_screen_minutes", 0).coerceAtLeast(0)
                val lastObserved = prefs.getString("last_observed_day", today) ?: today
                val isConfirmed = prefs.getBoolean("snapshot_${today}_confirmed", false) || today < lastObserved
                return EyeBatterySnapshot(score, mins, isConfirmed)
            } finally {
                RepositoryLock.unlock()
            }
        } else {
            // 백그라운드 IO에서 락 점유 중일 경우 메인 스레드를 블로킹하지 않고 인메모리 Flow 수치 즉시 반환 (ANR 0%)
            return _currentSnapshotFlow.value ?: EyeBatterySnapshot(-1, 0, false)
        }
    }

    /**
     * 헬스 커넥트 연동 활성화 상태 저장
     */
    suspend fun saveHealthConnectEnabled(context: Context, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        RepositoryLock.withLock {
            val prefs = getPrefs(context)
            var success = false
            var attempt = 0
            while (attempt < 3 && !success) {
                success = prefs.edit().putBoolean("health_connect_enabled", enabled).commit()
                if (!success) {
                    attempt++
                    try { Thread.sleep(50) } catch (_: Exception) {}
                }
            }
            if (!success) {
                Log.e(TAG, "Failed to commit health connect enabled status after 3 attempts.")
            }
            success
        }
    }

    /**
     * 헬스 커넥트 연동 활성화 상태 판독
     */
    fun isHealthConnectEnabled(context: Context): Boolean {
        return RepositoryLock.withLock {
            val prefs = getPrefs(context)
            prefs.getBoolean("health_connect_enabled", false)
        }
    }

    /**
     * 피로도 상태 이름 저장
     */
    suspend fun saveLastFatigueStatus(context: Context, statusName: String): Boolean = withContext(Dispatchers.IO) {
        RepositoryLock.withLock {
            val prefs = getPrefs(context)
            var success = false
            var attempt = 0
            while (attempt < 3 && !success) {
                success = prefs.edit().putString("last_fatigue_status", statusName).commit()
                if (!success) {
                    attempt++
                    try { Thread.sleep(50) } catch (_: Exception) {}
                }
            }
            if (!success) {
                Log.e(TAG, "Failed to commit last fatigue status after 3 attempts.")
            }
            success
        }
    }

    /**
     * 피로도 상태 이름 판독
     */
    fun getLastFatigueStatus(context: Context): String {
        return RepositoryLock.withLock {
            val prefs = getPrefs(context)
            prefs.getString("last_fatigue_status", "") ?: ""
        }
    }
}
