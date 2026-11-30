import re

# Read AppLocalization.kt keys
with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

pattern = r'internal val stringsKo = mapOf\((.*?)\)\n\n'
m = re.search(pattern, text, re.DOTALL)
if not m:
    pattern = r'internal val stringsKo = mapOf\((.*?)\)\n'
    m = re.search(pattern, text, re.DOTALL)

app_keys = set()
if m:
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                app_keys.add(k)

# Read ko_all.txt keys
txt_keys = set()
with open("task/scratch/ko_all.txt", "r", encoding="utf-8") as f:
    for line in f:
        line = line.strip()
        if not line: continue
        # Format seems to be `history_card_title    눈 배터리 타임라인` (tab separated)
        parts = line.split('\t')
        if len(parts) >= 1:
            txt_keys.add(parts[0].strip())

missing_in_app = txt_keys - app_keys
missing_in_txt = app_keys - txt_keys

print(f"Keys in AppLocalization.kt: {len(app_keys)}")
print(f"Keys in ko_all.txt: {len(txt_keys)}")
print(f"Missing in AppLocalization: {len(missing_in_app)} keys")
if len(missing_in_app) > 0:
    for k in sorted(missing_in_app)[:20]:
        print(f"  - {k}")
    if len(missing_in_app) > 20:
        print("  ...")

print(f"Missing in ko_all.txt (Newer keys): {len(missing_in_txt)} keys")
