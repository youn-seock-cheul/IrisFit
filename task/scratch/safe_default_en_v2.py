import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# 1. resolveEffectiveLang 로직 수정 ("else -> ko" 에서 "else -> en"으로)
resolve_target = """    fun resolveEffectiveLang(langCode: String): String {
        return when (langCode.lowercase()) {
            "ko" -> "ko"
            "en" -> "en"
            "ja" -> "ja"
            "es" -> "es"
            "zh", "zh-cn", "zh-tw" -> "zh"
            "fr" -> "fr"
            else -> "ko" // Default fallback
        }
    }"""

resolve_replacement = """    fun resolveEffectiveLang(langCode: String): String {
        return when (langCode.lowercase()) {
            "ko" -> "ko"
            "en" -> "en"
            "ja" -> "ja"
            "es" -> "es"
            "zh", "zh-cn", "zh-tw" -> "zh"
            "fr" -> "fr"
            else -> "en" // 🌐 글로벌 미지원 언어 구동 시 영어를 Default로 제공
        }
    }"""

# 2. get() 로직 수정 (번역 누락 시 1순위 영어 Fallback)
get_target = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            else -> stringsKo[key]
        }
        return translated ?: autoTranslate(stringsKo[key] ?: key, effectiveLang)
    }"""

get_replacement = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            "ko" -> stringsKo[key]
            else -> null // Auto translate handled below
        }
        // 1순위: 맵에서 찾음
        // 2순위: 영어(en) Fallback
        // 3순위: 한국어(ko) Fallback
        // 4순위: AutoTranslate (zh, fr 등)
        val fallback = translated ?: stringsEn[key] ?: stringsKo[key]
        return fallback ?: autoTranslate(stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }, effectiveLang)
    }"""

if resolve_target in text:
    text = text.replace(resolve_target, resolve_replacement)
else:
    text = re.sub(r'else -> "ko" // Default fallback', r'else -> "en" // 글로벌 미지원 언어 구동 시 영어를 Default로 제공', text)

if get_target in text:
    text = text.replace(get_target, get_replacement)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("Safely updated resolveEffectiveLang and get() for English Default Policy (without triggering missing var errors).")
