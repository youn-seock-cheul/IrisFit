import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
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
zh = get_map("stringsZh")
fr = get_map("stringsFr")

care_additions = {
    "ko": {
        "care_settings_title": "조용한 휴식 알림",
        "care_notifications_disabled": "시스템 알림이 꺼져 있어 휴식 알림을 받을 수 없습니다.",
        "care_open_notification_settings": "알림 설정 열기",
        "care_interval": "알림 주기",
        "care_minutes": "%d분마다",
        "care_hours": "알림 시간대",
        "care_hours_default": "기본 시간대 (09:00~21:00)",
        "care_hours_workday": "근무 시간대 (09:00~18:00)",
        "care_hours_all": "24시간 상시",
        "care_settings_description": "설정한 시간대에 주기적으로 눈 휴식 안내 알림을 보내 드립니다."
    },
    "en": {
        "care_settings_title": "Quiet Rest Reminder",
        "care_notifications_disabled": "System notifications disabled; rest reminders cannot be sent.",
        "care_open_notification_settings": "Open Notification Settings",
        "care_interval": "Reminder Interval",
        "care_minutes": "Every %d min",
        "care_hours": "Active Hours",
        "care_hours_default": "Standard Hours (09:00~21:00)",
        "care_hours_workday": "Work Hours (09:00~18:00)",
        "care_hours_all": "24 Hours Always",
        "care_settings_description": "Sends periodic eye rest reminders during your active hours."
    },
    "ja": {
        "care_settings_title": "静かな休憩リマインダー",
        "care_notifications_disabled": "通知がオフのため、休憩リマインダーを受信できません。",
        "care_open_notification_settings": "通知設定を開く",
        "care_interval": "リマインダー周期",
        "care_minutes": "%d分ごと",
        "care_hours": "通知時間帯",
        "care_hours_default": "標準時間帯 (09:00~21:00)",
        "care_hours_workday": "勤務時間帯 (09:00~18:00)",
        "care_hours_all": "24時間常時",
        "care_settings_description": "設定した時間帯に定期的に目の休憩通知をお届けします。"
    },
    "es": {
        "care_settings_title": "Recordatorio de descanso silencioso",
        "care_notifications_disabled": "Notificaciones desactivadas; no se recibirán recordatorios.",
        "care_open_notification_settings": "Abrir ajustes de notificaciones",
        "care_interval": "Intervalo de recordatorio",
        "care_minutes": "Cada %d min",
        "care_hours": "Horas activas",
        "care_hours_default": "Horas estándar (09:00~21:00)",
        "care_hours_workday": "Horario de trabajo (09:00~18:00)",
        "care_hours_all": "24 Horas siempre",
        "care_settings_description": "Envía recordatorios periódicos de descanso ocular durante las horas activas."
    },
    "zh": {
        "care_settings_title": "护眼休息提醒",
        "care_notifications_disabled": "系统通知已关闭，无法接收休息提醒。",
        "care_open_notification_settings": "打开通知设置",
        "care_interval": "提醒周期",
        "care_minutes": "每%d分钟",
        "care_hours": "提醒时间段",
        "care_hours_default": "标准时间段 (09:00~21:00)",
        "care_hours_workday": "工作时间段 (09:00~18:00)",
        "care_hours_all": "24小时全天",
        "care_settings_description": "将在设置的时间段内定期发送护眼休息提醒。"
    },
    "fr": {
        "care_settings_title": "Rappel de pause silencieuse",
        "care_notifications_disabled": "Notifications désactivées ; les rappels ne peuvent être envoyés.",
        "care_open_notification_settings": "Ouvrir les réglages de notification",
        "care_interval": "Intervalle de rappel",
        "care_minutes": "Toutes les %d min",
        "care_hours": "Heures d'activation",
        "care_hours_default": "Heures standard (09:00~21:00)",
        "care_hours_workday": "Heures de travail (09:00~18:00)",
        "care_hours_all": "24h/24 Toujours",
        "care_settings_description": "Envoie des rappels réguliers de pause oculaire pendant les heures d'activation."
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in care_additions[lang_key].items():
        d[k] = v

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d[k]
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

# Write updated AppLocalization.kt
body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

# Preserve resolveEffectiveLang and get methods
pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Added 10 care_ keys to all 6 languages in AppLocalization.kt successfully!")
