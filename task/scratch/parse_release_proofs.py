import os
import hashlib
import time
import subprocess
import glob
import xml.etree.ElementTree as ET

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

def get_hash(p):
    if not os.path.exists(p):
        return "FILE NOT FOUND"
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

print("=== 1. RELEASE ARTIFACTS SHA-256 & TIMESTAMPS ===")
print("APK Path   :", apk_path)
print("APK Size   :", f"{os.path.getsize(apk_path)/(1024*1024):.2f} MB ({os.path.getsize(apk_path)} bytes)")
print("APK mtime  :", time.strftime("%Y-%m-%d %H:%M:%S KST", time.localtime(os.path.getmtime(apk_path))))
print("APK SHA256 :", get_hash(apk_path))

print("\nAAB Path   :", aab_path)
print("AAB Size   :", f"{os.path.getsize(aab_path)/(1024*1024):.2f} MB ({os.path.getsize(aab_path)} bytes)")
print("AAB mtime  :", time.strftime("%Y-%m-%d %H:%M:%S KST", time.localtime(os.path.getmtime(aab_path))))
print("AAB SHA256 :", get_hash(aab_path))

print("\n=== 2. RELEASE APK MANIFEST DUMP (aapt2) ===")
sdk_dir = r"C:\Users\youns\AppData\Local\Android\Sdk\build-tools"
aapt2_files = glob.glob(os.path.join(sdk_dir, "*", "aapt2.exe"))
if aapt2_files:
    res = subprocess.run([aapt2_files[0], "dump", "badging", apk_path], capture_output=True, text=True)
    perms = [line for line in res.stdout.splitlines() if "uses-permission" in line]
    for p in perms:
        print("  ", p)
    print("Contains REQUEST_IGNORE_BATTERY_OPTIMIZATIONS:", any("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in p for p in perms))
    print("Contains READ_CONTACTS:", any("READ_CONTACTS" in p for p in perms))

print("\n=== 3. 117 JVM UNIT TESTS SUMMARY ===")
test_dir = os.path.join(root_dir, "app", "build", "test-results", "testDebugUnitTest")
xml_files = glob.glob(os.path.join(test_dir, "*.xml"))
total_tests = 0
for xml in xml_files:
    tree = ET.parse(xml)
    root = tree.getroot()
    total_tests += int(root.attrib.get("tests", 0))
print(f"Total XML Suites: {len(xml_files)} | Total Executed Test Cases: {total_tests}")
