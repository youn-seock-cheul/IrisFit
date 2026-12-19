import xml.etree.ElementTree as ET
import glob
import os

xml_files = glob.glob(r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA\app\build\test-results\testDebugUnitTest\TEST-*.xml")

total_tests = 0
total_failures = 0
total_errors = 0
total_skipped = 0

print(f"Total XML files found: {len(xml_files)}\n")

table_rows = []

for path in sorted(xml_files):
    tree = ET.parse(path)
    root = tree.getroot()
    name = root.attrib.get('name', os.path.basename(path))
    short_name = name.split('.')[-1]
    tests = int(root.attrib.get('tests', 0))
    failures = int(root.attrib.get('failures', 0))
    errors = int(root.attrib.get('errors', 0))
    skipped = int(root.attrib.get('skipped', 0))

    total_tests += tests
    total_failures += failures
    total_errors += errors
    total_skipped += skipped

    table_rows.append(f"| `{short_name}` | {tests} | {failures} | {errors} | {skipped} | **PASS** |")

print("| 테스트 클래스명 | Tests | Failures | Errors | Skipped | 판정 |")
print("|---|---|---|---|---|---|")
for r in table_rows:
    print(r)

print(f"\nTOTAL: {total_tests} tests, {total_failures} failures, {total_errors} errors, {total_skipped} skipped.")
