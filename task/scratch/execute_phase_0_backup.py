import os
import shutil
import hashlib

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
backup_dir = os.path.join(root_dir, "task", "scratch", "working_tree_backup_20261206")

modified_files = [
    ".idea/deploymentTargetSelector.xml",
    "Walkthrough.md",
    "app/src/main/java/com/example/myapplication/ai/GeminiNanoCoachManager.kt",
    "app/src/main/java/com/example/myapplication/data/PreferencesManager.kt",
    "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationEn.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationEs.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationFr.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationJa.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationKo.kt",
    "app/src/production/kotlin/com/example/myapplication/session/AppLocalizationZh.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/AdminControlTowerDialog.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/AiCoachBottomSheet.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/CheerCard1Snowman.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/IrisBuddyFloatingView.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/OnboardingScreen.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/ProfileEditDialog.kt",
    "task/IrisFit_Master_Requirements_Index.md"
]

untracked_files = [
    ".ai-roles/role-archi.md",
    "app/src/production/kotlin/com/example/myapplication/data/LumiVoiceWakeUpManager.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/AdminDebugPanel.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/LumiAvatarCanvas.kt",
    "app/src/production/kotlin/com/example/myapplication/ui/MembershipStatusBadge.kt",
    "task/IrisFit_2.0_Current_State_Audit.md",
    "task/IrisFit_2.0_Data_Preservation_and_Migration_Plan.md",
    "task/IrisFit_2.0_Feature_Cleanup_Matrix.md",
    "task/IrisFit_2.0_PM_Supplement_Report_2026-12-05.md",
    "task/IrisFit_2.0_Target_Architecture.md",
    "task/IrisFit_Detailed_Design_AI_Coach_Persistence.md",
    "task/IrisFit_Detailed_Design_Architecture_Refactoring.md",
    "task/IrisFit_Detailed_Design_Lumi_Membership.md",
    "task/IrisFit_Detailed_Design_Master_04.md",
    "task/IrisFit_Detailed_Design_Master_Final.md",
    "task/IrisFit_QA_Architecture_Refactoring_Report.md",
    "task/IrisFit_QA_Lumi_Membership_Report.md",
    "task/scratch/diff_index.txt",
    "task/scratch/fix_cheer_card1_layout.py"
]

def sha256_file(filepath):
    h = hashlib.sha256()
    with open(filepath, 'rb') as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return h.hexdigest()

# 1. Backup all 38 files
os.makedirs(backup_dir, exist_ok=True)

results = []

def process_file_list(category, file_list):
    print(f"\n==================== {category} ({len(file_list)} Files) ====================")
    for rel_path in file_list:
        orig_full = os.path.join(root_dir, rel_path.replace("/", os.sep))
        backup_full = os.path.join(backup_dir, rel_path.replace("/", os.sep))

        # Ensure parent dirs exist in backup
        os.makedirs(os.path.dirname(backup_full), exist_ok=True)

        # Copy file
        shutil.copy2(orig_full, backup_full)

        # Compute hashes
        orig_hash = sha256_file(orig_full)
        backup_hash = sha256_file(backup_full)
        orig_size = os.path.getsize(orig_full)

        match = (orig_hash == backup_hash)
        results.append((category, rel_path, orig_size, orig_hash, backup_hash, match))

        print(f"File: {rel_path}")
        print(f"  Size   : {orig_size} bytes")
        print(f"  Orig   : {orig_hash}")
        print(f"  Backup : {backup_hash}")
        print(f"  Match  : {'✅ MATCH' if match else '❌ MISMATCH'}")

process_file_list("Modified", modified_files)
process_file_list("Untracked", untracked_files)

all_matched = all(r[5] for r in results)
print("\n" + "=" * 80)
print(f"PHASE 0 BACKUP COMPLETE: {len(results)} Files Processed. All Hashes Match: {all_matched}")
print("=" * 80)
