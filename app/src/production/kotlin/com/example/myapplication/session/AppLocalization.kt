package com.example.myapplication.session

/**
 * IrisFit Unified Localization Engine (i18n)
 *
 * Single Source of Truth for app string localizations.
 * Delegates language maps to dedicated language source files:
 * - [stringsKo] in AppLocalizationKo.kt
 * - [stringsEn] in AppLocalizationEn.kt
 * - [stringsJa] in AppLocalizationJa.kt
 * - [stringsEs] in AppLocalizationEs.kt
 * - [stringsZh] in AppLocalizationZh.kt
 * - [stringsFr] in AppLocalizationFr.kt
 */
object AppLocalization {

    fun resolveEffectiveLang(selectedCode: String = ""): String {
        selectedCode.lowercase().takeIf { it in setOf("ko", "en", "ja", "es", "zh", "fr") }?.let { return it }
        val primaryLocale = try {
            android.content.res.Resources.getSystem().configuration.locales.get(0)
        } catch (_: Exception) {
            java.util.Locale.getDefault()
        }

        val sysLang = primaryLocale.language.lowercase()
        val tag = primaryLocale.toLanguageTag().lowercase()

        return when {
            sysLang.startsWith("ko") || tag.startsWith("ko") -> "ko"
            sysLang.startsWith("ja") || tag.startsWith("ja") -> "ja"
            sysLang.startsWith("es") || tag.startsWith("es") -> "es"
            sysLang.startsWith("zh") || tag.startsWith("zh") -> "zh"
            sysLang.startsWith("fr") || tag.startsWith("fr") -> "fr"
            else -> "en" // 🌐 Default to English for unsupported global locales
        }
    }

    fun localeFor(langCode: String = ""): java.util.Locale {
        return when (resolveEffectiveLang(langCode)) {
            "ko" -> java.util.Locale.KOREAN
            "ja" -> java.util.Locale.JAPANESE
            "es" -> java.util.Locale.forLanguageTag("es")
            "zh" -> java.util.Locale.SIMPLIFIED_CHINESE
            "fr" -> java.util.Locale.FRENCH
            else -> java.util.Locale.ENGLISH
        }
    }

    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "ko" -> stringsKo[key]
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            "zh" -> stringsZh[key]
            "fr" -> stringsFr[key]
            else -> stringsEn[key]
        }
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}
