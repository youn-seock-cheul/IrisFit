import os
import zipfile

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
mapping_path = os.path.join(root_dir, "app", "build", "outputs", "mapping", "release", "mapping.txt")

print("=== 1. R8 MAPPING FILE CHECK ===")
if os.path.exists(mapping_path):
    print("mapping.txt exists. Size:", os.path.getsize(mapping_path), "bytes")
    with open(mapping_path, "r", encoding="utf-8", errors="ignore") as f:
        content = f.read()
        print("TrainingSetupCard in mapping.txt:", "TrainingSetupCard" in content)
        print("SmoothPursuitGameScreen in mapping.txt:", "SmoothPursuitGameScreen" in content)
        print("EyeBatteryEngine in mapping.txt:", "EyeBatteryEngine" in content)
else:
    print("mapping.txt NOT FOUND (R8 obfuscation not generated or not enabled)")

print("\n=== 2. UNIQUE UI STRINGS IN DEX ===")
if os.path.exists(apk_path):
    with zipfile.ZipFile(apk_path, 'r') as z:
        dex_data = z.read("classes.dex")
        unique_strings = [
            ("TrainingSetupCard header string", "훈련 모드 선택 (20초)".encode("utf-8")),
            ("A-Option Wellness Reference Card title", "wellness_reference_title".encode("utf-8")),
            ("EyeBatteryEngine REST_RECOVERY_PERCENT", "REST_RECOVERY_PERCENT".encode("utf-8")),
            ("EyeBatterySnapshotStore PREFERENCES", "eye_battery_measurement_v1".encode("utf-8"))
        ]
        for name, s in unique_strings:
            print(f"String '{name}' ({s.decode('utf-8', errors='ignore')}) in classes.dex: {s in dex_data}")
