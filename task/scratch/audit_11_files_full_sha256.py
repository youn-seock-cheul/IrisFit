import os
import hashlib
import time

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
backup_dir = os.path.join(root_dir, "task", "scratch", "working_tree_backup_20261206")

files = [
    "app/src/production/kotlin/com/example/myapplication/session/EyeBatteryEngine.kt",
    "app/src/production/kotlin/com/example/myapplication/session/EyeBatterySnapshotStore.kt",
    "app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/WellnessHome.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/TrainingSetupCard.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/SmoothPursuitGameScreen.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/CheerCard1Snowman.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/IrisBuddyFloatingView.kt",
    "app/src/main/AndroidManifest.xml",
    "app/src/production/kotlin/com/example/myapplication/ui/SettingsTab.kt",
    "app/src/test/java/com/example/myapplication/EyeBatterySnapshotStoreTest.kt"
]

def get_hash(p):
    if not os.path.exists(p):
        return "N/A (NEW FILE)"
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

print("========================================================================================================================")
print(f"{'Relative File Path':<50} | {'Current Size':<8} | {'Current Full SHA-256 (64 hex digits)':<64}")
print("========================================================================================================================")

for rel in files:
    curr_p = os.path.join(root_dir, rel.replace("/", os.sep))
    back_p = os.path.join(backup_dir, rel.replace("/", os.sep))

    c_size = os.path.getsize(curr_p) if os.path.exists(curr_p) else 0
    c_mtime = time.ctime(os.path.getmtime(curr_p)) if os.path.exists(curr_p) else "N/A"
    c_hash = get_hash(curr_p)
    b_hash = get_hash(back_p)

    print(f"Path: {rel}")
    print(f"  Size   : {c_size} bytes | Modified: {c_mtime}")
    print(f"  Current: {c_hash}")
    print(f"  Backup : {b_hash}\n")
