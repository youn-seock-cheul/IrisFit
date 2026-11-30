import re
import os

filepath = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# 1. 맵 텍스트 추출 및 중복 제거
def extract_map(var_name):
    # match map block
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n(?:    internal val|    fun|\n)'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        # Fallback to general end if it's the last map
        pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n'
        m = re.search(pattern, text, re.DOTALL)
        if not m:
            return {}

    res = {}
    # Split by lines and parse
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                # Clean trailing comma and quotes
                if v.endswith('",'):
                    v = v[:-2]
                elif v.endswith('"'):
                    v = v[:-1]

                # 중복 키가 있으면 자연스럽게 나중에 선언된 값(또는 먼저 선언된 값)으로 덮어써서 1개만 남김
                if k not in res:
                    res[k] = v
                else:
                    # 중복 발생. 최신 값을 유지한다고 가정
                    res[k] = v
    return res

ko = extract_map("stringsKo")
en = extract_map("stringsEn")
ja = extract_map("stringsJa")
es = extract_map("stringsEs")
zh = extract_map("stringsZh")
fr = extract_map("stringsFr")

# 2. 강제로 주입해야 하는 정확한 한국어 UI 키 매핑 (사용자 요청 사항 완벽 반영)
target_ko_keys = {
    "history_card_title": "눈 배터리 타임라인",
    "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30분 단위 배터리 상태 추이",
    "history_danger_callout_fmt": "⚠️ %s 기준, 피로 단계가 %s 수준으로 경고됩니다. 휴식 시간(%s)을 늘려주세요!",
    "metric_today_rest": "오늘의 휴식",
    "metric_monthly_streak": "연속 실천",
    "metric_total_training": "총 훈련",
    "fmt_rests_exercises": "%d회 (%d초)",
    "fmt_streak_days": "%d일 연속",
    "fmt_activities": "%d회",
    "goals_current_challenging_fmt": "현재 도전 중인 목표 (%d개)",
    "goal_view_all": "전체 보기 →",
    "goal_lvl_2_title": "Lv.2 기초: 하루 30초 눈 휴식 1회",
    "goal_lvl_3_title": "Lv.3 초급: 3일 연속 눈 휴식 실천",
    "goal_lvl_4_title": "Lv.4 중급: 안구 운동 훈련 1회 완료",
    "goal_status_in_progress": "진행 중",
    "nav_cheer": "눈송이 응원",
    "nav_pro_lounge": "Pro 라운지",
    "nav_home": "홈",
    "nav_gym": "눈동자 훈련",
    "nav_eye_comfort": "화면 편안함",
    "nav_settings": "설정"
}

# 기본 영어 폴백 (포맷 정합성을 위해 %d, %s 포함)
target_en_keys = {
    "history_card_title": "Eye Health Timeline",
    "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30-min trend",
    "history_danger_callout_fmt": "⚠️ At %s, fatigue is %s. Increase rest (%s)!",
    "metric_today_rest": "Today's Rest",
    "metric_monthly_streak": "Streak",
    "metric_total_training": "Total Gym",
    "fmt_rests_exercises": "%d times (%ds)",
    "fmt_streak_days": "%d days",
    "fmt_activities": "%d times",
    "goals_current_challenging_fmt": "Current goals (%d)",
    "goal_view_all": "View All →",
    "goal_lvl_2_title": "Lv.2 Basic: 1 Eye Rest Today (30s)",
    "goal_lvl_3_title": "Lv.3 Beginner: 3-Day Rest Streak",
    "goal_lvl_4_title": "Lv.4 Intermediate: Eye Training 1x",
    "goal_status_in_progress": "In Progress",
    "nav_cheer": "Cheer",
    "nav_pro_lounge": "Pro Lounge",
    "nav_home": "Home",
    "nav_gym": "Eye Training",
    "nav_eye_comfort": "Comfort",
    "nav_settings": "Settings"
}

# 3. 누락된 키 추가 (ko 및 기타 언어 맵 무결성 보장)
for k, v in target_ko_keys.items():
    ko[k] = v
    if k not in en: en[k] = target_en_keys.get(k, v)
    if k not in ja: ja[k] = target_en_keys.get(k, v)
    if k not in es: es[k] = target_en_keys.get(k, v)
    if k not in zh: zh[k] = target_en_keys.get(k, v)
    if k not in fr: fr[k] = target_en_keys.get(k, v)

# 4. 포맷 스트링(%d, %s 등) 갯수가 일치하지 않으면 빌드 에러가 나므로, 방어 코드 적용
fmt_regex = re.compile(r'%[ds]|\%[0-9]+\$[ds]')
for lang_map in [en, ja, es, zh, fr]:
    for k, v_ko in ko.items():
        v_lang = lang_map.get(k, "")
        ko_fmts = fmt_regex.findall(v_ko)
        lang_fmts = fmt_regex.findall(v_lang)
        if len(ko_fmts) != len(lang_fmts):
            # 포맷이 깨지면 강제로 영어 버전으로 교체 (최후의 수단)
            if len(ko_fmts) == len(fmt_regex.findall(en.get(k, ""))):
                lang_map[k] = en[k]
            else:
                # 영어도 안 맞으면 한국어로 통일
                lang_map[k] = v_ko

        # 키 누락 시 안전 장치
        if not v_lang:
            lang_map[k] = en.get(k, v_ko)

def map_to_kotlin(name, d):
    # Kotlin 문자열 생성
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys(): # ko에 있는 키 순서대로 출력 (일관성 유지)
        val = d.get(k, ko[k])
        # 이스케이프 처리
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

# 합치기
pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

full_content = "package com.example.myapplication.session\\n\\nobject AppLocalization {\\n\\n" + body + methods

# Write back
with open(filepath, "w", encoding="utf-8") as out:
    # 파이썬의 \n 처리가 중복되지 않도록 주의
    out.write(full_content.replace("\\n", "\n"))

print(f"Update Complete! Deduped keys and injected required UI keys directly into AppLocalization.kt.")
