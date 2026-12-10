import os
import hashlib

root_dir = r"C:\Users\youns\AndroidStudioProjects/IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

def get_hash(p):
    if not os.path.exists(p):
        return "FILE NOT FOUND"
    size = os.path.getsize(p)
    h = hashlib.sha256()
    with open(p, 'rb') as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return f"Size: {size / (1024*1024):.2f} MB ({size} bytes) | SHA-256: {h.hexdigest()}"

print(f"APK: {get_hash(apk_path)}")
print(f"AAB: {get_hash(aab_path)}")
