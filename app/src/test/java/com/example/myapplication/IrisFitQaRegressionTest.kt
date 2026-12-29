package com.example.myapplication

import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.CompletionRecord
import com.example.myapplication.session.CompletionRepository
import com.example.myapplication.session.CompletionStorage
import com.example.myapplication.session.EyeBatteryCalculator
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class IrisFitQaRegressionTest {
    @Test
    fun japaneseWarningMessageMustNotContainKorean() {
        val translated = AppLocalization.get("ja", "desc_warning")
        assertFalse("Japanese message contains Korean: $translated",
            Regex("[\\uAC00-\\uD7A3]").containsMatchIn(translated))
    }

    @Test
    fun localizedUsageDisclosureDoesNotMakeUnverifiedNetworkClaims() {
        val japanese = AppLocalization.get("ja", "usage_access_body")
        val spanish = AppLocalization.get("es", "usage_access_body")
        assertFalse(Regex("[\\uAC00-\\uD7A3]").containsMatchIn(japanese))
        assertFalse(Regex("[\\uAC00-\\uD7A3]").containsMatchIn(spanish))
        assertFalse(japanese.contains("外部サーバーに送信されません"))
        assertFalse(spanish.contains("nunca sale de tu dispositivo"))
    }

    @Test
    fun recoveryMustNotDecreaseWhenRestCountIsVeryLarge() {
        assertEquals(100,
            EyeBatteryCalculator.calculateBattery(0, Int.MAX_VALUE, 0).eyeHealthScore)
    }

    @Test
    fun duplicateSessionIdIsNotSavedAgainAfterRepositoryRecreation() {
        val storage = object : CompletionStorage {
            var value = ""
            override fun read(): String = value
            override fun write(value: String): Boolean {
                this.value = value
                return true
            }
        }
        val record = CompletionRecord(
            sessionId = UUID(0, 1).toString(),
            completedAtEpochMillis = 1L,
            completedLocalDate = "2026-11-14"
        )
        CompletionRepository(storage).save(record)
        val reopened = CompletionRepository(storage)
        reopened.save(record)
        assertEquals(listOf(record), reopened.records())
    }

    @Test
    fun wellnessHomeRetainsUsageAccessBannerAndDisclosureDialog() {
        val requiredKeys = listOf(
            "usage_perm_title",
            "usage_perm_desc",
            "usage_perm_btn",
            "usage_access_title",
            "usage_access_body",
            "usage_access_open_settings"
        )
        listOf("ko", "en", "ja", "es", "zh", "fr").forEach { lang ->
            requiredKeys.forEach { key ->
                val value = AppLocalization.get(lang, key)
                assertFalse("Missing localization for $lang:$key", value.isBlank() || value == key)
            }
        }

        val candidates = listOf(
            java.io.File("src/production/kotlin/com/example/myapplication/ui/WellnessHome.kt"),
            java.io.File("app/src/production/kotlin/com/example/myapplication/ui/WellnessHome.kt")
        )
        val wellnessHomeFile = candidates.firstOrNull { it.exists() }
            ?: error("WellnessHome.kt not found in expected module paths")
        val source = wellnessHomeFile.readText()
        assertFalse(
            "WellnessHome.kt must retain hasUsageStatsPermission check",
            !source.contains("hasUsageStatsPermission")
        )
        assertFalse(
            "WellnessHome.kt must retain home_usage_permission_banner",
            !source.contains("home_usage_permission_banner")
        )
        assertFalse(
            "WellnessHome.kt must retain UsageAccessDisclosureDialog",
            !source.contains("UsageAccessDisclosureDialog")
        )
        assertFalse(
            "WellnessHome.kt must retain openUsageStatsSettings",
            !source.contains("openUsageStatsSettings")
        )
    }
}
