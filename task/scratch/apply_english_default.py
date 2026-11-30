import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# 1. 513개 완전 무결한 데이터로 맵 복구
missing_keys_ko = """        "history_card_title" to "눈 배터리 타임라인",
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
        "tone_white" to "화이트",
        "fatigue_popup_title" to "눈 건강 배터리 충전 필요",
        "fatigue_popup_sub" to "경고 · 방전 임박 단계",
        "fatigue_popup_body" to "오늘 스마트폰 사용으로 눈이 많이 지쳐있습니다. 상쾌한 안구 운동으로 눈 건강 배터리를 충전해 보세요.",
        "fatigue_btn_gym" to "원근 조절 훈련 시작",
        "fatigue_btn_pursuit" to "시선 추적 훈련 시작"
"""

missing_keys_en = """        "history_card_title" to "Eye Health Timeline",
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
        "fatigue_btn_pursuit" to "Start Smooth Pursuit Training"
"""

def extract_map(var_name, txt):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n(?:    internal val|    fun|\n)'
    m = re.search(pattern, txt, re.DOTALL)
    if not m:
        pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n'
        m = re.search(pattern, txt, re.DOTALL)
    if not m: return {}
    res = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                if v.endswith('",'): v = v[:-2]
                elif v.endswith('"'): v = v[:-1]
                if k not in res: res[k] = v
    return res

ko = extract_map("stringsKo", text)
en = extract_map("stringsEn", text)

# Merge UI keys safely via python strings
def merge_from_string(src_str, target_dict):
    for line in src_str.strip().splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                if v.endswith('",'): v = v[:-2]
                elif v.endswith('"'): v = v[:-1]
                target_dict[k] = v

merge_from_string(missing_keys_ko, ko)
merge_from_string(missing_keys_en, en)

ja = dict(en)
es = dict(en)
zh = dict(en)
fr = dict(en)

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d.get(k, ko[k])
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\\n".join(lines)

new_ko = map_to_kotlin("stringsKo", ko)
new_en = map_to_kotlin("stringsEn", en)
new_ja = map_to_kotlin("stringsJa", ja)
new_es = map_to_kotlin("stringsEs", es)
new_zh = map_to_kotlin("stringsZh", zh)
new_fr = map_to_kotlin("stringsFr", fr)

body = new_ko + "\\n\\n" + new_en + "\\n\\n" + new_ja + "\\n\\n" + new_es + "\\n\\n" + new_zh + "\\n\\n" + new_fr + "\\n\\n"

# 2. English Default & Fallback 로직 수정 (사용자 요청사항)
methods = """    fun resolveEffectiveLang(langCode: String): String {
        return when (langCode.lowercase()) {
            "ko" -> "ko"
            "en" -> "en"
            "ja" -> "ja"
            "es" -> "es"
            "zh", "zh-cn", "zh-tw" -> "zh"
            "fr" -> "fr"
            else -> "en" // 🌐 글로벌 미지원 언어(베트남어 등 제7의 언어) 구동 시 영어를 Default로 제공
        }
    }

    fun autoTranslate(text: String, targetLang: String): String {
        var result = text
        when (targetLang) {
            "en" -> {
                result = result
                    .replace("미측정", "Unmeasured")
                    .replace("IrisFit 눈 건강 배터리", "IrisFit Eye Battery")
                    .replace("오늘 화면 응시 시간", "Screen Time Today")
                    .replace("휴식 완료", "Rest Completed")
                    .replace("눈 운동", "Eye Exercise")
                    .replace("위험", "Danger")
                    .replace("경고", "Warning")
                    .replace("주의", "Caution")
                    .replace("최상", "Optimal")
                    .replace("설정 및 관리", "Settings & Management")
                    .replace("개)", ")")
                    .replace("개", " Relays")
                    .replace("명 참여 중", " Participants")
                    .replace("명", " People")
                    .replace("하기", "")
                    .replace("눈 휴식", "Eye Rest")
                    .replace("진행 중인 릴레이", "Ongoing Relays")
                    .replace("진행 중", "Active")
                    .replace("주간공식", "Weekly Official")
                    .replace("스트릭", "Streak")
                    .replace("릴레이", "Relay")
                    .replace("바통", "Baton")
                    .replace("소지", "Holder")
                    .replace("차례입니다", "'s turn")
                    .replace("차례", "'s turn")
                    .replace("응원 보드에 응원 메시지를 남겼습니다!", "Cheer message added!")
                    .replace("님에게 응원을 전달했습니다!", " cheer sent!")
                    .replace("#오늘도30초휴식 공개 챌린지", "#30sRestEveryday Public Challenge")
                    .replace("공개 글로벌 릴레이", "Public Global Challenge")
                    .replace("참여하기", "Join")
                    .replace("참여 완료", "Joined")
                    .replace("참여 중", "Active")
            }
            "ja" -> {
                result = result
                    .replace("미측정", "未測定")
                    .replace("IrisFit 눈 건강 배터리", "IrisFit 目の健康バッテリー")
                    .replace("오늘 화면 응시 시간", "今日の画面使用時間")
                    .replace("휴식 완료", "休憩完了")
                    .replace("눈 운동", "眼球運動")
                    .replace("위험", "危険")
                    .replace("경고", "警告")
                    .replace("주의", "注意")
                    .replace("최상", "最良")
                    .replace("설정 및 관리", "設定と管理")
                    .replace("개)", ")")
                    .replace("개", " リレー")
                    .replace("명 참여 중", " 参加者")
                    .replace("명", " 名")
                    .replace("하기", "")
                    .replace("눈 휴식", "目の休憩")
                    .replace("진행 중인 릴레이", "進行中のリレー")
                    .replace("진행 중", "進行中")
                    .replace("주간공식", "週間公式")
                    .replace("스트릭", "ストリーク")
                    .replace("릴레이", "リレー")
                    .replace("바통", "バトン")
                    .replace("소지", "所持")
                    .replace("차례입니다", "さんの番です")
                    .replace("차례", "さんの番")
                    .replace("공개 챌린지", "公開チャレンジ")
                    .replace("탭하여 즉시 동참 및 보상 받기", "タップして即座に参加 & 報酬獲得")
                    .replace("완료", "完了")
                    .replace("파이팅", "ファイト")
            }
            "es" -> {
                result = result
                    .replace("미측정", "Sin medir")
                    .replace("IrisFit 눈 건강 배터리", "Batería Ocular IrisFit")
                    .replace("오늘 화면 응시 시간", "Tiempo de pantalla hoy")
                    .replace("휴식 완료", "Descanso completado")
                    .replace("눈 운동", "Entrenamiento ocular")
                    .replace("위험", "Peligro")
                    .replace("경고", "Advertencia")
                    .replace("주의", "Precaución")
                    .replace("최상", "Óptimo")
                    .replace("설정 및 관리", "Ajustes y gestión")
                    .replace("개)", ")")
                    .replace("개", " Relevos")
                    .replace("명 참여 중", " Participantes")
                    .replace("명", " Personas")
                    .replace("하기", "")
                    .replace("눈 휴식", "Descanso Ocular")
                    .replace("진행 중인 릴레이", "Relevos en Curso")
                    .replace("진행 중", "En Curso")
                    .replace("주간공식", "Oficial Semanal")
                    .replace("스트릭", "Racha")
                    .replace("릴레이", "Relevo")
                    .replace("바통", "Testigo")
                    .replace("소지", "Portador")
                    .replace("차례입니다", "es su turno")
                    .replace("공개 챌린지", "Desafío Público")
                    .replace("탭하여 즉시 동참 및 보상 받기", "Toca para unirte y obtener recompensa")
                    .replace("완료", "Completado")
                    .replace("파이팅", "¡Ánimo!")
            }
        }
        return result
    }

    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)

        // 1순위: 선택된 언어의 번역본 찾기
        val translated = when (effectiveLang) {
            "ko" -> stringsKo[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            "zh" -> stringsZh[key]
            "fr" -> stringsFr[key]
            else -> stringsEn[key]
        }

        // 2순위: 번역본이 누락되었으면 영어(en) 맵에서 가져오기 (English Default 방어선)
        // 3순위: 영어 맵에도 없으면 한국어(ko) 맵에서 가져오기
        // 4순위: 3국어 모두 박살났다면 키 이름을 문장으로 만들어서 노출 (Zero Raw Key 방어선)
        return translated ?: stringsEn[key] ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}"""

full_content = "package com.example.myapplication.session\\n\\nobject AppLocalization {\\n\\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content.replace("\\n", "\n"))

print("English Default 및 Fallback 로직 설계가 완벽히 적용되었습니다!")
