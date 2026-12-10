import os
import subprocess
import glob

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

java_home = os.environ.get("JAVA_HOME", r"C:\Program Files\Android\Android Studio\jbr")
keytool = os.path.join(java_home, "bin", "keytool.exe")

print("=== 1. APK CERTIFICATE FINGERPRINT ===")
if os.path.exists(apk_path):
    res = subprocess.run([keytool, "-printcert", "-jarfile", apk_path], capture_output=True, text=True)
    print(res.stdout[:600])

print("=== 2. AAB CERTIFICATE FINGERPRINT ===")
if os.path.exists(aab_path):
    res = subprocess.run([keytool, "-printcert", "-jarfile", aab_path], capture_output=True, text=True)
    print(res.stdout[:600])
