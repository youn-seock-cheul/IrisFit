import re
import glob

unit_files = glob.glob('app/src/test/**/*.kt', recursive=True) + glob.glob('app/src/test/**/*.java', recursive=True)
unit_total = 0

print("--- Unit Test Files (app/src/test) ---")
for f in sorted(unit_files):
    content = open(f, 'r', encoding='utf-8', errors='ignore').read()
    count = len(re.findall(r'@Test', content))
    unit_total += count
    fname = f.replace('\\', '/')
    print(f"{fname}: {count} @Test methods")

print(f"\nTotal Unit Test @Test annotations in source: {unit_total}")

android_files = glob.glob('app/src/androidTest/**/*.kt', recursive=True) + glob.glob('app/src/androidTest/**/*.java', recursive=True)
android_total = 0

print("\n--- Android Test Files (app/src/androidTest) ---")
for f in sorted(android_files):
    content = open(f, 'r', encoding='utf-8', errors='ignore').read()
    count = len(re.findall(r'@Test', content))
    android_total += count
    fname = f.replace('\\', '/')
    print(f"{fname}: {count} @Test methods")

print(f"\nTotal Android Test @Test annotations in source: {android_total}")
