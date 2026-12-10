import os
import hashlib
import time
import zipfile

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

print("=== 1. CURRENT SYSTEM TIME & TIMEZONE ===")
print("Local System Time:", time.strftime("%Y-%m-%d %H:%M:%S %Z", time.localtime()))
print("UTC System Time  :", time.strftime("%Y-%m-%d %H:%M:%S UTC", time.gmtime()))

def inspect_file(path, name):
    if not os.path.exists(path):
        return f"{name}: FILE NOT FOUND"

    stat = os.stat(path)
    mtime_str = time.strftime("%Y-%m-%d %H:%M:%S %Z", time.localtime(stat.st_mtime))

    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)

    return {
        "file": name,
        "path": path,
        "size_bytes": stat.st_size,
        "size_mb": f"{stat.st_size / (1024*1024):.2f} MB",
        "mtime_raw": stat.st_mtime,
        "mtime_formatted": mtime_str,
        "sha256": h.hexdigest()
    }

print("\n=== 2. RELEASE ARTIFACT FILE INSPECTION ===")
apk_info = inspect_file(apk_path, "APK")
aab_info = inspect_file(aab_path, "AAB")

print("APK Info:", apk_info)
print("AAB Info:", aab_info)

print("\n=== 3. APK CONTENT DEX / CLASS VERIFICATION ===")
if os.path.exists(apk_path):
    with zipfile.ZipFile(apk_path, 'r') as z:
        namelist = z.namelist()
        dex_files = [n for n in namelist if n.endswith('.dex')]
        print(f"DEX files in APK ({len(dex_files)}):", dex_files)

        # Check if AndroidManifest.xml is present
        print("AndroidManifest.xml in APK:", "AndroidManifest.xml" in namelist)
