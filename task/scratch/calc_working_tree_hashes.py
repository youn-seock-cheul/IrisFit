import os
import hashlib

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

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"

def get_hash(rel_path):
    full_path = os.path.join(root_dir, rel_path.replace("/", os.sep))
    if not os.path.exists(full_path):
        return "FILE NOT FOUND"
    size = os.path.getsize(full_path)
    h = hashlib.sha256()
    with open(full_path, 'rb') as f:
        while chunk := f.read(8192):
            h.update(chunk)
    return f"Size: {size:>8} bytes | SHA-256: {h.hexdigest()}"

print("=== MODIFIED 19 FILES SHA-256 TABLE ===")
for path in modified_files:
    print(f"{path:<75} | {get_hash(path)}")

print("\n=== UNTRACKED 19 FILES SHA-256 TABLE ===")
for path in untracked_files:
    print(f"{path:<75} | {get_hash(path)}")
