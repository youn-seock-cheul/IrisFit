import re

# Read AppLocalization.kt
with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# Get keys from stringsKo
pattern = r'internal val stringsKo\s*=\s*mapOf\((.*?)\)\n\n    internal val stringsEn'
m = re.search(pattern, text, re.DOTALL)
ko_lines = m.group(1).strip().splitlines()

# Extract (key, value) pairs
ko_pairs = []
for line in ko_lines:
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
            ko_pairs.append((k, v))

print(f"Extracted {len(ko_pairs)} keys from stringsKo")

# Get stringsEn pairs as reference
pattern_en = r'internal val stringsEn\s*=\s*mapOf\((.*?)\)\n\n    internal val stringsJa'
m_en = re.search(pattern_en, text, re.DOTALL)
en_lines = m_en.group(1).strip().splitlines()
en_dict = {}
for line in en_lines:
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
            en_dict[k] = v

print(f"Extracted {len(en_dict)} keys from stringsEn")

# Write out python dictionary map generator
with open("task/scratch/pairs.py", "w", encoding="utf-8") as out:
    out.write("ko_pairs = " + repr(ko_pairs) + "\n")
    out.write("en_dict = " + repr(en_dict) + "\n")
