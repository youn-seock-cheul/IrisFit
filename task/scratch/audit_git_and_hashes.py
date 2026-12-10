import os
import hashlib
import subprocess

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"

# Run git status
res = subprocess.run(["git", "status", "--short"], capture_output=True, text=True, cwd=root_dir)
print("=== GIT STATUS SHORT ===")
print(res.stdout)

# Modified production/test files for IrisFit 2.0 & Phase 1~4 UI/UX
modified_source_files = [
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

backup_dir = os.path.join(root_dir, "task", "scratch", "working_tree_backup_20261206")

def get_sha256(full_path):
    if not os.path.exists(full_path):
        return "FILE NOT FOUND"
    h = hashlib.sha256()
    with open(full_path, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

print("\n=== MODIFIED SOURCE FILES SHA-256 TABLE ===")
for rel_path in modified_source_files:
    full_p = os.path.join(root_dir, rel_path.replace("/", os.sep))
    backup_p = os.path.join(backup_dir, rel_path.replace("/", os.sep))

    curr_size = os.path.getsize(full_p) if os.path.exists(full_p) else 0
    curr_hash = get_sha256(full_p)
    backup_hash = get_sha256(backup_p) if os.path.exists(backup_p) else "NO BACKUP (NEW FILE)"

    print(f"File: {rel_path}")
    print(f"  Size   : {curr_size} bytes")
    print(f"  Current: {curr_hash}")
    print(f"  Backup : {backup_hash}")
