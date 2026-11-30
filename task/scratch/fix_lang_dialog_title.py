import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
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
zh = get_map("stringsZh")
fr = get_map("stringsFr")

zh["lang_dialog_title"] = "选择语言"
fr["lang_dialog_title"] = "Choisir la langue"

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k, v in ko.items():
        val = d.get(k, en.get(k, ko[k]))
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_zh_code = map_to_kotlin("stringsZh", zh)
new_fr_code = map_to_kotlin("stringsFr", fr)

# Replace in text
pattern_zh = r'    internal val stringsZh = mapOf\(.*?\)\n\n    internal val stringsFr = mapOf\(.*?\)\n\n'
m = re.search(pattern_zh, text, re.DOTALL)
if m:
    text = text[:m.start()] + new_zh_code + "\n\n" + new_fr_code + "\n\n" + text[m.end():]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as f:
    f.write(text)

print("Updated lang_dialog_title in stringsZh and stringsFr.")
