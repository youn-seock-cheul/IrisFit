import os
import xml.etree.ElementTree as ET
import glob

test_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA\app\build\test-results\testDebugUnitTest"
xml_files = glob.glob(os.path.join(test_dir, "*.xml"))

total_tests = 0
total_failures = 0
total_errors = 0
total_skipped = 0

class_summary = []

for xml_file in sorted(xml_files):
    try:
        tree = ET.parse(xml_file)
        root = tree.getroot()

        name = root.attrib.get("name", os.path.basename(xml_file))
        tests = int(root.attrib.get("tests", 0))
        failures = int(root.attrib.get("failures", 0))
        errors = int(root.attrib.get("errors", 0))
        skipped = int(root.attrib.get("skipped", 0))

        total_tests += tests
        total_failures += failures
        total_errors += errors
        total_skipped += skipped

        testcases = root.findall("testcase")
        tc_names = [tc.attrib.get("name") for tc in testcases]

        short_class = name.split(".")[-1]
        class_summary.append((short_class, name, tests, failures, errors, skipped, tc_names))
    except Exception as e:
        print(f"Error parsing {xml_file}: {e}")

print("==========================================================================================")
print(f"{'Class Name':<40} | {'Tests':<6} | {'Fail':<5} | {'Error':<6} | {'Skip':<5}")
print("==========================================================================================")

for short_class, full_name, tests, failures, errors, skipped, tc_names in class_summary:
    print(f"{short_class:<40} | {tests:<6} | {failures:<5} | {errors:<6} | {skipped:<5}")

print("==========================================================================================")
print(f"TOTAL: {len(class_summary)} XML Suites | Tests: {total_tests} | Failures: {total_failures} | Errors: {total_errors} | Skipped: {total_skipped}")
print("==========================================================================================")

print("\n--- DETAILED TESTCASE NAMES ---")
for short_class, full_name, tests, failures, errors, skipped, tc_names in class_summary:
    print(f"\n[{short_class}] ({tests} tests):")
    for tcn in tc_names:
        print(f"  - {tcn}")
