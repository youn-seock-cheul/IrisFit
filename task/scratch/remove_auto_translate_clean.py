import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# 1. autoTranslate 함수 본문 전체 완전 삭제 (주석 포함)
pattern_func = r'    /\*\*[\s\S]*?\*/\n    fun autoTranslate[\s\S]*?return result\n    \}\n\n'
if re.search(pattern_func, text):
    text = re.sub(pattern_func, '', text)
else:
    # 좀 더 러프하게 매칭
    pattern_func_2 = r'    fun autoTranslate[\s\S]*?return result\n    \}\n\n'
    text = re.sub(pattern_func_2, '', text)


# 2. get() 함수 내 autoTranslate 호출부 제거 및 이전 턴의 English Default 로직 결합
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
            "zh" -> stringsZh[key]
            "fr" -> stringsFr[key]
            "ko" -> stringsKo[key]
            else -> stringsEn[key]
        }
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }"""

if get_target in text:
    text = text.replace(get_target, get_replacement)
else:
    # 정규식으로 get 덮어쓰기
    text = re.sub(r'    fun get\(langCode: String, key: String\): String \{[\s\S]*?\}', get_replacement, text, flags=re.DOTALL)


# 3. resolveEffectiveLang 로직 수정 ("else -> ko" 에서 "else -> en"으로)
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
    text = re.sub(r'else -> "ko" // Default fallback', r'else -> "en" // 글로벌 미지원 언어 구동 시 영어를 Default로 제공', text)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("autoTranslate successfully removed and get() safely updated.")
