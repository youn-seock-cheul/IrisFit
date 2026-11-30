import subprocess
import re

# 1. AppLocalization.kt 에 companion 키 추가
with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

companion_ko = """        "companion_screen_title" to "Pro 1:3 동반자 공유 관리",
        "companion_host_title" to "주 결제자(호스트): 초대 코드 생성",
        "companion_host_sub" to "Pro 유료 구독자(호스트)는 최대 3명의 동반자(본인 포함 총 4명)에게 Pro 기능을 공유할 수 있는 6자리 초대 코드를 생성할 수 있습니다.",
        "companion_host_btn" to "내 동반자 초대 코드 생성/조회",
        "companion_guest_title" to "동반자(멤버): 초대 코드 입력하기",
        "companion_guest_sub" to "주 결제자(호스트)에게 전달받은 6자리 초대 코드를 입력하면 동반자로 연동되어 Pro 기능이 즉시 활성화됩니다.",
        "companion_input_code_hint" to "6자리 초대 코드",
        "companion_input_email_hint" to "내 이메일 주소",
        "companion_btn_redeem" to "동반자 연결 및 Pro 기능 해제",
        "companion_host_only_notice" to "🔒 Pro 주 결제자(호스트) 구독 후 동반자 초대 코드를 생성할 수 있습니다.",
        "companion_host_subscribe_btn" to "Pro 호스트 구독하러 가기",
"""

companion_en = """        "companion_screen_title" to "Pro Companion Sharing Management",
        "companion_host_title" to "Pro Host: Generate Invite Code",
        "companion_host_sub" to "Pro Hosts can generate a 6-digit invite code to share Pro features with up to 3 companions (4 total).",
        "companion_host_btn" to "Generate / View Invite Code",
        "companion_guest_title" to "Companion Member: Redeem Invite Code",
        "companion_guest_sub" to "Enter the 6-digit code received from the Pro Host to unlock Pro features instantly.",
        "companion_input_code_hint" to "6-Digit Invite Code",
        "companion_input_email_hint" to "My Email Address",
        "companion_btn_redeem" to "Connect Companion & Unlock Pro",
        "companion_host_only_notice" to "🔒 Pro Host subscription required to generate invite codes.",
        "companion_host_subscribe_btn" to "Subscribe as Pro Host",
"""

# Insert right after `internal val stringsKo = mapOf(`
target_ko = "internal val stringsKo = mapOf("
idx_ko = text.find(target_ko)
if idx_ko != -1:
    insert_pos = idx_ko + len(target_ko)
    text = text[:insert_pos] + "\n" + companion_ko + text[insert_pos:]

target_en = "internal val stringsEn = mapOf("
idx_en = text.find(target_en)
if idx_en != -1:
    insert_pos = idx_en + len(target_en)
    text = text[:insert_pos] + "\n" + companion_en + text[insert_pos:]

for target_name in ["internal val stringsJa = mapOf(", "internal val stringsEs = mapOf("]:
    idx = text.find(target_name)
    if idx != -1:
        insert_pos = idx + len(target_name)
        text = text[:insert_pos] + "\n" + companion_en + text[insert_pos:]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("Added companion i18n keys successfully!")
