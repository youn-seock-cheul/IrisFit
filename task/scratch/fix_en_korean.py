import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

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

# English translations for newly merged UI keys that currently hold Korean
en_translations = {
    "history_card_title": "Eye Health Timeline",
    "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30-min battery state trend",
    "history_danger_callout_fmt": "⚠️ Based on %s, fatigue is warned at %s level. Please increase rest time (%s)!",
    "metric_today_rest": "Today's Rest",
    "fmt_rests_exercises": "%d times (%ds)",
    "metric_monthly_streak": "Streak",
    "fmt_streak_days": "%d days",
    "metric_total_training": "Total Gym",
    "fmt_activities": "%d times",
    "goals_header": "Today's Eye Health Goals",
    "goals_sub": "Progress based on saved completion records",
    "goals_current_challenging_fmt": "Current goals (%d)",
    "goal_view_all": "View All →",
    "goal_modal_title": "Today's Eye Health Goals",
    "goal_achieved": "Achieved",
    "goal_status_in_progress": "In Progress",
    "goal_streak_progress": "%d consecutive days",
    "goal_lvl_1_title": "Lv.1 Intro: Maintain Eye Battery 50%+",
    "goal_lvl_1_desc": "Keep your eye health battery at 50% or higher today.",
    "goal_lvl_2_title": "Lv.2 Basic: 1 Eye Rest Today (30s)",
    "goal_lvl_2_desc": "Complete at least one 30-second eye rest today.",
    "goal_lvl_3_title": "Lv.3 Beginner: 3-Day Rest Streak",
    "goal_lvl_3_desc": "Take 30s eye rests 3 days in a row.",
    "goal_lvl_4_title": "Lv.4 Intermediate: Complete Eye Training 1x",
    "goal_lvl_4_desc": "Complete Focus Shift or Smooth Pursuit training once.",
    "goal_lvl_5_title": "Lv.5 Advanced: Keep Eye Battery 70%+",
    "goal_lvl_5_desc": "Maintain a fresh 70%+ eye battery today.",
    "goal_lvl_6_title": "Lv.6 Skilled: 3 Eye Rests Today",
    "goal_lvl_6_desc": "Complete three 30s eye rests today.",
    "goal_lvl_7_title": "Lv.7 Master: 7-Day Rest Streak",
    "goal_lvl_7_desc": "Maintain your eye rest streak for a full week.",
    "goal_lvl_8_title": "Lv.8 Expert: 3-Day Training Streak",
    "goal_lvl_8_desc": "Complete eye training 3 days in a row.",
    "goal_lvl_9_title": "Lv.9 Professional: Reach 85%+ Eye Battery",
    "goal_lvl_9_desc": "Bring your eye health battery to optimal condition.",
    "goal_lvl_10_title": "Lv.10 Champion: 30-Day Wellness Challenge",
    "goal_lvl_10_desc": "Maintain eye rest and training habits for a full month.",
    "health_hydration_summary": "Hydration logic (%d) - Starting %d%%",
    "health_caffeine_summary": "Caffeine tracking (%d mg) - %d%%",
    "battery_card_sub": "Daily Condition Tracker",
    "camera_exam_btn_cancel": "Cancel",
    "camera_exam_btn_close": "Close",
    "camera_exam_btn_finish_ok": "Finish",
    "camera_exam_btn_see_here": "Look Here",
    "camera_exam_btn_start": "Start",
    "camera_exam_btn_test_start": "Begin Test",
    "camera_exam_card_sub": "Clinical Self-Test",
    "camera_exam_dialog_title": "Distance Self-Check",
    "camera_exam_distance_optimal": "Distance Optimal",
    "camera_exam_face_not_detected": "Face not detected",
    "camera_exam_face_prompt": "Please position your face",
    "camera_exam_guide_note": "Follow on-screen instructions",
    "camera_exam_optotype_instruction": "Indicate opening direction",
    "camera_exam_perm_btn": "Grant Permission",
    "camera_exam_perm_desc": "Camera access required",
    "camera_exam_perm_title": "Camera Permission Needed",
    "camera_exam_result_acuity_fmt": "Estimated Acuity: %s",
    "camera_exam_result_disclaimer": "Not a medical diagnosis",
    "camera_exam_result_score_fmt": "Score: %d / 10",
    "camera_exam_result_title": "Self-Check Result",
    "camera_exam_testing_step_fmt": "Step %d / %d",
    "cheer_action_boost": "Boost",
    "cheer_action_poke": "Poke",
    "cheer_card4_title": "Cheer History",
    "cheer_inbox_header": "Inbox",
    "cheer_msg_fmt": "%s cheered for you!",
    "cheer_outbox_header": "Outbox",
    "cheer_received_empty": "No received cheers.",
    "cheer_status_online": "Online",
    "cheer_streak_fmt": "Cheer Streak: %d days",
    "fatigue_alert_dialog_title": "Fatigue Warning",
    "fatigue_alert_rest_btn": "Rest Now",
    "fatigue_alert_snooze_btn": "Snooze",
    "focus_card_title": "Focus Shift",
    "global_cheer_board_title": "Global Cheer Board",
    "gym_mode_custom": "Custom Training",
    "home_card_cheer": "Cheer Relay",
    "lounge_board_title": "Pro Lounge Board",
    "nav_pro_lounge": "Pro Lounge",
    "profile_edit_btn": "Edit Profile",
    "profile_nickname_hint": "Nickname",
    "profile_save_btn": "Save Profile",
    "pursuit_card_title": "Smooth Pursuit",
    "settings_about": "About",
    "settings_account": "Account",
    "settings_data_sync": "Data Sync",
    "settings_debug": "Debug",
    "settings_theme": "Theme",
    "snowman_builder_title": "Snowman Builder",
    "snowman_btn_add_snow": "Add Snow",
    "snowman_btn_reset": "Reset",
    "snowman_level_fmt": "Level %d",
    "snowman_stage_1": "Stage 1",
    "snowman_stage_2": "Stage 2",
    "snowman_stage_3": "Stage 3",
    "snowman_stage_4": "Stage 4",
    "snowman_stage_5": "Stage 5",
    "widget_update_btn": "Update",
    "widget_state_fmt": "Battery: %d%%",
    "widget_cheer_btn": "Send Cheer",
    "widget_battery_title": "Eye Battery",
    "plan_host_badge": "Host",
    "pro_status_header": "Pro Status",
    "pro_host_active": "Pro Active (Host)",
    "care_settings_title": "Care Settings",
    "care_minutes": "Minutes",
    "care_hours_default": "Hours",
    "care_interval": "Care Interval",
    "care_hours": "Hours"
}

# Apply english fallback where korean is present
for k in en.keys():
    if k in en_translations:
        en[k] = en_translations[k]
        ja[k] = en_translations[k]
        es[k] = en_translations[k]
    elif re.search(r'[\uAC00-\uD7A3]', en[k]):
        # Strip korean if we didn't map it directly, just use the key name as English fallback
        fallback = k.replace('_', ' ').capitalize()
        en[k] = fallback
        ja[k] = fallback
        es[k] = fallback

# Check missing english formats (like fmt strings that need %d)
for k, v in ko.items():
    if "%d" in v and "%d" not in en[k]:
        en[k] = en[k] + " %d"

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
new_zh = map_to_kotlin("stringsZh", dict(en))
new_fr = map_to_kotlin("stringsFr", dict(en))

body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Fixed Korean string leakage in English/Ja/Es/Zh/Fr maps!")
