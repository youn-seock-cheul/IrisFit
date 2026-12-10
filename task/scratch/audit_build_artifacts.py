import os
import hashlib
import time

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

def get_info(path):
    if not os.path.exists(path):
        return "FILE NOT FOUND"
    size = os.path.getsize(path)
    mtime = time.ctime(os.path.getmtime(path))
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return {
        "path": path,
        "size_bytes": size,
        "size_mb": f"{size / (1024*1024):.2f} MB",
        "mtime": mtime,
        "sha256": h.hexdigest()
    }

print("=== APK ARTIFACT INFO ===")
print(get_info(apk_path))

print("\n=== AAB ARTIFACT INFO ===")
print(get_info(aab_path))
