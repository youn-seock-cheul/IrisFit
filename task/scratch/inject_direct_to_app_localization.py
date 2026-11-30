import subprocess
import re

# 1. Checkout pristine base from 3efee13
subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        pattern2 = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n'
        m = re.search(pattern2, text, re.DOTALL)
    if not m:
        return {}
    res = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                if v.endswith('",'):
                    v = v[:-2]
                elif v.endswith('"'):
                    v = v[:-1]
                res[k] = v
    return res

ko = get_map("stringsKo")
en = get_map("stringsEn")
ja = get_map("stringsJa")
es = get_map("stringsEs")

# Import all extra keys from AdditionalLocalization.kt if it exists
try:
    with open("app/src/production/kotlin/com/example/myapplication/session/AdditionalLocalization.kt", "r", encoding="utf-8") as af:
        add_text = af.read()
    # parse map entries from AdditionalLocalization
    for m in re.finditer(r'"(.*?)"\s+to\s+"(.*?)"', add_text):
        k, v = m.group(1), m.group(2)
        ko[k] = v
        en[k] = v
        ja[k] = v
        es[k] = v
except Exception as e:
    print("Could not read AdditionalLocalization.kt:", e)

zh = dict(en)
fr = dict(en)

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d.get(k, ko[k])
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_ko = map_to_kotlin("stringsKo", ko)
new_en = map_to_kotlin("stringsEn", en)
new_ja = map_to_kotlin("stringsJa", ja)
new_es = map_to_kotlin("stringsEs", es)
new_zh = map_to_kotlin("stringsZh", zh)
new_fr = map_to_kotlin("stringsFr", fr)

body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

# Update get() with self-healing fallback
self_healing_get = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            else -> stringsKo[key]
        }
        return translated ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }"""

methods = re.sub(r'    fun get\(langCode: String, key: String\): String \{.*?\    \}', self_healing_get, methods, flags=re.DOTALL)

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Successfully injected all keys directly into AppLocalization.kt maps!")
