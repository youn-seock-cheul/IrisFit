import hashlib

files = [
    'app/src/main/java/com/example/myapplication/data/PreferencesManager.kt',
    'app/src/main/java/com/example/myapplication/reminder/BreakReminderScheduler.kt',
    'app/src/main/java/com/example/myapplication/reminder/CareReminderScheduler.kt',
    'app/src/production/kotlin/com/example/myapplication/admin/AdminManager.kt',
    'app/src/production/kotlin/com/example/myapplication/billing/EntitlementManager.kt',
    'app/src/production/kotlin/com/example/myapplication/data/AppSessionTimer.kt',
    'app/src/production/kotlin/com/example/myapplication/data/FamilySubscriptionManager.kt',
    'app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt',
    'app/src/production/kotlin/com/example/myapplication/data/LanguageManager.kt',
    'app/src/production/kotlin/com/example/myapplication/data/SnowmanGalleryManager.kt',
    'app/src/production/kotlin/com/example/myapplication/session/EyeBatterySnapshotStore.kt',
    'app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt',
    'app/src/production/kotlin/com/example/myapplication/ui/SnowmanBuilderCanvas.kt'
]

print("| 번호 | 보호 대상 소스 파일 상대 경로 | SHA-256 해시값 (a2a17b4 HEAD 동결) |")
print("|:---:|---|---|")
for idx, f in enumerate(files, 1):
    h = hashlib.sha256(open(f, 'rb').read()).hexdigest()
    print(f"| {idx} | `{f}` | `{h}` |")
