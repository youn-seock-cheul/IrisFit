import os
import subprocess

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aapt2_path = r"C:\Users\youns\AppData\Local\Android\Sdk\build-tools\35.0.0\aapt2.exe"

if os.path.exists(aapt2_path) and os.path.exists(apk_path):
    cmd = [aapt2_path, "dump", "badging", apk_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    permissions = [line for line in res.stdout.splitlines() if "uses-permission" in line]
    print("=== RELEASE APK DECLARED PERMISSIONS ===")
    for p in permissions:
        print(p)
    print("Contains READ_CONTACTS:", any("READ_CONTACTS" in p for p in permissions))
else:
    print("aapt2 or apk not found")
