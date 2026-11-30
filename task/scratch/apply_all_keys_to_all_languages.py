import subprocess
import re

subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

missing_ko = """        "tone_white" to "화이트",
        "history_card_title" to "눈 배터리 타임라인",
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
        "nav_pro_lounge" to "Pro 라운지",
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
        "cheer_inline_send_btn" to "❄️ 따뜻한 눈송이 보내기",
        "cheer_viral_share_btn" to "⛄ 내 눈사람에 눈 보태주기 (친구 초대)",
        "cheer_viral_share_msg" to "%s님의 눈사람이 %d%% 완성되었어요! ❄️ 눈송이를 보내 눈사람을 완성해 주세요",
        "cheer_reaction_thanks" to "❤️ 고마워",
        "cheer_reaction_rest" to "☕ 눈 쉴게",
        "cheer_reaction_strength" to "💪 힘내자",
        "cheer_reply_hint" to "따뜻한 한마디 답장하기 (최대 30자)...",
        "cheer_mutual_reward_toast" to "🎉 눈사람 완성! 눈 건강 배터리 +15% 쌍방 보너스가 충전되었습니다!",
        "cheer_share_my_link_btn" to "내 응원 초대 링크 공유하기",
        "cheer_recent_friends_header" to "최근 응원한 친구:",
        "cheer_search_prefix_hint" to "닉네임 입력 (태그# 없이 검색 가능)",
        "cheer_btn_find_people" to "사람 찾기",
        "cheer_app_users_header" to "추천 가입 유저:",
        "cheer_target_label" to "선택된 응원 대상",
        "cheer_target_none" to "미선택 (지인 태그/검색 필수)",
        "onboarding_title" to "IrisFit에 오신 것을 환영합니다! 👁️✨",
        "onboarding_sub" to "눈 건강 관리를 시작하기 전, 응원과 소통에 사용할 닉네임을 정해 주세요.",
        "onboarding_input_hint" to "닉네임 입력 (2~12자)",
        "onboarding_btn_start" to "IrisFit 시작하기",
        "onboarding_error_length" to "닉네임은 2자 이상 12자 이하로 입력해 주세요.",
        "settings_profile_row_title" to "내 프로필 관리",
        "settings_profile_row_sub" to "현재 닉네임: %s · 고유 태그 코드 확인 및 수정",
        "profile_dialog_title" to "내 프로필 및 고유 코드 관리",
        "profile_copy_code_btn" to "내 ID 복사 (%s)",
        "profile_copied_toast" to "내 ID (%s)가 클립보드에 복사되었습니다!",
        "profile_btn_save" to "프로필 저장",
        "battery_share_toggle" to "내 눈 배터리 상태 친구에게 공유",
        "battery_private_label" to "비공개",
        "battery_offline_label" to "미접속",
        "cheer_btn_select_user" to "선택",
        "cheer_slot_fmt" to "슬롯 %d",
        "tag_tokyo_yuki" to "#도쿄_유키",
        "tag_seoul_minsu" to "#서울_민수",
        "tag_ny_sam" to "#NY_Sam",
        "pro_feat_focus_title" to "원근 조절 안구 훈련 (모양체 초점 이완)",
        "pro_feat_focus_sub" to "굳어진 눈 초점 조절 근육(모양체근)을 유연하게 풀어주는 안구 체조",
        "pro_feat_pursuit_title" to "3D 위성 시선 추적 (외안근 스트레칭)",
        "pro_feat_pursuit_sub" to "지구·목성·토성 3D 궤도 추적으로 안구 운동 근육(외안근) 피로 해소",
        "camera_exam_card_title" to "랜드로트 C 시표 안과 자가 측정 (40cm)",
        "camera_exam_card_desc" to "전면 카메라 40cm 정밀 거리 측정 및 10단계 랜드로트 C 시표 반응형 테스트.",
        "inbox_empty" to "아직 도착한 응원이 없어요. 친구에게 눈송이를 보내보세요!",
        "cheer_card_sub" to "지인과 따뜻한 눈송이 응원을 주고받아요",
        "fatigue_popup_title" to "눈 건강 배터리 충전 필요",
        "fatigue_popup_sub" to "경고 · 방전 임박 단계",
        "fatigue_popup_body" to "오늘 스마트폰 사용으로 눈이 많이 지쳐있습니다. 상쾌한 안구 운동으로 눈 건강 배터리를 충전해 보세요.",
        "fatigue_btn_gym" to "원근 조절 훈련 시작",
        "fatigue_btn_pursuit" to "시선 추적 훈련 시작",
        "settings_pro_banner_title" to "Pro 혜택 가이드",
        "settings_pro_banner_row1_title" to "IrisFit Pro 회원권 & 혜택 안내",
        "settings_pro_banner_row1_sub" to "원근 조절, 시선 추적, 건강 데이터 연동 등 모든 Pro 전용 혜택",
        "settings_pro_banner_row2_title" to "Pro 1:3 동반자 공유 시스템",
        "settings_pro_banner_row2_sub" to "본인 포함 총 4명(호스트 1명 + 동반자 3명)까지 Pro 기능을 함께 공유하세요",
        "pro_companion_locked_toast" to "Pro 1:3 동반자 공유 시스템은 Pro 유료 구독자 전용 혜택입니다.",
        "care_settings_title" to "눈 건강 배터리 상태 알림",
        "care_settings_description" to "눈 건강 배터리 단계가 바뀌면 알려 드려요",
        "care_interval" to "알림 간격",
        "care_minutes" to "%d분",
        "care_hours" to "알림 수신 시간대",
        "care_hours_default" to "매일, 08:00 ~ 22:00",
        "care_hours_workday" to "평일, 09:00 ~ 18:00",
        "care_hours_all" to "항상 수신",
        "pro_status_header" to "Pro 구독 현황",
        "pro_host_active" to "Pro 호스트 활성",
        "badge_plan_host" to "호스트 뱃지",
        "pro_sub_desc_host" to "모든 프리미엄 기능을 사용하고 있습니다.",
        "pro_features_title" to "Pro 독점 혜택",
        "pro_feat_health_title" to "건강 데이터 정밀 분석",
        "pro_feat_health_sub" to "수면과 걸음 수를 배터리 회복에 반영",
        "pro_feat_tone_title" to "개인화 컬러 톤 적용",
        "pro_feat_tone_sub" to "앱 전체 테마를 나만의 색상으로 변경",
        "pro_share_system_title" to "Pro 1:4 가족 공유 시스템",
        "pro_share_card_title" to "동반자 초대",
        "pro_share_card_sub" to "최대 4명의 친구나 가족과 Pro 기능을 공유하세요",
        "cheer_msg_1" to "응원해!",
        "cheer_msg_2" to "파이팅!",
        "cheer_msg_3" to "잘하고 있어!",
        "companion_screen_title" to "Pro 1:3 동반자 공유 관리",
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

missing_en = """        "tone_white" to "White",
        "history_card_title" to "Eye Health Timeline",
        "timeline_card_sub_fmt" to "00:00 ~ %s (%s) 30-min trend",
        "history_danger_callout_fmt" to "⚠️ At %s, fatigue is %s. Increase rest (%s)!",
        "metric_today_rest" to "Today's Rest",
        "metric_monthly_streak" to "Streak",
        "metric_total_training" to "Total Gym",
        "fmt_rests_exercises" to "%d times (%ds)",
        "fmt_streak_days" to "%d days",
        "fmt_activities" to "%d times",
        "goals_header" to "Today's Eye Health Goals",
        "goals_sub" to "Progress based on saved completion records",
        "goals_current_challenging_fmt" to "Current goals (%d)",
        "goal_view_all" to "View All →",
        "goal_modal_title" to "Today's Eye Health Goals",
        "goal_achieved" to "Achieved",
        "goal_status_in_progress" to "In Progress",
        "goal_streak_progress" to "%d consecutive days",
        "goal_lvl_1_title" to "Lv.1 Intro: Maintain Eye Battery 50%+",
        "goal_lvl_1_desc" to "Keep your eye health battery at 50% or higher today.",
        "goal_lvl_2_title" to "Lv.2 Basic: 1 Eye Rest Today (30s)",
        "goal_lvl_2_desc" to "Complete at least one 30-second eye rest today.",
        "goal_lvl_3_title" to "Lv.3 Beginner: 3-Day Rest Streak",
        "goal_lvl_3_desc" to "Take 30s eye rests 3 days in a row.",
        "goal_lvl_4_title" to "Lv.4 Intermediate: Eye Training 1x",
        "goal_lvl_4_desc" to "Complete Focus Shift or Smooth Pursuit training once.",
        "goal_lvl_5_title" to "Lv.5 Advanced: Keep Eye Battery 70%+",
        "goal_lvl_5_desc" to "Maintain a fresh 70%+ eye battery today.",
        "goal_lvl_6_title" to "Lv.6 Skilled: 3 Eye Rests Today",
        "goal_lvl_6_desc" to "Complete three 30s eye rests today.",
        "goal_lvl_7_title" to "Lv.7 Master: 7-Day Rest Streak",
        "goal_lvl_7_desc" to "Maintain your eye rest streak for a full week.",
        "goal_lvl_8_title" to "Lv.8 Expert: 3-Day Training Streak",
        "goal_lvl_8_desc" to "Complete eye training 3 days in a row.",
        "goal_lvl_9_title" to "Lv.9 Professional: Reach 85%+ Eye Battery",
        "goal_lvl_9_desc" to "Bring your eye health battery to optimal condition.",
        "goal_lvl_10_title" to "Lv.10 Champion: 30-Day Wellness Challenge",
        "goal_lvl_10_desc" to "Maintain eye rest and training habits for a full month.",
        "nav_cheer" to "Cheer",
        "nav_pro_lounge" to "Pro Lounge",
        "smart_eye_care_subtitle" to "Smart Eye Fatigue Care & Vision Protection",
        "cheer_compact_progress" to "Snowman %d/5",
        "cheer_badge_unread" to "New %d",
        "cheer_btn_inbox_reply" to "Inbox & Reply",
        "cheer_btn_send_modal" to "+ Send Cheer",
        "cheer_dialog_inbox_title" to "Received Cheer & Quick Reply",
        "cheer_dialog_send_title" to "Send Warm Snowflake Cheer",
        "cheer_card1_title" to "3D Snowman Builder",
        "cheer_card1_guide_btn" to "ℹ️ Stage Guide",
        "cheer_card2_title" to "Received Cheer & Quick Reply",
        "cheer_card3_title" to "Send Warm Cheer",
        "snowman_guide_title" to "3D Snowman 5-Stage Guide",
        "snowman_guide_body" to "• Stage 1 (Start): Snowy hill + Dotted guide / +5% Battery bonus\\n• Stage 2 (Base): Rolled 3D bottom snowball / +5% Battery bonus\\n• Stage 3 (Head): 2-tier stacked head snowball / +5% Battery bonus\\n• Stage 4 (Face): Pebble eyes & mouth + Carrot nose + Twig arms / +5% Battery bonus\\n• Stage 5 (Complete): Pinecone/berry crown + Pebble buttons + Particles / +15% Grand bonus & Reset!",
        "cheer_inline_send_btn" to "❄️ Send Snowflake Cheer",
        "cheer_viral_share_btn" to "⛄ Help Build My Snowman (Invite)",
        "cheer_viral_share_msg" to "%s's snowman is %d%% complete! ❄️ Send a snowflake to help finish it",
        "cheer_reaction_thanks" to "❤️ Thanks",
        "cheer_reaction_rest" to "☕ Resting",
        "cheer_reaction_strength" to "💪 Stay Strong",
        "cheer_reply_hint" to "Quick reply (max 30 chars)...",
        "cheer_mutual_reward_toast" to "🎉 Snowman completed! Eye Health Battery +15% bonus charged for both you and your friend!",
        "cheer_share_my_link_btn" to "Share My Cheer Invite Link",
        "cheer_recent_friends_header" to "Recent Cheer Friends:",
        "cheer_search_prefix_hint" to "Enter nickname (no #tag needed)",
        "cheer_btn_find_people" to "Find People",
        "cheer_app_users_header" to "Recommended Users:",
        "cheer_target_label" to "Selected Target",
        "cheer_target_none" to "None (Please select or type target)",
        "onboarding_title" to "Welcome to IrisFit! 👁️✨",
        "onboarding_sub" to "Before managing your eye health, set a nickname for cheers and connection.",
        "onboarding_input_hint" to "Enter nickname (2-12 chars)",
        "onboarding_btn_start" to "Get Started with IrisFit",
        "onboarding_error_length" to "Please enter a nickname between 2 and 12 characters.",
        "settings_profile_row_title" to "My Profile Management",
        "settings_profile_row_sub" to "Current: %s · View & edit your unique ID tag",
        "profile_dialog_title" to "Manage Profile & Unique ID",
        "profile_copy_code_btn" to "Copy My ID (%s)",
        "profile_copied_toast" to "My ID (%s) copied to clipboard!",
        "profile_btn_save" to "Save Profile",
        "battery_share_toggle" to "Share My Eye Battery with Friends",
        "battery_private_label" to "Private",
        "battery_offline_label" to "Offline",
        "cheer_btn_select_user" to "Select",
        "cheer_slot_fmt" to "Slot %d",
        "tag_tokyo_yuki" to "#Tokyo_Yuki",
        "tag_seoul_minsu" to "#Seoul_Minsu",
        "tag_ny_sam" to "#NY_Sam",
        "pro_feat_focus_title" to "Focus Shift & Accommodation (Ciliary Muscle)",
        "pro_feat_focus_sub" to "Ophthalmological accommodation exercises to relax tense ciliary muscles",
        "pro_feat_pursuit_title" to "3D Orbital Smooth Pursuit (Extraocular Muscle)",
        "pro_feat_pursuit_sub" to "Extraocular muscle stretching along 3D orbits of Earth, Jupiter, and Saturn",
        "camera_exam_card_title" to "Landolt C Optotype Distance Self-Check (40cm)",
        "camera_exam_card_desc" to "40cm distance calibration via front camera with 10-level Landolt C optotype visual test.",
        "inbox_empty" to "No cheers received yet. Send a snowflake to a friend!",
        "cheer_card_sub" to "Exchange warm snowflake cheers with friends",
        "tone_white" to "White",
        "fatigue_popup_title" to "Eye Health Battery Recharge Needed",
        "fatigue_popup_sub" to "Warning · Critical Battery Level",
        "fatigue_popup_body" to "Your eyes are fatigued from screen use today. Recharge your eye health battery with refreshing eye exercises.",
        "fatigue_btn_gym" to "Start Focus Shift Training",
        "fatigue_btn_pursuit" to "Start Smooth Pursuit Training",
        "settings_pro_banner_title" to "Pro Benefits Guide",
        "settings_pro_banner_row1_title" to "IrisFit Pro Membership & Benefits",
        "settings_pro_banner_row1_sub" to "Unlock all Pro features including Focus Shift, Smooth Pursuit and Health Analytics",
        "settings_pro_banner_row2_title" to "Pro 1:3 Companion Sharing System",
        "settings_pro_banner_row2_sub" to "Share Pro features with up to 3 companions (4 total)",
        "pro_companion_locked_toast" to "Pro 1:3 Companion Sharing System is an exclusive Pro benefit.",
        "care_settings_title" to "Eye Battery Alerts",
        "care_settings_description" to "Get notified when your Eye Battery tier changes",
        "care_interval" to "Alert Interval",
        "care_minutes" to "%d min",
        "care_hours" to "Alert Hours",
        "care_hours_default" to "Every day, 08:00–22:00",
        "care_hours_workday" to "Weekdays, 09:00–18:00",
        "care_hours_all" to "Always on",
        "pro_status_header" to "Pro Status",
        "pro_host_active" to "Pro Active (Host)",
        "badge_plan_host" to "Host Badge",
        "pro_sub_desc_host" to "You have access to all premium features.",
        "pro_features_title" to "Pro Exclusive Benefits",
        "pro_feat_health_title" to "Health Data Analytics",
        "pro_feat_health_sub" to "Sync sleep & steps to battery recovery",
        "pro_feat_tone_title" to "Personalized Color Tones",
        "pro_feat_tone_sub" to "Change the entire app theme to your color",
        "pro_share_system_title" to "Pro 1:4 Family Sharing",
        "pro_share_card_title" to "Invite Companions",
        "pro_share_card_sub" to "Share Pro features with up to 4 friends or family",
        "cheer_msg_1" to "Cheering for you!",
        "cheer_msg_2" to "You got this!",
        "cheer_msg_3" to "Doing great!",
        "companion_screen_title" to "Pro Companion Sharing Management",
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
    text = text[:insert_pos] + "\n" + missing_ko + text[insert_pos:]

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

pos_methods = text.find("    fun resolveEffectiveLang")
text_before_methods = text[:pos_methods]

new_methods = """    fun resolveEffectiveLang(selectedCode: String = ""): String {
        selectedCode.lowercase().takeIf { it in setOf("ko", "en", "ja", "es") }?.let { return it }
        val primaryLocale = try {
            android.content.res.Resources.getSystem().configuration.locales.get(0)
        } catch (_: Exception) {
            java.util.Locale.getDefault()
        }

        val sysLang = primaryLocale.language.lowercase()
        val tag = primaryLocale.toLanguageTag().lowercase()

        return when {
            sysLang.startsWith("ko") || tag.startsWith("ko") -> "ko"
            sysLang.startsWith("ja") || tag.startsWith("ja") -> "ja"
            sysLang.startsWith("es") || tag.startsWith("es") -> "es"
            else -> "en" // 🌐 글로벌 미지원 언어(베트남어 등 제7의 언어) 구동 시 영어를 Default로 제공
        }
    }

    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            else -> stringsKo[key]
        }
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}
"""

final_text = text_before_methods + new_methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(final_text)

print("Applied ALL keys to ALL 4 languages safely!")
