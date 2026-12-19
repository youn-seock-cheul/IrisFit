import subprocess
import hashlib
import os

out = subprocess.check_output(['git', 'status', '--porcelain=v1', '-uall']).decode('utf-8')
lines = out.strip().split('\n')

untracked = [line[3:].strip() for line in lines if line.startswith('??')]

print(f"Total untracked files: {len(untracked)}")
print("| 번호 | Untracked 파일 상대 경로 | SHA-256 해시값 |")
print("|:---:|---|---|")
for idx, f in enumerate(untracked, 1):
    if os.path.isfile(f):
        h = hashlib.sha256(open(f, 'rb').read()).hexdigest()
        print(f"| {idx} | `{f}` | `{h}` |")
    else:
        print(f"| {idx} | `{f}` | `(Directory)` |")
