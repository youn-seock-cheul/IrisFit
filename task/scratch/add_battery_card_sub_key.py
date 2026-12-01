import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

sub_ko = '        "battery_card_sub_no_health" to "실시간 눈 피로도 및 휴식 밸런스 (화면 사용 시간 기반)",\n'
sub_en = '        "battery_card_sub_no_health" to "Real-time eye fatigue and rest balance (Based on screen time)",\n'
sub_ja = '        "battery_card_sub_no_health" to "リアルタイムの目の疲労度と休息バランス (画面使用時間基準)",\n'
sub_es = '        "battery_card_sub_no_health" to "Fatiga ocular en tiempo real y balance de descanso (Basado en tiempo de pantalla)",\n'
sub_zh = '        "battery_card_sub_no_health" to "实时眼部疲劳度与休息平衡 (基于屏幕使用时间)",\n'
sub_fr = '        "battery_card_sub_no_health" to "Fatigue oculaire en temps réel et équilibre de repos (Basé sur le temps d\'écran)",\n'

# Insert into stringsKo
target_ko = 'internal val stringsKo = mapOf('
idx = text.find(target_ko)
if idx != -1:
    text = text[:idx + len(target_ko)] + "\n" + sub_ko + text[idx + len(target_ko):]

# Insert into stringsEn
target_en = 'internal val stringsEn = mapOf('
idx = text.find(target_en)
if idx != -1:
    text = text[:idx + len(target_en)] + "\n" + sub_en + text[idx + len(target_en):]

# Insert into stringsJa
target_ja = 'internal val stringsJa = mapOf('
idx = text.find(target_ja)
if idx != -1:
    text = text[:idx + len(target_ja)] + "\n" + sub_ja + text[idx + len(target_ja):]

# Insert into stringsEs
target_es = 'internal val stringsEs = mapOf('
idx = text.find(target_es)
if idx != -1:
    text = text[:idx + len(target_es)] + "\n" + sub_es + text[idx + len(target_es):]

# Insert into stringsZh
target_zh = 'internal val stringsZh = mapOf('
idx = text.find(target_zh)
if idx != -1:
    text = text[:idx + len(target_zh)] + "\n" + sub_zh + text[idx + len(target_zh):]

# Insert into stringsFr
target_fr = 'internal val stringsFr = mapOf('
idx = text.find(target_fr)
if idx != -1:
    text = text[:idx + len(target_fr)] + "\n" + sub_fr + text[idx + len(target_fr):]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("battery_card_sub_no_health added to all 6 languages successfully!")
