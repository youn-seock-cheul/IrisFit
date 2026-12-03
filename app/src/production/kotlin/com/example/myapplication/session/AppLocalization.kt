package com.example.myapplication.session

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
            else -> "en" // 🌐 글로벌 미지원 언어 구동 시 영어를 Default로 제공
        }
    }

    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            "zh" -> stringsZh[key]
            "fr" -> stringsFr[key]
            else -> stringsKo[key]
        }
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}
