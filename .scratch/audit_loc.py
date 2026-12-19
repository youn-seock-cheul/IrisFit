import re

files = {
    'Ko': 'AppLocalizationKo.kt',
    'En': 'AppLocalizationEn.kt',
    'Ja': 'AppLocalizationJa.kt',
    'Es': 'AppLocalizationEs.kt',
    'Zh': 'AppLocalizationZh.kt',
    'Fr': 'AppLocalizationFr.kt'
}

base = 'app/src/production/kotlin/com/example/myapplication/session/'

def has_korean(text):
    return any(ord('가') <= ord(c) <= ord('힣') for c in text)

for lang, filename in files.items():
    filepath = base + filename
    content = open(filepath, encoding='utf-8').read()
    # Extract map entries: "key" to "value"
    matches = re.findall(r'\"([a-zA-Z0-9_]+)\"\s+to\s+\"([^\"]*)\"', content)
    print(f"--- {lang} ({len(matches)} keys) ---")
    identity_count = 0
    korean_count = 0
    for k, v in matches:
        if v == k:
            identity_count += 1
            print(f"  [Identity] {k} -> {v}")
        if lang != 'Ko' and has_korean(v):
            korean_count += 1
            print(f"  [Korean Placeholder] {k} -> {v}")
    print(f"  Summary: Identity={identity_count}, KoreanPlaceholder={korean_count}\n")
