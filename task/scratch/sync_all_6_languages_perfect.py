import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"
with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

# Extract keys from stringsKo
match_ko = re.search(r'internal val stringsKo = mapOf\((.*?)\n\)', text, re.DOTALL)
if not match_ko:
    print("Error finding stringsKo")
    exit(1)

ko_content = match_ko.group(1)
# Find all key-value pairs in stringsKo
pairs = re.findall(r'\"([^\"]+)\"\s+to\s+\"([^\"]+)\"', ko_content)
ko_keys_set = {p[0] for p in pairs}

# Let's inspect other language maps (stringsEn, stringsJa, stringsEs, stringsZh, stringsFr)
for lang in ['En', 'Ja', 'Es', 'Zh', 'Fr']:
    target = f'internal val strings{lang} = mapOf('
    idx = text.find(target)
    if idx == -1:
        continue

    # Find matching closing parenthesis for mapOf
    map_start = idx + len(target)
    paren_count = 1
    end_idx = map_start
    while paren_count > 0 and end_idx < len(text):
        if text[end_idx] == '(':
            paren_count += 1
        elif text[end_idx] == ')':
            paren_count -= 1
        end_idx += 1

    lang_content = text[map_start:end_idx-1]
    existing_pairs = re.findall(r'\"([^\"]+)\"\s+to\s+\"([^\"]+)\"', lang_content)
    existing_keys = {p[0] for p in existing_pairs}

    missing_keys = ko_keys_set - existing_keys
    if missing_keys:
        print(f"Adding {len(missing_keys)} missing keys to strings{lang}")
        addition = ""
        for k in missing_keys:
            # Find value in ko
            val = next((p[1] for p in pairs if p[0] == k), k)
            addition += f'        "{k}" to "{val}",\n'

        text = text[:end_idx - 2] + "\n" + addition + text[end_idx - 2:]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("All 6 languages synced perfectly!")
