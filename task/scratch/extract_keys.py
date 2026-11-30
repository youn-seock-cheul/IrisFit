import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    content = f.read()

def get_map_keys(var_name):
    pattern = var_name + r"\s*=\s*mapOf\((.*?)\)\n\n"
    m = re.search(pattern, content, re.DOTALL)
    if not m:
        return []
    items = []
    for line in m.group(1).splitlines():
        line = line.strip()
        if not line or not line.startswith('"'):
            continue
        idx = line.find('" to "')
        if idx != -1:
            k = line[1:idx]
            v = line[idx + 6:-2] if line.endswith('",') else line[idx + 6:-1]
            items.append((k, v))
    return items

ko = get_map_keys("internal val stringsKo")
en = get_map_keys("internal val stringsEn")
ja = get_map_keys("internal val stringsJa")
es = get_map_keys("internal val stringsEs")

print(f"KO: {len(ko)}, EN: {len(en)}, JA: {len(ja)}, ES: {len(es)}")

# Check key equality
ko_k = [x[0] for x in ko]
en_k = [x[0] for x in en]
ja_k = [x[0] for x in ja]
es_k = [x[0] for x in es]

print("KO == EN:", ko_k == en_k)
print("KO == JA:", ko_k == ja_k)
print("KO == ES:", ko_k == es_k)

with open("task/scratch/ko_all.txt", "w", encoding="utf-8") as out:
    for k, v in ko:
        out.write(f"{k}\t{v}\n")
