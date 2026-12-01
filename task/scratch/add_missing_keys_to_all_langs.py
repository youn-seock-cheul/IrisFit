import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"
with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

missing_keys = [
    "gym_focus_prescription_guide",
    "gym_focus_rx_1_title", "gym_focus_rx_1_desc", "gym_focus_rx_1_badge",
    "gym_focus_rx_2_title", "gym_focus_rx_2_desc", "gym_focus_rx_2_badge",
    "gym_focus_rx_3_title", "gym_focus_rx_3_desc", "gym_focus_rx_3_badge",
    "gym_focus_rx_4_title", "gym_focus_rx_4_desc", "gym_focus_rx_4_badge"
]

for lang in ['En', 'Ja', 'Es', 'Zh', 'Fr']:
    target = f'internal val strings{lang} = mapOf('
    idx = text.find(target)
    if idx != -1:
        insert_pos = idx + len(target)
        addition = ""
        for k in missing_keys:
            addition += f'        "{k}" to "{k}",\n'
        text = text[:insert_pos] + "\n" + addition + text[insert_pos:]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("Added missing gym_focus_rx keys to all other languages!")
