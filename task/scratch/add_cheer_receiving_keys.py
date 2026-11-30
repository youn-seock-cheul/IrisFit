import re

filepath = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

missing_ko = """        "cheer_receiving_title" to "눈송이 응원 메시지 수신 허용",
        "cheer_receiving_sub" to "켜두면 친구들이 보낸 응원 및 실시간 푸시 알림을 받습니다.",
        "cheer_receiving_on_toast" to "눈송이 응원 수신이 활성화되었습니다.",
        "cheer_receiving_off_toast" to "눈송이 응원 수신이 비활성화되었습니다.",
"""

missing_en = """        "cheer_receiving_title" to "Allow Snowflake Cheer Messages",
        "cheer_receiving_sub" to "Receive cheers and real-time push notifications from friends.",
        "cheer_receiving_on_toast" to "Cheer notifications turned on",
        "cheer_receiving_off_toast" to "Cheer notifications turned off",
"""

# Insert into stringsKo
target_ko = "internal val stringsKo = mapOf("
idx_ko = text.find(target_ko)
if idx_ko != -1:
    insert_pos = idx_ko + len(target_ko)
    text = text[:insert_pos] + "\n" + missing_ko + text[insert_pos:]

# Insert into stringsEn
target_en = "internal val stringsEn = mapOf("
idx_en = text.find(target_en)
if idx_en != -1:
    insert_pos = idx_en + len(target_en)
    text = text[:insert_pos] + "\n" + missing_en + text[insert_pos:]

for target_name in ["internal val stringsJa = mapOf(", "internal val stringsEs = mapOf("]:
    idx = text.find(target_name)
    if idx != -1:
        insert_pos = idx + len(target_name)
        text = text[:insert_pos] + "\n" + missing_en + text[insert_pos:]

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Added cheer_receiving_ keys safely to all 4 languages!")
