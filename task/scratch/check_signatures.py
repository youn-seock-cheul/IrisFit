import os
import subprocess
import glob

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

sdk_dir = r"C:\Users\youns\AppData\Local\Android\Sdk\build-tools"
apksigner_files = glob.glob(os.path.join(sdk_dir, "*", "apksigner.bat"))

print("=== 1. APK SIGNATURE VERIFICATION (apksigner) ===")
if apksigner_files and os.path.exists(apk_path):
    cmd = [apksigner_files[0], "verify", "--verbose", apk_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    print("apksigner output:\n", res.stdout[:500])
else:
    print("apksigner or apk not found")

print("\n=== 2. AAB UPLOAD KEY SIGNATURE VERIFICATION (jarsigner) ===")
java_home = os.environ.get("JAVA_HOME", r"C:\Program Files\Android\Android Studio\jbr")
jarsigner = os.path.join(java_home, "bin", "jarsigner.exe")
if not os.path.exists(jarsigner):
    jarsigner = "jarsigner"

if os.path.exists(aab_path):
    cmd = [jarsigner, "-verify", "-verbose:summary", aab_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    print("jarsigner output:\n", res.stdout[:500])
else:
    print("aab not found")
