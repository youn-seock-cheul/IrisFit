import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        # try single newline or end of file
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

print(f"Ko: {len(ko)}, En: {len(en)}, Ja: {len(ja)}, Es: {len(es)}, Zh: {len(zh)}, Fr: {len(fr)}")

for name, d in [("En", en), ("Ja", ja), ("Es", es), ("Zh", zh), ("Fr", fr)]:
    identical_count = sum(1 for k, v in d.items() if k in ko and v == ko[k])
    print(f"[{name}] identical to Ko: {identical_count} / {len(ko)}")
