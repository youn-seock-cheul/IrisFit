import re
from pairs import ko_pairs, en_dict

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
ja = get_map("stringsJa")
es = get_map("stringsEs")
zh = get_map("stringsZh")
fr = get_map("stringsFr")

fmt = re.compile(r'%[ds]|\%\.1f')

for lang, m in [('en', en), ('ja', ja), ('es', es), ('zh', zh), ('fr', fr)]:
    for k, ko_v in ko.items():
        if k not in m:
            print(f"Missing key in {lang}: {k}")
            continue
        ko_fmts = fmt.findall(ko_v)
        m_fmts = fmt.findall(m[k])
        if ko_fmts != m_fmts:
            print(f"Mismatch in {lang}:{k}: KO {ko_fmts} vs {lang} {m_fmts} | KO '{ko_v}' vs '{m[k]}'")

print("Check finished.")
