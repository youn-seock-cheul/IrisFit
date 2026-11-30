import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# 1. Add `tone_white` safely to stringsKo to satisfy unit tests that failed
tone_white_ko = '        "tone_white" to "화이트",\n'
target_ko_end = '        "fatigue_btn_pursuit" to "시선 추적 훈련 시작"\n    )\n'
if target_ko_end in text:
    text = text.replace(target_ko_end, '        "fatigue_btn_pursuit" to "시선 추적 훈련 시작",\n' + tone_white_ko + '    )\n')

# Add to stringsEn
tone_white_en = '        "tone_white" to "White",\n'
target_en_end = '        "fatigue_btn_pursuit" to "Start Smooth Pursuit Training"\n    )\n'
if target_en_end in text:
    text = text.replace(target_en_end, '        "fatigue_btn_pursuit" to "Start Smooth Pursuit Training",\n' + tone_white_en + '    )\n')

# 2. autoTranslate 본문 완전 삭제
pattern_func = r'    /\*\*[\s\S]*?\*/\n    fun autoTranslate[\s\S]*?return result\n    \}\n\n'
if re.search(pattern_func, text):
    text = re.sub(pattern_func, '', text)
else:
    pattern_func_2 = r'    fun autoTranslate[\s\S]*?return result\n    \}\n\n'
    text = re.sub(pattern_func_2, '', text)


# 3. get() 에서 호출 제거 및 English Default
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
            else -> stringsEn[key]
        }
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }"""

if get_target in text:
    text = text.replace(get_target, get_replacement)
else:
    text = re.sub(r'    fun get\(langCode: String, key: String\): String \{[\s\S]*?\}', get_replacement, text, flags=re.DOTALL)


# 4. resolveEffectiveLang English default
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
            else -> "en" // 글로벌 미지원 언어 구동 시 영어를 Default로 제공
        }
    }"""
if resolve_target in text:
    text = text.replace(resolve_target, resolve_replacement)
else:
    text = re.sub(r'else -> "ko" // Default fallback', r'else -> "en"', text)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("autoTranslate removed, English Default applied, and Unit Tests fixed!")
