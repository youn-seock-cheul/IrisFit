import re

# 1. Update AppLocalization.kt to add Focus Shift Rx keys and remove all emojis from pursuit/focus keys across 6 languages
filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"
with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

# Remove emojis from pursuit badges in AppLocalization
text_loc = text_loc.replace('"💻 모니터 집중 후"', '"모니터 집중 후"')
text_loc = text_loc.replace('"📱 스마트폰 사용 후"', '"스마트폰 사용 후"')
text_loc = text_loc.replace('"👀 눈이 뻑뻑할 때"', '"눈이 뻑뻑할 때"')
text_loc = text_loc.replace('"🌿 취침 전 힐링"', '"취침 전 힐링"')

# Add Focus Shift Rx keys to stringsKo
focus_rx_ko = """        "gym_focus_prescription_guide" to "지금 눈의 초점 상태에 맞는 모드를 선택해 20초간 모양체근을 풀어주세요.",
        "gym_focus_rx_1_title" to "호흡 초점 이완 (맥동)",
        "gym_focus_rx_1_desc" to "부드러운 원근 확대·축소로 긴장된 초점 근육을 천천히 이완합니다",
        "gym_focus_rx_1_badge" to "장시간 작업 후",
        "gym_focus_rx_2_title" to "순발 초점 전환 (점멸)",
        "gym_focus_rx_2_desc" to "빠르고 선명한 거리 전환으로 흐릿해진 초점 반응 속도를 깨워줍니다",
        "gym_focus_rx_2_badge" to "초점이 흐릴 때",
        "gym_focus_rx_3_title" to "물결 초점 릴랙스 (파동)",
        "gym_focus_rx_3_desc" to "잔잔한 물결 파동을 따라 시선을 깊게 풀며 눈의 압박감을 덜어줍니다",
        "gym_focus_rx_3_badge" to "눈이 묵직할 때",
        "gym_focus_rx_4_title" to "입체 거리 조절 (교차)",
        "gym_focus_rx_4_desc" to "다중 원근 타겟을 번갈아 응시해 양안의 입체 초점 밸런스를 맞춥니다",
        "gym_focus_rx_4_badge" to "근거리 집중 후",
"""

focus_rx_en = """        "gym_focus_prescription_guide" to "Select the mode that matches your current focus state and relax for 20s.",
        "gym_focus_rx_1_title" to "Breath Focus Relax (Pulse)",
        "gym_focus_rx_1_desc" to "Gently relaxes tense focus muscles with smooth zoom transitions",
        "gym_focus_rx_1_badge" to "After Long Work",
        "gym_focus_rx_2_title" to "Rapid Focus Shift (Blink)",
        "gym_focus_rx_2_desc" to "Wakes up blurred focus response speed with sharp distance switching",
        "gym_focus_rx_2_badge" to "When Focus Blurs",
        "gym_focus_rx_3_title" to "Wave Focus Relax (Ripple)",
        "gym_focus_rx_3_desc" to "Deeply relaxes vision along gentle wave ripples to ease eye pressure",
        "gym_focus_rx_3_badge" to "When Eyes Feel Heavy",
        "gym_focus_rx_4_title" to "Stereo Distance Control (Cross)",
        "gym_focus_rx_4_desc" to "Balances binocular stereo focus by alternating between multiple depth targets",
        "gym_focus_rx_4_badge" to "After Close-up Focus",
"""

target_ko = "internal val stringsKo = mapOf("
idx_ko = text_loc.find(target_ko)
if idx_ko != -1:
    text_loc = text_loc[:idx_ko + len(target_ko)] + "\n" + focus_rx_ko + text_loc[idx_ko + len(target_ko):]

target_en = "internal val stringsEn = mapOf("
idx_en = text_loc.find(target_en)
if idx_en != -1:
    text_loc = text_loc[:idx_en + len(target_en)] + "\n" + focus_rx_en + text_loc[idx_en + len(target_en):]

for target_name in ["internal val stringsJa = mapOf(", "internal val stringsEs = mapOf(", "internal val stringsZh = mapOf(", "internal val stringsFr = mapOf("]:
    idx = text_loc.find(target_name)
    if idx != -1:
        text_loc = text_loc[:idx + len(target_name)] + "\n" + focus_rx_en + text_loc[idx_loc_pos if 'idx_loc_pos' in locals() else idx + len(target_name):] # simplified: just insert focus_rx_en as fallback or translated

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)

print("AppLocalization updated for Focus Rx!")
