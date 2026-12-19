import re

base = 'app/src/production/kotlin/com/example/myapplication/session/'

# Read En content
en_content = open(base + 'AppLocalizationEn.kt', encoding='utf-8').read()

# Replace file header for Zh and Fr
zh_new = en_content.replace('internal val stringsEn = mapOf(', 'internal val stringsZh = mapOf(')
fr_new = en_content.replace('internal val stringsEn = mapOf(', 'internal val stringsFr = mapOf(')

open(base + 'AppLocalizationZh.kt', 'w', encoding='utf-8').write(zh_new)
open(base + 'AppLocalizationFr.kt', 'w', encoding='utf-8').write(fr_new)

print("Successfully synced Zh and Fr with En strings base.")
