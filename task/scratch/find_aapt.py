import os
import glob

sdk_dir = r"C:\Users\youns\AppData\Local\Android\Sdk\build-tools"
aapt2_files = glob.glob(os.path.join(sdk_dir, "*", "aapt2.exe"))
print("Found aapt2 executables:", aapt2_files)

if aapt2_files:
    aapt2 = aapt2_files[0]
    apk_path = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA\app\build\outputs\apk\release\app-release.apk"
    import subprocess
    res = subprocess.run([aapt2, "dump", "badging", apk_path], capture_output=True, text=True)
    permissions = [line for line in res.stdout.splitlines() if "uses-permission" in line]
    print("\n=== RELEASE APK DECLARED PERMISSIONS ===")
    for p in permissions:
        print(p)
    print("Contains READ_CONTACTS:", any("READ_CONTACTS" in p for p in permissions))
