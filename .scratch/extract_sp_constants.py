import re

files_to_check = [
    ('PreferencesManager.kt', 'app/src/main/java/com/example/myapplication/data/PreferencesManager.kt'),
    ('BreakReminderScheduler.kt', 'app/src/main/java/com/example/myapplication/reminder/BreakReminderScheduler.kt'),
    ('CareReminderScheduler.kt', 'app/src/main/java/com/example/myapplication/reminder/CareReminderScheduler.kt'),
    ('WellnessHome.kt', 'app/src/main/java/com/example/myapplication/ui/WellnessHome.kt'),
    ('EntitlementManager.kt', 'app/src/production/kotlin/com/example/myapplication/billing/EntitlementManager.kt'),
    ('AppSessionTimer.kt', 'app/src/production/kotlin/com/example/myapplication/data/AppSessionTimer.kt'),
    ('FamilySubscriptionManager.kt', 'app/src/production/kotlin/com/example/myapplication/data/FamilySubscriptionManager.kt'),
    ('GlobalCheerManager.kt', 'app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt'),
    ('LanguageManager.kt', 'app/src/production/kotlin/com/example/myapplication/data/LanguageManager.kt'),
    ('SnowmanGalleryManager.kt', 'app/src/production/kotlin/com/example/myapplication/data/SnowmanGalleryManager.kt'),
    ('EyeBatterySnapshotStore.kt', 'app/src/production/kotlin/com/example/myapplication/session/EyeBatterySnapshotStore.kt'),
    ('GuidedSessionViewModel.kt', 'app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt'),
]

print("| 번호 | 소스 파일명 | 소스 파일 상대 경로 | PREF_NAME 상수명 | 실제 SharedPreferences 파일명 (String) |")
print("|:---:|---|---|---|---|")

for idx, (short_name, path) in enumerate(files_to_check, 1):
    content = open(path, 'r', encoding='utf-8').read()
    # Find constant definitions like const val PREF_NAME = "..." or PREFS_NAME = "..." or PREFERENCES = "..."
    match = re.search(r'(PREF_NAME|PREFS_NAME|PREFERENCES)\s*=\s*"([^"]+)"', content)
    if match:
        const_var = match.group(1)
        const_val = match.group(2)
    else:
        # Check string literal directly inside getSharedPreferences("...")
        match_direct = re.search(r'getSharedPreferences\(\s*"([^"]+)"', content)
        if match_direct:
            const_var = "Direct Literal"
            const_val = match_direct.group(1)
        else:
            const_var = "Unknown"
            const_val = "Unknown"
    print(f"| {idx} | `{short_name}` | `{path}` | `{const_var}` | **`\"{const_val}\"`** |")
