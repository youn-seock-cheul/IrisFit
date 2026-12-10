import os
import hashlib
import zipfile

apk_path = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA\app\build\outputs\apk\release\app-release.apk"
aab_path = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA\app\build\outputs\bundle\release\app-release.aab"

def get_info(path):
    if not os.path.exists(path):
        return "File not found"
    size = os.path.getsize(path)
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return size, h.hexdigest()

apk_size, apk_hash = get_info(apk_path)
aab_size, aab_hash = get_info(aab_path)

print(f"APK Path: {apk_path}")
print(f"APK Size: {apk_size} bytes ({apk_size / (1024*1024):.2f} MB)")
print(f"APK SHA-256: {apk_hash}")
print("-" * 60)
print(f"AAB Path: {aab_path}")
print(f"AAB Size: {aab_size} bytes ({aab_size / (1024*1024):.2f} MB)")
print(f"AAB SHA-256: {aab_hash}")

# Check signing entries in APK / AAB (META-INF)
def check_signing(path):
    with zipfile.ZipFile(path, 'r') as z:
        meta_files = [f for f in z.namelist() if f.startswith("META-INF/")]
        return meta_files

print("\nAPK META-INF Signature Entries:")
for f in check_signing(apk_path):
    print(f"  {f}")

print("\nAAB META-INF Signature Entries:")
for f in check_signing(aab_path):
    print(f"  {f}")
