import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

missing_ko = """        "cheer_msg_4" to "잠깐 눈 쉬어가자!",
        "cooldown_step_1" to "따뜻한 눈송이를 띄워 보내는 중...",
        "cooldown_step_2" to "잠깐 먼 곳을 바라보며 눈을 쉬어주세요",
        "cooldown_step_3" to "곧 다음 눈송이를 보낼 수 있어요",
"""

missing_en = """        "cheer_msg_4" to "Take a quick eye rest!",
        "cooldown_step_1" to "Sending a warm snowflake...",
        "cooldown_step_2" to "Look away and rest your eyes briefly",
        "cooldown_step_3" to "Almost ready for the next snowflake",
"""

# Insert into stringsKo
target_ko = "internal val stringsKo = mapOf("
idx_ko = text_loc.find(target_ko)
if idx_ko != -1:
    insert_pos = idx_ko + len(target_ko)
    text_loc = text_loc[:insert_pos] + "\n" + missing_ko + text_loc[insert_pos:]

# Insert into stringsEn
target_en = "internal val stringsEn = mapOf("
idx_en = text_loc.find(target_en)
if idx_en != -1:
    insert_pos = idx_en + len(target_en)
    text_loc = text_loc[:insert_pos] + "\n" + missing_en + text_loc[insert_pos:]

for target_name in ["internal val stringsJa = mapOf(", "internal val stringsEs = mapOf("]:
    idx = text_loc.find(target_name)
    if idx != -1:
        insert_pos = idx + len(target_name)
        text_loc = text_loc[:insert_pos] + "\n" + missing_en + text_loc[insert_pos:]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)
print("Keys added")
