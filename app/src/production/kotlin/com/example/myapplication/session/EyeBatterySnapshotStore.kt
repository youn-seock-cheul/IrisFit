package com.example.myapplication.session

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

data class EyeBatterySnapshot(
    val score: Int,
    val screenTimeMinutes: Int,
    val isConfirmed: Boolean = false
)

object EyeBatterySnapshotStore {
    private const val PREFERENCES = "eye_battery_measurement_v1"

    fun save(context: Context, stats: EyeBatteryStats) {
        com.example.myapplication.data.repository.RepositoryLock.withLock {
            val today = LocalDate.now().toString()
            val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

            // 1. 기존 레거시 단일 키 마이그레이션
            migrateLegacyIfNeeded(prefs, today)

            val lastObserved = prefs.getString("last_observed_day", today) ?: today

            // 2. 날짜 전진 시 이전 관찰 날짜 확정(Seal) + 당일 진행 중 스냅샷 단일 Editor 저장
            val editor = prefs.edit()
            if (today > lastObserved) {
                editor.putBoolean("snapshot_${lastObserved}_confirmed", true)
                    .putString("last_observed_day", today)
            }

            // 3. 과거 이동 및 확정 날짜 보호: 관찰된 날짜보다 과거이거나 이미 확정된 날짜는 덮어쓰기 차단
            if (today < lastObserved || prefs.getBoolean("snapshot_${today}_confirmed", false)) {
                return@withLock
            }

            // 4. 당일 진행 중 스냅샷 저장
            editor.putString("last_observed_day", if (today > lastObserved) today else lastObserved)
                .putBoolean("snapshot_${today}_measured", stats.screenTimeMeasured)
                .putInt("snapshot_${today}_score", stats.eyeHealthScore)
                .putInt("snapshot_${today}_screen_minutes", stats.screenTimeMinutes)
                .commit()
        }
    }

    fun readSnapshot(context: Context, date: String = LocalDate.now().toString()): EyeBatterySnapshot? {
        return com.example.myapplication.data.repository.RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            migrateLegacyIfNeeded(prefs, LocalDate.now().toString())

            if (!prefs.getBoolean("snapshot_${date}_measured", false)) return@withLock EyeBatterySnapshot(-1, 0, false)
            val score = prefs.getInt("snapshot_${date}_score", -1)
            if (score !in 0..100 && score != -1) return@withLock EyeBatterySnapshot(-1, 0, false)
            val mins = prefs.getInt("snapshot_${date}_screen_minutes", 0).coerceAtLeast(0)
            val lastObserved = prefs.getString("last_observed_day", date) ?: date
            val isConfirmed = prefs.getBoolean("snapshot_${date}_confirmed", false) || date < lastObserved
            EyeBatterySnapshot(score, mins, isConfirmed)
        }
    }

    fun readToday(context: Context): EyeBatterySnapshot? {
        return readSnapshot(context, LocalDate.now().toString())
    }

    fun isConfirmed(context: Context, date: String): Boolean {
        return com.example.myapplication.data.repository.RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            val lastObserved = prefs.getString("last_observed_day", date) ?: date
            prefs.getBoolean("snapshot_${date}_confirmed", false) || date < lastObserved
        }
    }

    private fun migrateLegacyIfNeeded(prefs: SharedPreferences, today: String) {
        val legacyDay = prefs.getString("snapshot_day", null) ?: return
        if (!prefs.contains("snapshot_${legacyDay}_score")) {
            val score = prefs.getInt("snapshot_score", -1)
            val mins = prefs.getInt("snapshot_screen_minutes", 0)
            val measured = prefs.getBoolean("snapshot_measured", false)
            val isHistorical = legacyDay < today

            prefs.edit()
                .putBoolean("snapshot_${legacyDay}_measured", measured)
                .putInt("snapshot_${legacyDay}_score", score)
                .putInt("snapshot_${legacyDay}_screen_minutes", mins)
                .putBoolean("snapshot_${legacyDay}_confirmed", isHistorical)
                .putString("last_observed_day", if (today > legacyDay) today else legacyDay)
                .remove("snapshot_day")
                .remove("snapshot_score")
                .remove("snapshot_screen_minutes")
                .remove("snapshot_measured")
                .apply()
        }
    }
}
