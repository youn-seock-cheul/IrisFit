import hashlib
import subprocess
import os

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

print("| 번호 | 파일 상대 경로 | d33d473 (시작점) 해시 | a2a17b4 (현재 HEAD) 해시 | 일치 여부 |")
print("|:---:|---|---|---|:---:|")

for idx, f in enumerate(files, 1):
    cur_hash = hashlib.sha256(open(f, 'rb').read()).hexdigest()
    try:
        start_bytes = subprocess.check_output(['git', 'show', f'd33d473:{f}'])
        start_hash = hashlib.sha256(start_bytes).hexdigest()
    except Exception as e:
        start_hash = "N/A (Untracked at d33d473)"

    match_str = "일치 (동결 🟢)" if start_hash == cur_hash else "변경됨 (Stage 1 Hotfix 🔴)"
    print(f"| {idx} | `{f}` | `{start_hash[:16]}...` | `{cur_hash[:16]}...` | {match_str} |")
