import re
import glob
import os

files = glob.glob('app/src/**/*.kt', recursive=True) + glob.glob('app/src/**/*.java', recursive=True)

print("| 번호 | 실제 소스 파일 경로 | 라인 번호 | 소스 코드 내 `getSharedPreferences` 호출 원문 | 추출된 SP 이름 (`PREF_NAME`) |")
print("|:---:|---|---|---|---|")

idx = 1
for f in sorted(files):
    if 'build' in f or 'scratch' in f:
        continue
    content = open(f, 'r', encoding='utf-8', errors='ignore').readlines()
    for l_num, line in enumerate(content, 1):
        if 'getSharedPreferences' in line and not line.strip().startswith('//') and not line.strip().startswith('*'):
            rel_path = f.replace('\\', '/')
            clean_line = line.strip()
            print(f"| {idx} | `{rel_path}` | {l_num}행 | `{clean_line}` | ")
            idx += 1
