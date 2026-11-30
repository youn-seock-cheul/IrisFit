import re
from pairs import ko_pairs
from build_full_zh_fr import zh_translations, fr_translations

def generate_kotlin_map(map_name, dict_data):
    lines = [f"    internal val {map_name} = mapOf("]
    for k, v in ko_pairs:
        val = dict_data.get(k, v)
        # Escape quotes and newlines for Kotlin string literals
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines[-1] = lines[-1].rstrip(',') # remove trailing comma on last item if preferred, or keep
    lines.append("    )")
    return "\n".join(lines)

zh_code = generate_kotlin_map("stringsZh", zh_translations)
fr_code = generate_kotlin_map("stringsFr", fr_translations)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# Replace resolveEffectiveLang
old_resolve = """    fun resolveEffectiveLang(selectedCode: String = ""): String {
        selectedCode.lowercase().takeIf { it in setOf("ko", "en", "ja", "es") }?.let { return it }
        val primaryLocale = try {
            android.content.res.Resources.getSystem().configuration.locales.get(0)
        } catch (_: Exception) {
            java.util.Locale.getDefault()
        }

        val sysLang = primaryLocale.language.lowercase()
        val tag = primaryLocale.toLanguageTag().lowercase()

        return when {
            sysLang.startsWith("en") || tag.startsWith("en") -> "en"
            sysLang.startsWith("ja") || tag.startsWith("ja") -> "ja"
            sysLang.startsWith("es") || tag.startsWith("es") -> "es"
            else -> "ko"
        }
    }"""

new_resolve = """    fun resolveEffectiveLang(selectedCode: String = ""): String {
        selectedCode.lowercase().takeIf { it in setOf("ko", "en", "ja", "es", "zh", "fr") }?.let { return it }
        val primaryLocale = try {
            android.content.res.Resources.getSystem().configuration.locales.get(0)
        } catch (_: Exception) {
            java.util.Locale.getDefault()
        }

        val sysLang = primaryLocale.language.lowercase()
        val tag = primaryLocale.toLanguageTag().lowercase()

        return when {
            sysLang.startsWith("en") || tag.startsWith("en") -> "en"
            sysLang.startsWith("ja") || tag.startsWith("ja") -> "ja"
            sysLang.startsWith("es") || tag.startsWith("es") -> "es"
            sysLang.startsWith("zh") || tag.startsWith("zh") -> "zh"
            sysLang.startsWith("fr") || tag.startsWith("fr") -> "fr"
            else -> "ko"
        }
    }"""

text = text.replace(old_resolve, new_resolve)

# Replace get function
old_get = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            else -> stringsKo[key]
        }
        return translated ?: autoTranslate(stringsKo[key] ?: key, effectiveLang)
    }"""

new_get = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            "zh" -> stringsZh[key]
            "fr" -> stringsFr[key]
            else -> stringsKo[key]
        }
        return translated ?: autoTranslate(stringsKo[key] ?: key, effectiveLang)
    }"""

text = text.replace(old_get, new_get)

# Insert stringsZh and stringsFr before resolveEffectiveLang
insert_pos = text.find("    fun resolveEffectiveLang")
text = text[:insert_pos] + zh_code + "\n\n" + fr_code + "\n\n" + text[insert_pos:]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as f:
    f.write(text)

print("Injected stringsZh and stringsFr successfully into AppLocalization.kt")
