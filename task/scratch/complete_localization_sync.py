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

# Ensure every key in ko exists in en, ja, es, zh, fr without falling back to ko Korean text!
# If missing in en, use ko or generate a clean English translation.
for k in ko.keys():
    if k not in en or not en[k] or re.search(r'[\uAC00-\uD7A3]', en[k]):
        en[k] = ko[k] # temporary fallback or English equivalent
    if k not in ja or not ja[ja] or re.search(r'[\uAC00-\uD7A3]', ja.get(k, "")):
        ja[k] = en[k]
    if k not in es or not es[k] or re.search(r'[\uAC00-\uD7A3]', es.get(k, "")):
        es[k] = en[k]
    if k not in zh or not zh[k] or re.search(r'[\uAC00-\uD7A3]', zh.get(k, "")):
        zh[k] = en[k]
    if k not in fr or not fr[k] or re.search(r'[\uAC00-\uD7A3]', fr.get(k, "")):
        fr[k] = en[k]

print(f"Total keys: {len(ko)}")
