import os
import hashlib
import time
import subprocess

root_dir = r"C:\Users\youns\AndroidStudioProjects/IrisFit_LabA"
backup_dir = os.path.join(root_dir, "task", "scratch", "working_tree_backup_20261206")

files = [
    ("EyeBatteryEngine.kt", "app/src/production/kotlin/com/example/myapplication/session/EyeBatteryEngine.kt"),
    ("EyeBatterySnapshotStore.kt", "app/src/production/kotlin/com/example/myapplication/session/EyeBatterySnapshotStore.kt"),
    ("GuidedSessionViewModel.kt", "app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt"),
    ("WellnessHome.kt", "app/src/production/kotlin/com/example/myapplication/ui/WellnessHome.kt"),
    ("TrainingSetupCard.kt", "app/src/production/kotlin/com/example/myapplication/ui/TrainingSetupCard.kt"),
    ("SmoothPursuitGameScreen.kt", "app/src/production/kotlin/com/example/myapplication/ui/SmoothPursuitGameScreen.kt"),
    ("CheerCard1Snowman.kt", "app/src/production/kotlin/com/example/myapplication/ui/CheerCard1Snowman.kt"),
    ("IrisBuddyFloatingView.kt", "app/src/production/kotlin/com/example/myapplication/ui/IrisBuddyFloatingView.kt"),
    ("AndroidManifest.xml", "app/src/main/AndroidManifest.xml"),
    ("SettingsTab.kt", "app/src/production/kotlin/com/example/myapplication/ui/SettingsTab.kt"),
    ("EyeBatterySnapshotStoreTest.kt", "app/src/test/java/com/example/myapplication/EyeBatterySnapshotStoreTest.kt")
]

def get_hash(p):
    if not os.path.exists(p):
        return "N/A (NEW FILE - NO PREVIOUS BACKUP)"
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

print("=== 1. GIT DIFF SUMMARY ===")
for base, rel in files:
    full_p = os.path.join(root_dir, rel.replace("/", os.sep))
    res = subprocess.run(["git", "diff", "--stat", "HEAD", "--", full_p], capture_output=True, text=True, cwd=root_dir)
    diff_stat = res.stdout.strip() if res.stdout.strip() else "(Untracked or Unchanged in git)"
    print(f"File: {base}\n  Git Stat: {diff_stat}")

print("\n=== 2. FULL 64-CHARACTER SHA-256 TABLE ===")
for base, rel in files:
    curr_p = os.path.join(root_dir, rel.replace("/", os.sep))
    back_p = os.path.join(backup_dir, rel.replace("/", os.sep))

    c_size = os.path.getsize(curr_p) if os.path.exists(curr_p) else 0
    c_mtime = time.strftime("%Y-%m-%d %H:%M:%S KST", time.localtime(os.path.getmtime(curr_p))) if os.path.exists(curr_p) else "N/A"
    c_hash = get_hash(curr_p)
    b_hash = get_hash(back_p)

    print(f"File: {base} ({rel})")
    print(f"  Size   : {c_size} bytes | Modified: {c_mtime}")
    print(f"  Current: {c_hash}")
    print(f"  Backup : {b_hash}\n")
