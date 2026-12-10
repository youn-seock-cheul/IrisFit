import os
import re

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"

files_to_check = [
    ("MainActivity.kt", "src/main/java/com/example/myapplication/MainActivity.kt"),
    ("AiCoachChatDialog.kt", "src/main/java/com/example/myapplication/ui/AiCoachChatDialog.kt"),
    ("CalibrationScreen.kt", "src/main/java/com/example/myapplication/ui/CalibrationScreen.kt"),
    ("DynamicIconSelectorDialog.kt", "src/main/java/com/example/myapplication/ui/DynamicIconSelectorDialog.kt"),
    ("PrivacyPolicyDialog.kt", "src/main/java/com/example/myapplication/ui/PrivacyPolicyDialog.kt"),
    ("WellnessHome.kt", "src/main/java/com/example/myapplication/ui/WellnessHome.kt"),
    ("YouTubeAccessibilityGuideDialog.kt", "src/main/java/com/example/myapplication/ui/YouTubeAccessibilityGuideDialog.kt")
]

def search_references(short_name):
    symbol_name = short_name.replace(".kt", "")
    matches = []

    for current_root, dirs, files in os.walk(root_dir):
        # Skip build and .git folders
        if "\\build" in current_root or "\\.git" in current_root or "\\.gradle" in current_root:
            continue

        for file in files:
            if file.endswith(".kt") or file.endswith(".java") or file.endswith(".xml") or file.endswith(".kts") or file.endswith(".md"):
                filepath = os.path.join(current_root, file)
                rel_path = os.path.relpath(filepath, root_dir)

                # Exclude the target file itself
                if rel_path.replace("/", "\\") == target_rel_path.replace("/", "\\"):
                    continue

                try:
                    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
                        for line_num, line in enumerate(f, 1):
                            if symbol_name in line or short_name in line:
                                matches.append((rel_path, line_num, line.strip()))
                except Exception as e:
                    pass
    return matches

for short_name, target_rel_path in files_to_check:
    print(f"\n================================================================================")
    print(f"TARGET FILE: {target_rel_path}")
    print(f"================================================================================")

    full_path = os.path.join(root_dir, target_rel_path.replace("/", os.sep))
    exists = os.path.exists(full_path)
    file_size = os.path.getsize(full_path) if exists else 0

    print(f"File Exists: {exists} | Size: {file_size} bytes")

    refs = search_references(short_name)
    print(f"Direct/Indirect Reference Matches Found: {len(refs)}")
    for ref_path, lnum, ltext in refs[:10]:
        print(f"  [{ref_path}:{lnum}] {ltext}")
    if len(refs) > 10:
        print(f"  ... and {len(refs)-10} more references.")
