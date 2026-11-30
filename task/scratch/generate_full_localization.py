import subprocess

subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# We will inject the missing timeline, goals, and new feature keys right before stringsEn
extra_keys_ko = """        "history_card_title" to "눈 배터리 타임라인",
        "timeline_card_sub_fmt" to "00:00 ~ %s (%s) 30분 단위 배터리 상태 추이",
        "history_danger_callout_fmt" to "⚠️ %s 기준, 피로 단계가 %s 수준으로 경고됩니다. 휴식 시간(%s)을 늘려주세요!",
        "metric_today_rest" to "오늘의 휴식",
        "fmt_rests_exercises" to "%d회 (%d초)",
        "metric_monthly_streak" to "연속 실천",
        "fmt_streak_days" to "%d일 연속",
        "metric_total_training" to "총 훈련",
        "fmt_activities" to "%d회",
        "goals_header" to "오늘의 눈 건강 10대 난이도 목표",
        "goals_sub" to "저장된 완료 기록으로 진행 상황을 확인해요",
        "goals_current_challenging_fmt" to "현재 도전 중인 목표 (%d개)",
        "goal_view_all" to "전체 보기 →",
        "goal_modal_title" to "오늘의 눈 건강 10대 난이도 목표",
        "goal_achieved" to "달성",
        "goal_status_in_progress" to "진행 중",
        "goal_streak_progress" to "%d일 연속 · 오늘의 휴식 전 어제까지의 연속 기록",
        "goal_lvl_1_title" to "Lv.1 입문: 눈 배터리 50% 이상 유지",
        "goal_lvl_1_desc" to "오늘 눈 배터리를 50% 이상으로 유지하세요.",
        "goal_lvl_2_title" to "Lv.2 기초: 하루 30초 눈 휴식 1회",
        "goal_lvl_2_desc" to "오늘 30초간 눈 휴식을 최소 1회 달성하세요.",
        "goal_lvl_3_title" to "Lv.3 초급: 3일 연속 눈 휴식 실천",
        "goal_lvl_3_desc" to "3일 연속으로 매일 30초 이상 눈을 쉬어보세요.",
        "goal_lvl_4_title" to "Lv.4 중급: 안구 운동 훈련 1회 완료",
        "goal_lvl_4_desc" to "원근 조절 또는 시선 추적 훈련을 1회 완료하세요.",
        "goal_lvl_5_title" to "Lv.5 실전: 눈 배터리 70% 이상 유지",
        "goal_lvl_5_desc" to "오늘 하루 눈 배터리를 70% 이상 청정 상태로 유지하세요.",
        "goal_lvl_6_title" to "Lv.6 숙련: 하루 30초 눈 휴식 3회",
        "goal_lvl_6_desc" to "하루 동안 30초 눈 휴식을 총 3회 완주하세요.",
        "goal_lvl_7_title" to "Lv.7 고수: 7일 연속 눈 휴식 완주",
        "goal_lvl_7_desc" to "일주일(7일) 동안 빠짐없이 눈 휴식을 실천하세요.",
        "goal_lvl_8_title" to "Lv.8 마스터: 안구 운동 훈련 3일 연속 완료",
        "goal_lvl_8_desc" to "눈동자 훈련을 3일 연속으로 꾸준히 달성하세요.",
        "goal_lvl_9_title" to "Lv.9 전문가: 눈 배터리 85% 이상(완충) 달성",
        "goal_lvl_9_desc" to "오늘 눈 건강 배터리를 최상(완충) 상태로 끌어올리세요.",
        "goal_lvl_10_title" to "Lv.10 챔피언: 30일 연속 눈 건강 웰니스 챌린지",
        "goal_lvl_10_desc" to "한 달 동안 매일 눈 휴식과 훈련 습관을 유지하세요.",
        "nav_cheer" to "눈송이 응원",
        "smart_eye_care_subtitle" to "스마트 눈 피로도 케어 & 시력 보호",
        "cheer_compact_progress" to "눈사람 성장 %d/5",
        "cheer_badge_unread" to "새 응원 %d",
        "cheer_btn_inbox_reply" to "받은 응원 · 답장",
        "cheer_btn_send_modal" to "+ 응원 보내기",
        "cheer_dialog_inbox_title" to "받은 응원 및 1탭 답장",
        "cheer_dialog_send_title" to "따뜻한 눈송이 응원 보내기",
        "cheer_card1_title" to "3D 눈사람 성장 카드",
        "cheer_card1_guide_btn" to "ℹ️ 5단계 안내",
        "cheer_card2_title" to "받은 응원 · 1탭 답장",
        "cheer_card3_title" to "따뜻한 응원 보내기",
        "snowman_guide_title" to "자연물 3D 눈사람 5단계 성장 도감",
        "snowman_guide_body" to "• 1단계 (시작): 뽀얀 눈 언덕 + 점선 가이드 / 배터리 +5% 즉시 충전\\n• 2단계 (바닥): 굴려 뭉친 3D 하단 눈덩이 생성 / 배터리 +5% 즉시 충전\\n• 3단계 (머리): 하단 눈덩이 위 머리 2단 적층 / 배터리 +5% 즉시 충전\\n• 4단계 (얼굴): 까만 조약돌 눈·입 + 당근 코 + 나뭇가지 팔 / 배터리 +5% 즉시 충전\\n• 5단계 (완전체): 솔방울·겨울 열매 장식 + 조약돌 단추 + 눈꽃 파티클 / 배터리 +15% 대보상 후 리셋!",
        "cheer_inline_send_btn": "❄️ 따뜻한 눈송이 보내기",
        "cheer_viral_share_btn": "⛄ 내 눈사람에 눈 보태주기 (친구 초대)",
        "cheer_viral_share_msg": "%s님의 눈사람이 %d%% 완성되었어요! ❄️ 눈송이를 보내 눈사람을 완성해 주세요",
        "cheer_reaction_thanks": "❤️ 고마워",
        "cheer_reaction_rest": "☕ 눈 쉴게",
        "cheer_reaction_strength": "💪 힘내자",
        "cheer_reply_hint": "따뜻한 한마디 답장하기 (최대 30자)...",
        "cheer_mutual_reward_toast": "🎉 눈사람 완성! 눈 건강 배터리 +15% 쌍방 보너스가 충전되었습니다!",
        "cheer_share_my_link_btn": "내 응원 초대 링크 공유하기",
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
        "fatigue_btn_pursuit": "Start Smooth Pursuit Training"
"""

# Find `    internal val stringsKo = mapOf(`
# We can insert extra_keys_ko right before the last entry in stringsKo
# Let's find `internal val stringsEn = mapOf(` and insert right before it
idx = text.find("    internal val stringsEn = mapOf(")
if idx != -1:
    # find last line ending with `)` before stringsEn
    sub = text[:idx]
    # find last occurrence of `\n    )`
    last_p = sub.rfind("\n    )")
    if last_p != -1:
        text = text[:last_p] + ",\n" + extra_keys_ko + "    " + text[last_p:]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("Successfully generated complete master AppLocalization.kt!")
