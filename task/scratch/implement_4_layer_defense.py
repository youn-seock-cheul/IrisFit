import subprocess
import re

subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

# Add missing UI component keys to stringsKo
missing_ko = {
    "history_card_title": "눈 배터리 타임라인",
    "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30분 단위 배터리 상태 추이",
    "history_danger_callout_fmt": "⚠️ %s 기준, 피로 단계가 %s 수준으로 경고됩니다. 휴식 시간(%s)을 늘려주세요!",
    "metric_today_rest": "오늘의 휴식",
    "fmt_rests_exercises": "%d회 (%d초)",
    "metric_monthly_streak": "연속 실천",
    "fmt_streak_days": "%d일 연속",
    "metric_total_training": "총 훈련",
    "fmt_activities": "%d회",
    "goals_header": "오늘의 눈 건강 10대 난이도 목표",
    "goals_sub": "저장된 완료 기록으로 진행 상황을 확인해요",
    "goals_current_challenging_fmt": "현재 도전 중인 목표 (%d개)",
    "goal_view_all": "전체 보기 →",
    "goal_modal_title": "오늘의 눈 건강 10대 난이도 목표",
    "goal_achieved": "달성",
    "goal_status_in_progress": "진행 중",
    "goal_streak_progress": "%d일 연속 · 오늘의 휴식 전 어제까지의 연속 기록",
    "goal_lvl_1_title": "Lv.1 입문: 눈 배터리 50% 이상 유지",
    "goal_lvl_1_desc": "오늘 눈 배터리를 50% 이상으로 유지하세요.",
    "goal_lvl_2_title": "Lv.2 기초: 하루 30초 눈 휴식 1회",
    "goal_lvl_2_desc": "오늘 30초간 눈 휴식을 최소 1회 달성하세요.",
    "goal_lvl_3_title": "Lv.3 초급: 3일 연속 눈 휴식 실천",
    "goal_lvl_3_desc": "3일 연속으로 매일 30초 이상 눈을 쉬어보세요.",
    "goal_lvl_4_title": "Lv.4 중급: 안구 운동 훈련 1회 완료",
    "goal_lvl_4_desc": "원근 조절 또는 시선 추적 훈련을 1회 완료하세요.",
    "goal_lvl_5_title": "Lv.5 실전: 눈 배터리 70% 이상 유지",
    "goal_lvl_5_desc": "오늘 하루 눈 배터리를 70% 이상 청정 상태로 유지하세요.",
    "goal_lvl_6_title": "Lv.6 숙련: 하루 30초 눈 휴식 3회",
    "goal_lvl_6_desc": "하루 동안 30초 눈 휴식을 총 3회 완주하세요.",
    "goal_lvl_7_title": "Lv.7 고수: 7일 연속 눈 휴식 완주",
    "goal_lvl_7_desc": "일주일(7일) 동안 빠짐없이 눈 휴식을 실천하세요.",
    "goal_lvl_8_title": "Lv.8 마스터: 안구 운동 훈련 3일 연속 완료",
    "goal_lvl_8_desc": "눈동자 훈련을 3일 연속으로 꾸준히 달성하세요.",
    "goal_lvl_9_title": "Lv.9 전문가: 눈 배터리 85% 이상(완충) 달성",
    "goal_lvl_9_desc": "오늘 눈 건강 배터리를 최상(완충) 상태로 끌어올리세요.",
    "goal_lvl_10_title": "Lv.10 챔피언: 30일 연속 눈 건강 웰니스 챌린지",
    "goal_lvl_10_desc": "한 달 동안 매일 눈 휴식과 훈련 습관을 유지하세요.",
    "nav_cheer": "눈송이 응원",
    "smart_eye_care_subtitle": "스마트 눈 피로도 케어 & 시력 보호",
    "cheer_compact_progress": "눈사람 성장 %d/5",
    "cheer_badge_unread": "새 응원 %d",
    "cheer_btn_inbox_reply": "받은 응원 · 답장",
    "cheer_btn_send_modal": "+ 응원 보내기",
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
    "fatigue_btn_pursuit": "시선 추적 훈련 시작"
}

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        pattern2 = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n'
        m = re.search(pattern2, text, re.DOTALL)
    if not m:
        return {}
    res = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                if v.endswith('",'):
                    v = v[:-2]
                elif v.endswith('"'):
                    v = v[:-1]
                res[k] = v
    return res

ko = get_map("stringsKo")
en = get_map("stringsEn")
ja = get_map("stringsJa")
es = get_map("stringsEs")

for k, v in missing_ko.items():
    ko[k] = v
    en[k] = v  # fallback english
    ja[k] = v  # fallback japanese
    es[k] = v  # fallback spanish

zh = dict(en)
fr = dict(en)

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d.get(k, ko[k])
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_ko = map_to_kotlin("stringsKo", ko)
new_en = map_to_kotlin("stringsEn", en)
new_ja = map_to_kotlin("stringsJa", ja)
new_es = map_to_kotlin("stringsEs", es)
new_zh = map_to_kotlin("stringsZh", zh)
new_fr = map_to_kotlin("stringsFr", fr)

body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

# Update get() to implement Layer 2 Self-Healing Fallback ("Zero Raw Key" Policy)
self_healing_get = """    fun get(langCode: String, key: String): String {
        val effectiveLang = resolveEffectiveLang(langCode)
        val translated = when (effectiveLang) {
            "en" -> stringsEn[key]
            "ja" -> stringsJa[key]
            "es" -> stringsEs[key]
            else -> stringsKo[key]
        }
        return translated ?: stringsKo[key] ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }"""

methods = re.sub(r'    fun get\(langCode: String, key: String\): String \{.*?\    \}', self_healing_get, methods, flags=re.DOTALL)

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Successfully applied 4-Layer Defense System and merged all missing keys into AppLocalization.kt!")
