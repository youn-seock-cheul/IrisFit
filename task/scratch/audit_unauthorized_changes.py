import os
import subprocess
import hashlib
import time

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
backup_dir = os.path.join(root_dir, "task", "scratch", "working_tree_backup_20261206")

print("=== 1. CURRENT GIT HEAD ===")
res_head = subprocess.run(["git", "rev-parse", "HEAD"], capture_output=True, text=True, cwd=root_dir)
print(res_head.stdout.strip())
res_log = subprocess.run(["git", "log", "-1", "--oneline"], capture_output=True, text=True, cwd=root_dir)
print(res_log.stdout.strip())

print("\n=== 2. GIT STATUS SHORT ===")
res_status = subprocess.run(["git", "status", "--short"], capture_output=True, text=True, cwd=root_dir)
print(res_status.stdout)

print("\n=== 3. GIT DIFF NAME-STATUS ===")
res_name_status = subprocess.run(["git", "--no-pager", "diff", "--name-status", "HEAD"], capture_output=True, text=True, cwd=root_dir)
print(res_name_status.stdout)

def get_hash(p):
    if not os.path.exists(p):
        return "N/A"
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

files_to_check = [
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
    "app/src/test/java/com/example/myapplication/EyeBatterySnapshotStoreTest.kt",
    "app/src/main/java/com/example/myapplication/ai/GeminiNanoCoachManager.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationEn.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationEs.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationFr.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationJa.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationKo.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationZh.kt"
]

print("\n=== 4. UNAUTHORIZED CHANGED FILES DETAILS ===")
for rel in files_to_check:
    curr_p = os.path.join(root_dir, rel.replace("/", os.sep))
    back_p = os.path.join(backup_dir, rel.replace("/", os.sep))

    if os.path.exists(curr_p):
        stat = os.stat(curr_p)
        c_mtime = time.strftime("%Y-%m-%d %H:%M:%S KST", time.localtime(stat.st_mtime))
        c_hash = get_hash(curr_p)
        b_hash = get_hash(back_p)
        print(f"File: {rel}")
        print(f"  Created/Modified: {c_mtime}")
        print(f"  Current SHA-256 : {c_hash}")
        print(f"  Backup SHA-256  : {b_hash}")
        if b_hash != "N/A" and c_hash != b_hash:
            print("  STATUS          : MODIFIED")
        elif b_hash == "N/A":
            print("  STATUS          : NEW (UNTRACKED)")
        else:
            print("  STATUS          : UNCHANGED FROM BACKUP")
