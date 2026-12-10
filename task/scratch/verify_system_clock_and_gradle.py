import os
import hashlib
import time
import subprocess
import zipfile

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
aab_path = os.path.join(root_dir, "app", "build", "outputs", "bundle", "release", "app-release.aab")

print("=== 1. SYSTEM CLOCK & TIMEZONE INSPECTION ===")
local_time = time.strftime("%Y-%m-%d %H:%M:%S %Z", time.localtime())
utc_time = time.strftime("%Y-%m-%d %H:%M:%S UTC", time.gmtime())
timezone_offset = time.timezone if (time.localtime().tm_isdst == 0) else time.altzone
tz_hours = -timezone_offset / 3600

print(f"Developer PC Local Time: {local_time}")
print(f"Developer PC UTC Time  : {utc_time}")
print(f"Timezone Offset        : UTC{'+' if tz_hours >= 0 else ''}{tz_hours:.1f} hours (KST = UTC+9)")

print("\n=== 2. ARTIFACT FILE MODIFICATION TIMESTAMPS & HASHES ===")
def inspect_file(path, name):
    if not os.path.exists(path):
        return f"{name}: FILE NOT FOUND"
    stat = os.stat(path)
    mtime_local = time.strftime("%Y-%m-%d %H:%M:%S KST", time.localtime(stat.st_mtime))
    mtime_utc = time.strftime("%Y-%m-%d %H:%M:%S UTC", time.gmtime(stat.st_mtime))

    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return {
        "file": name,
        "path": path,
        "size_bytes": stat.st_size,
        "mtime_local_kst": mtime_local,
        "mtime_utc": mtime_utc,
        "sha256": h.hexdigest()
    }

print("APK:", inspect_file(apk_path, "app-release.apk"))
print("AAB:", inspect_file(aab_path, "app-release.aab"))

print("\n=== 3. DEX BYTECODE CONTENT VERIFICATION ===")
if os.path.exists(apk_path):
    with zipfile.ZipFile(apk_path, 'r') as z:
        dex_data = z.read("classes.dex")
        unique_strings = [
            ("TrainingSetupCard header string", "훈련 모드 선택 (20초)".encode("utf-8")),
            ("A-Option Wellness Reference Card title", "wellness_reference_title".encode("utf-8")),
            ("EyeBatterySnapshotStore PREFERENCES", "eye_battery_measurement_v1".encode("utf-8"))
        ]
        for name, s in unique_strings:
            print(f"String '{name}' ({s.decode('utf-8', errors='ignore')}) in classes.dex: {s in dex_data}")
