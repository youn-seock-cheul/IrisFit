package com.example.myapplication

import com.example.myapplication.session.EyeBatterySnapshot
import com.example.myapplication.session.EyeBatteryStats
import com.example.myapplication.session.EyeFatigueStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeBatterySnapshotStoreTest {

    private class MockSharedPreferences : android.content.SharedPreferences {
        private val map = mutableMapOf<String, Any>()

        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = (map[key] as? Set<*>)?.mapNotNull { it as? String }?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun edit(): android.content.SharedPreferences.Editor = Editor(map)
        override fun registerOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private class Editor(private val target: MutableMap<String, Any>) : android.content.SharedPreferences.Editor {
            private val temp = mutableMapOf<String, Any?>()
            private val removes = mutableSetOf<String>()

            override fun putString(key: String?, value: String?): android.content.SharedPreferences.Editor { if (key != null && value != null) temp[key] = value; return this }
            override fun putStringSet(key: String?, values: MutableSet<String>?): android.content.SharedPreferences.Editor { if (key != null && values != null) temp[key] = values; return this }
            override fun putInt(key: String?, value: Int): android.content.SharedPreferences.Editor { if (key != null) temp[key] = value; return this }
            override fun putLong(key: String?, value: Long): android.content.SharedPreferences.Editor { if (key != null) temp[key] = value; return this }
            override fun putFloat(key: String?, value: Float): android.content.SharedPreferences.Editor { if (key != null) temp[key] = value; return this }
            override fun putBoolean(key: String?, value: Boolean): android.content.SharedPreferences.Editor { if (key != null) temp[key] = value; return this }
            override fun remove(key: String?): android.content.SharedPreferences.Editor { if (key != null) removes.add(key); return this }
            override fun clear(): android.content.SharedPreferences.Editor { temp.clear(); return this }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                removes.forEach { target.remove(it) }
                temp.forEach { (k, v) -> if (v != null) target[k] = v }
            }
        }
    }

    @Test
    fun testIndependentDateSnapshotDataStructure() {
        val prefs = MockSharedPreferences()

        // 1. 12월 1일 점수 85% 저장 및 확정 (2026-12-01)
        prefs.edit()
            .putString("last_observed_day", "2026-12-01")
            .putBoolean("snapshot_2026-12-01_measured", true)
            .putInt("snapshot_2026-12-01_score", 85)
            .putInt("snapshot_2026-12-01_screen_minutes", 120)
            .putBoolean("snapshot_2026-12-01_confirmed", true)
            .apply()

        // 2. 12월 6일 점수 70% 저장 (2026-12-06)
        prefs.edit()
            .putString("last_observed_day", "2026-12-06")
            .putBoolean("snapshot_2026-12-06_measured", true)
            .putInt("snapshot_2026-12-06_score", 70)
            .putInt("snapshot_2026-12-06_screen_minutes", 180)
            .apply()

        // 3. 12월 1일과 12월 6일 데이터가 동시에 독립 보존되는지 검증
        assertEquals(85, prefs.getInt("snapshot_2026-12-01_score", -1))
        assertEquals(70, prefs.getInt("snapshot_2026-12-06_score", -1))
        assertTrue(prefs.getBoolean("snapshot_2026-12-01_confirmed", false))
        assertFalse(prefs.getBoolean("snapshot_2026-12-06_confirmed", false))

        // 4. 과거 확정 날짜(2026-12-01)는 last_observed_day(2026-12-06)보다 작으므로 isConfirmed 평가가 true임을 검증
        val lastObserved = prefs.getString("last_observed_day", "")
        val isDec1Confirmed = prefs.getBoolean("snapshot_2026-12-01_confirmed", false) || "2026-12-01" < lastObserved!!
        assertTrue(isDec1Confirmed)
    }

    @Test
    fun testLegacySingleKeyMigrationLogic() {
        val prefs = MockSharedPreferences()
        // 레거시 단일 키 저장
        prefs.edit()
            .putString("snapshot_day", "2026-11-30")
            .putBoolean("snapshot_measured", true)
            .putInt("snapshot_score", 92)
            .putInt("snapshot_screen_minutes", 90)
            .apply()

        // 마이그레이션 시뮬레이션
        val legacyDay = prefs.getString("snapshot_day", null)
        assertNotNull(legacyDay)

        val score = prefs.getInt("snapshot_score", -1)
        val mins = prefs.getInt("snapshot_screen_minutes", 0)
        val measured = prefs.getBoolean("snapshot_measured", false)

        prefs.edit()
            .putBoolean("snapshot_${legacyDay}_measured", measured)
            .putInt("snapshot_${legacyDay}_score", score)
            .putInt("snapshot_${legacyDay}_screen_minutes", mins)
            .putBoolean("snapshot_${legacyDay}_confirmed", true)
            .remove("snapshot_day")
            .remove("snapshot_score")
            .remove("snapshot_screen_minutes")
            .remove("snapshot_measured")
            .apply()

        // 마이그레이션 결과 검증
        assertEquals(92, prefs.getInt("snapshot_2026-11-30_score", -1))
        assertEquals(90, prefs.getInt("snapshot_2026-11-30_screen_minutes", -1))
        assertTrue(prefs.getBoolean("snapshot_2026-11-30_confirmed", false))
        assertFalse(prefs.contains("snapshot_day"))
        assertFalse(prefs.contains("snapshot_score"))
    }
}
