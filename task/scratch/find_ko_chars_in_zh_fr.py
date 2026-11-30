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

zh = get_map("stringsZh")
fr = get_map("stringsFr")

ko_regex = re.compile(r'[\uAC00-\uD7A3]')

for lang, m in [('zh', zh), ('fr', fr)]:
    for k, v in m.items():
        if ko_regex.search(v):
            print(f"Korean char in {lang}:{k} -> '{v}'")

print("Korean char check done.")
