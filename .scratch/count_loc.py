import re
files = ['AppLocalizationKo.kt', 'AppLocalizationEn.kt', 'AppLocalizationJa.kt', 'AppLocalizationEs.kt', 'AppLocalizationZh.kt', 'AppLocalizationFr.kt']
base = 'app/src/production/kotlin/com/example/myapplication/session/'
for f in files:
    content = open(base + f, encoding='utf-8').read()
    keys = re.findall(r'"([a-zA-Z0-9_]+)"\s+to\s+', content)
    print(f"{f}: {len(keys)} keys")
