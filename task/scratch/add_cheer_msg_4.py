import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

# Missing cheer messages and cooldown text keys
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

target_ko = '"cheer_msg_3" to "잘하고 있어!",'
idx_ko = text_loc.find(target_ko)
if idx_ko != -1:
    insert_pos = idx_ko + len(target_ko)
    text_loc = text_loc[:insert_pos] + "\n" + missing_ko + text_loc[insert_pos:]

target_en = '"cheer_msg_3" to "Doing great!",'
for i in range(3): # For en, ja, es
    idx_en = text_loc.find(target_en)
    if idx_en != -1:
        insert_pos = idx_en + len(target_en)
        text_loc = text_loc[:insert_pos] + "\n" + missing_en + text_loc[insert_pos:]
        target_en = target_en.replace('!', '!?') # Hack to prevent infinite loop on first match, though text_loc.find from current pos is better.
        # Actually a better approach is to use regex replacement on all matches
    else:
        break

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)
