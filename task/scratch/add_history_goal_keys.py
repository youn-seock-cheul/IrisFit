import subprocess

# 1. Checkout clean base from 3efee13
subprocess.run(["git", "checkout", "3efee13", "--", "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"], check=True)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

history_goals_ko = """        "history_card_title" to "눈 배터리 타임라인",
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
"""

history_goals_en = """        "history_card_title" to "Eye Health Timeline",
        "timeline_card_sub_fmt" to "00:00 ~ %s (%s) 30-min battery state trend",
        "history_danger_callout_fmt" to "⚠️ Based on %s, fatigue is warned at %s level. Please increase rest time (%s)!",
        "metric_today_rest" to "Today's Rest",
        "fmt_rests_exercises" to "%d times (%ds)",
        "metric_monthly_streak" to "Streak",
        "fmt_streak_days" to "%d days",
        "metric_total_training" to "Total Gym",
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
        "goal_lvl_4_title" to "Lv.4 Intermediate: Complete Eye Training 1x",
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
"""

# Insert history_goals_ko into stringsKo before stringsEn
idx_en = text.find("internal val stringsEn = mapOf(")
sub_ko = text[:idx_en]
last_paren_ko = sub_ko.rfind(")")
text = text[:last_paren_ko] + ",\n" + history_goals_ko + "    " + text[last_paren_ko:]

# Insert history_goals_en into stringsEn before stringsJa
idx_ja = text.find("internal val stringsJa = mapOf(")
sub_en = text[:idx_ja]
last_paren_en = sub_en.rfind(")")
text = text[:last_paren_en] + ",\n" + history_goals_en + "    " + text[last_paren_en:]

# Insert into stringsJa and stringsEs
idx_es = text.find("internal val stringsEs = mapOf(")
sub_ja = text[:idx_es]
last_paren_ja = sub_ja.rfind(")")
text = text[:last_paren_ja] + ",\n" + history_goals_en + "    " + text[last_paren_ja:]

idx_end = text.find("    fun resolveEffectiveLang")
sub_es = text[:idx_end]
last_paren_es = sub_es.rfind(")")
text = text[:last_paren_es] + ",\n" + history_goals_en + "    " + text[last_paren_es:]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(text)

print("Added missing UI history and goal keys successfully!")
