import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# Remove the autoTranslate function completely (from its comment block to its closing brace)
pattern_func = r'\s*/\*\*[\s\S]*?\*/\s*fun autoTranslate[\s\S]*?return result\s*\}\s*\}'
text = re.sub(pattern_func, '', text, flags=re.DOTALL)

# Modify the get() function to remove the call to autoTranslate and implement our English Default + Self Healing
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
    # Use regex if exact match fails
    text = re.sub(r'    fun get\(langCode: String, key: String\): String \{[\s\S]*?\}', get_replacement, text, flags=re.DOTALL)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("autoTranslate removed!")
