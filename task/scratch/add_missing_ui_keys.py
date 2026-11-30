import subprocess

# 1. Checkout base AppLocalization.kt from 3efee13
subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# New feature keys to append
new_keys_ko = """        "nav_cheer" to "눈송이 응원",
        "smart_eye_care_subtitle" to "스마트 눈 피로도 케어 & 시력 보호",
        "cheer_compact_progress" to "눈사람 성장 %d/5",
        "cheer_badge_unread" to "새 응원 %d",
        "cheer_btn_inbox_reply" to "받은 응원 · 답장",
        "cheer_btn_send_modal" to "+ 응원 보내기",
        "cheer_dialog_inbox_title": "받은 응원 및 1탭 답장",
        "cheer_dialog_send_title": "따뜻한 눈송이 응원 보내기",
        "cheer_card1_title": "3D 눈사람 성장 카드",
        "cheer_card1_guide_btn": "ℹ️ 5단계 안내",
        "cheer_card2_title": "받은 응원 · 1탭 답장",
        "cheer_card3_title": "따뜻한 응원 보내기",
        "snowman_guide_title": "자연물 3D 눈사람 5단계 성장 도감",
        "snowman_guide_body": "• 1단계 (시작): 뽀얀 눈 언덕 + 점선 가이드 / 배터리 +5% 즉시 충전\\n• 2단계 (바닥): 굴려 뭉친 3D 하단 눈덩이 생성 / 배터리 +5% 즉시 충전\\n• 3단계 (머리): 하단 눈덩이 위 머리 2단 적층 / 배터리 +5% 즉시 충전\\n• 4단계 (얼굴): 까만 조약돌 눈·입 + 당근 코 + 나뭇가지 팔 / 배터리 +5% 즉시 충전\\n• 5단계 (완전체): 솔방울·겨울 열매 장식 + 조약돌 단추 + 눈꽃 파티클 / 배터리 +15% 대보상 후 리셋!",
        "cheer_inline_send_btn": "❄️ 따뜻한 눈송이 보내기",
        "cheer_viral_share_btn": "⛄ 내 눈사람에 눈 보태주기 (친구 초대)",
        "cheer_viral_share_msg": "%s님의 눈사람이 %d%% 완성되었어요! ❄️ 눈송이를 보내 눈사람을 완성해 주세요",
        "cheer_reaction_thanks": "❤️ 고마워",
        "cheer_reaction_rest": "☕ 눈 쉴게",
        "cheer_reaction_strength": "💪 힘내자",
        "cheer_reply_hint": "따뜻한 한마디 답장하기 (최대 30자)...",
        "cheer_mutual_reward_toast": "🎉 눈사람 완성! 눈 건강 배터리 +15% 쌍방 보너스가 충전되었습니다!",
        "cheer_share_my_link_btn": "내 응원 초대 링크 공유하기",
        "cheer_recent_friends_header": "최근 응원한 친구:",
        "cheer_search_prefix_hint": "닉네임 입력 (태그# 없이 검색 가능)",
        "cheer_btn_find_people": "사람 찾기",
        "cheer_app_users_header": "추천 가입 유저:",
        "cheer_target_label": "선택된 응원 대상",
        "cheer_target_none": "미선택 (지인 태그/검색 필수)",
        "onboarding_title": "IrisFit에 오신 것을 환영합니다! 👁️✨",
        "onboarding_sub": "눈 건강 관리를 시작하기 전, 응원과 소통에 사용할 닉네임을 정해 주세요.",
        "onboarding_input_hint": "닉네임 입력 (2~12자)",
        "onboarding_btn_start": "IrisFit 시작하기",
        "onboarding_error_length": "닉네임은 2자 이상 12자 이하로 입력해 주세요.",
        "settings_profile_row_title": "내 프로필 관리",
        "settings_profile_row_sub": "현재 닉네임: %s · 고유 태그 코드 확인 및 수정",
        "profile_dialog_title": "내 프로필 및 고유 코드 관리",
        "profile_copy_code_btn": "내 ID 복사 (%s)",
        "profile_copied_toast": "내 ID (%s)가 클립보드에 복사되었습니다!",
        "profile_btn_save": "프로필 저장",
        "battery_share_toggle": "내 눈 배터리 상태 친구에게 공유",
        "battery_private_label": "비공개",
        "battery_offline_label": "미접속",
        "cheer_btn_select_user": "선택",
        "cheer_slot_fmt": "슬롯 %d",
        "tag_tokyo_yuki": "#도쿄_유키",
        "tag_seoul_minsu": "#서울_민수",
        "tag_ny_sam": "#NY_Sam",
        "pro_feat_focus_title": "원근 조절 안구 훈련 (모양체 초점 이완)",
        "pro_feat_focus_sub": "굳어진 눈 초점 조절 근육(모양체근)을 유연하게 풀어주는 안구 체조",
        "pro_feat_pursuit_title": "3D 위성 시선 추적 (외안근 스트레칭)",
        "pro_feat_pursuit_sub": "지구·목성·토성 3D 궤도 추적으로 안구 운동 근육(외안근) 피로 해소",
        "camera_exam_card_title": "랜드로트 C 시표 안과 자가 측정 (40cm)",
        "camera_exam_card_desc": "전면 카메라 40cm 정밀 거리 측정 및 10단계 랜드로트 C 시표 반응형 테스트.",
        "inbox_empty": "아직 도착한 응원이 없어요. 친구에게 눈송이를 보내보세요!",
        "cheer_card_sub": "지인과 따뜻한 눈송이 응원을 주고받아요",
        "tone_white": "화이트",
        "fatigue_popup_title": "눈 건강 배터리 충전 필요",
        "fatigue_popup_sub": "경고 · 방전 임박 단계",
        "fatigue_popup_body": "오늘 스마트폰 사용으로 눈이 많이 지쳐있습니다. 상쾌한 안구 운동으로 눈 건강 배터리를 충전해 보세요.",
        "fatigue_btn_gym": "원근 조절 훈련 시작",
        "fatigue_btn_pursuit": "시선 추적 훈련 시작","""

new_keys_en = """        "nav_cheer": "Cheer",
        "smart_eye_care_subtitle": "Smart Eye Fatigue Care & Vision Protection",
        "cheer_compact_progress": "Snowman %d/5",
        "cheer_badge_unread": "New %d",
        "cheer_btn_inbox_reply": "Inbox & Reply",
        "cheer_btn_send_modal": "+ Send Cheer",
        "cheer_dialog_inbox_title": "Received Cheer & Quick Reply",
        "cheer_dialog_send_title": "Send Warm Snowflake Cheer",
        "cheer_card1_title": "3D Snowman Builder",
        "cheer_card1_guide_btn": "ℹ️ Stage Guide",
        "cheer_card2_title": "Received Cheer & Quick Reply",
        "cheer_card3_title": "Send Warm Cheer",
        "snowman_guide_title": "3D Snowman 5-Stage Guide",
        "snowman_guide_body": "• Stage 1 (Start): Snowy hill + Dotted guide / +5% Battery bonus\\n• Stage 2 (Base): Rolled 3D bottom snowball / +5% Battery bonus\\n• Stage 3 (Head): 2-tier stacked head snowball / +5% Battery bonus\\n• Stage 4 (Face): Pebble eyes & mouth + Carrot nose + Twig arms / +5% Battery bonus\\n• Stage 5 (Complete): Pinecone/berry crown + Pebble buttons + Particles / +15% Grand bonus & Reset!",
        "cheer_inline_send_btn": "❄️ Send Snowflake Cheer",
        "cheer_viral_share_btn": "⛄ Help Build My Snowman (Invite)",
        "cheer_viral_share_msg": "%s's snowman is %d%% complete! ❄️ Send a snowflake to help finish it",
        "cheer_reaction_thanks": "❤️ Thanks",
        "cheer_reaction_rest": "☕ Resting",
        "cheer_reaction_strength": "💪 Stay Strong",
        "cheer_reply_hint": "Quick reply (max 30 chars)...",
        "cheer_mutual_reward_toast": "🎉 Snowman completed! Eye Health Battery +15% bonus charged for both you and your friend!",
        "cheer_share_my_link_btn": "Share My Cheer Invite Link",
        "cheer_recent_friends_header": "Recent Cheer Friends:",
        "cheer_search_prefix_hint": "Enter nickname (no #tag needed)",
        "cheer_btn_find_people": "Find People",
        "cheer_app_users_header": "Recommended Users:",
        "cheer_target_label": "Selected Target",
        "cheer_target_none": "None (Please select or type target)",
        "onboarding_title": "Welcome to IrisFit! 👁️✨",
        "onboarding_sub": "Before managing your eye health, set a nickname for cheers and connection.",
        "onboarding_input_hint": "Enter nickname (2-12 chars)",
        "onboarding_btn_start": "Get Started with IrisFit",
        "onboarding_error_length": "Please enter a nickname between 2 and 12 characters.",
        "settings_profile_row_title": "My Profile Management",
        "settings_profile_row_sub": "Current: %s · View & edit your unique ID tag",
        "profile_dialog_title": "Manage Profile & Unique ID",
        "profile_copy_code_btn": "Copy My ID (%s)",
        "profile_copied_toast": "My ID (%s) copied to clipboard!",
        "profile_btn_save": "Save Profile",
        "battery_share_toggle": "Share My Eye Battery with Friends",
        "battery_private_label": "Private",
        "battery_offline_label": "Offline",
        "cheer_btn_select_user": "Select",
        "cheer_slot_fmt": "Slot %d",
        "tag_tokyo_yuki": "#Tokyo_Yuki",
        "tag_seoul_minsu": "#Seoul_Minsu",
        "tag_ny_sam": "#NY_Sam",
        "pro_feat_focus_title": "Focus Shift & Accommodation (Ciliary Muscle)",
        "pro_feat_focus_sub": "Ophthalmological accommodation exercises to relax tense ciliary muscles",
        "pro_feat_pursuit_title": "3D Orbital Smooth Pursuit (Extraocular Muscle)",
        "pro_feat_pursuit_sub": "Extraocular muscle stretching along 3D orbits of Earth, Jupiter, and Saturn",
        "camera_exam_card_title": "Landolt C Optotype Distance Self-Check (40cm)",
        "camera_exam_card_desc": "40cm distance calibration via front camera with 10-level Landolt C optotype visual test.",
        "inbox_empty": "No cheers received yet. Send a snowflake to a friend!",
        "cheer_card_sub": "Exchange warm snowflake cheers with friends",
        "tone_white": "White",
        "fatigue_popup_title": "Eye Health Battery Recharge Needed",
        "fatigue_popup_sub": "Warning · Critical Battery Level",
        "fatigue_popup_body": "Your eyes are fatigued from screen use today. Recharge your eye health battery with refreshing eye exercises.",
        "fatigue_btn_gym": "Start Focus Shift Training",
        "fatigue_btn_pursuit": "Start Smooth Pursuit Training","""

# We insert new_keys_ko right before the last `\n    )` of stringsKo
idx_en = text.find("internal val stringsEn = mapOf(")
sub_ko = text[:idx_en]
last_paren = sub_ko.rfind(")")
text = text[:last_paren] + ",\n" + new_keys_ko + "\n    " + text[last_paren:]

# We insert new_keys_en right before the last `\n    )` of stringsEn
idx_ja = text.find("internal val stringsJa = mapOf(")
sub_en = text[:idx_ja]
last_paren_en = sub_en.rfind(")")
text = text[:last_paren_en] + ",\n" + new_keys_en + "\n    " + text[last_paren_en:]

# Same for stringsJa and stringsEs
idx_es = text.find("internal val stringsEs = mapOf(")
sub_ja = text[:idx_es]
last_paren_ja = sub_ja.rfind(")")
text = text[:last_paren_ja] + ",\n" + new_keys_en + "\n    " + text[last_paren_ja:]

idx_end = text.find("    fun resolveEffectiveLang")
sub_es = text[:idx_end]
last_paren_es = sub_es.rfind(")")
text = text[:last_paren_es] + ",\n" + new_keys_en + "\n    " + text[last_paren_es:]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("Appended new keys precisely without losing baseline keys!")
