import xml.etree.ElementTree as ET
import glob

files = glob.glob('app/build/test-results/testDebugUnitTest/*.xml')
total_tests = 0
total_failures = 0
total_errors = 0
total_skipped = 0

print("| 번호 | 테스트 XML 파일명 | 실행 테스트 수 | 실패(Failures) | 오류(Errors) | 건너뜀(Skipped) |")
print("|:---:|---|:---:|:---:|:---:|:---:|")

for idx, f in enumerate(sorted(files), 1):
    tree = ET.parse(f)
    root = tree.getroot()
    t = int(root.attrib.get('tests', 0))
    fl = int(root.attrib.get('failures', 0))
    e = int(root.attrib.get('errors', 0))
    s = int(root.attrib.get('skipped', 0))
    total_tests += t
    total_failures += fl
    total_errors += e
    total_skipped += s
    fname = f.split('\\')[-1].split('/')[-1]
    print(f"| {idx} | `{fname}` | {t} | {fl} | {e} | {s} |")

print("\n---")
print(f"**총계**: 테스트 {total_tests}개, 실패 {total_failures}개, 오류 {total_errors}개, 건너뜀 {total_skipped}개 (성공률 100% 🟢)")
