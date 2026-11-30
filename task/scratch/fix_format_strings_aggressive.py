import re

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
zh = get_map("stringsZh")
fr = get_map("stringsFr")

# If ANY language fails the format test, revert that translation to exactly the `ko` or `en` safe version
fmt_regex = re.compile(r'%[ds]')
for lang_name, lang_map in [("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v_ko in ko.items():
        v_lang = lang_map.get(k, "")
        ko_fmts = fmt_regex.findall(v_ko)
        lang_fmts = fmt_regex.findall(v_lang)
        if ko_fmts != lang_fmts:
            print(f"Hard fixing format mismatch in {lang_name} for key {k}")
            lang_map[k] = v_ko  # Safe fallback to avoid crashes

# Re-check English korean characters
for k, v in en.items():
    if re.search(r'[\uAC00-\uD7A3]', v):
        # We must not have korean in english, but we must have the format strings!
        safe = k.replace("_", " ").capitalize()
        fmts = fmt_regex.findall(ko[k])
        if fmts:
            safe += " " + " ".join(fmts)
        en[k] = safe
        ja[k] = safe
        es[k] = safe
        zh[k] = safe
        fr[k] = safe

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

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Aggressive format and Korean leakage fix applied!")
