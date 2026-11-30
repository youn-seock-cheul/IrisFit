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

additions = {
    "ko": {
        "battery_card_sub_no_health": "화면 사용시간과 기기 자세로 눈 피로도를 연산합니다.",
        "goal_modal_title": "오늘의 눈 건강 10대 난이도 목표",
        "goal_status_in_progress": "진행 중",
        "goal_view_all": "10개 목표 전체 보기 ➔",
        "pro_status_header": "현재 나의 구독 상태",
        "pro_features_title": "Pro 회원 전용 4대 핵심 혜택",
        "pro_share_system_title": "1:4 동반자 공유 패스 시스템",
        "pro_host_active": "Pro 방장 결제 중 (동반자 3명 공유)",
        "pro_member_active": "Pro 멤버 이용 중 (방장 상속)"
    },
    "en": {
        "battery_card_sub_no_health": "Calculates eye fatigue based on screen time and device posture.",
        "goal_modal_title": "10 Daily Eye Health Goals",
        "goal_status_in_progress": "In Progress",
        "goal_view_all": "View All 10 Goals ➔",
        "pro_status_header": "My Current Subscription",
        "pro_features_title": "4 Core Pro Member Benefits",
        "pro_share_system_title": "1:4 Companion Share Pass",
        "pro_host_active": "Pro Host Active (Shares with 3 companions)",
        "pro_member_active": "Pro Member Active (Inherited from Host)"
    },
    "ja": {
        "battery_card_sub_no_health": "画面使用時間と姿勢で目の疲労度を計算します。",
        "goal_modal_title": "本日の目の健康10大難易度目標",
        "goal_status_in_progress": "進行中",
        "goal_view_all": "10の目標をすべて見る ➔",
        "pro_status_header": "現在のサブスクリプション状態",
        "pro_features_title": "Pro会員専用4大核心特典",
        "pro_share_system_title": "1:4 同伴共有パスシステム",
        "pro_host_active": "Pro ホスト利用中（同伴者3人共有）",
        "pro_member_active": "Pro メンバー利用中（ホスト継承）"
    },
    "es": {
        "battery_card_sub_no_health": "Calcula la fatiga ocular según el tiempo de pantalla y la postura.",
        "goal_modal_title": "10 Objetivos de Salud Ocular del Día",
        "goal_status_in_progress": "En progreso",
        "goal_view_all": "Ver los 10 objetivos ➔",
        "pro_status_header": "Mi estado de suscripción",
        "pro_features_title": "4 Beneficios clave de Pro",
        "pro_share_system_title": "Sistema de pase compartido 1:4",
        "pro_host_active": "Pro Anfitrión Activo (Comparte con 3 compañeros)",
        "pro_member_active": "Pro Miembro Activo (Heredado de Anfitrión)"
    },
    "zh": {
        "battery_card_sub_no_health": "基于屏幕使用时间和设备姿势计算用眼疲劳度。",
        "goal_modal_title": "今日眼健康10大难度目标",
        "goal_status_in_progress": "进行中",
        "goal_view_all": "查看全部10个目标 ➔",
        "pro_status_header": "当前我的订阅状态",
        "pro_features_title": "Pro会员专属4大核心权益",
        "pro_share_system_title": "1:4 同伴共享通行证系统",
        "pro_host_active": "Pro 房主正生效（可共享3位同伴）",
        "pro_member_active": "Pro 会员生效中（继承自房主）"
    },
    "fr": {
        "battery_card_sub_no_health": "Calcule la fatigue oculaire selon le temps d'écran et la posture.",
        "goal_modal_title": "10 objectifs de santé oculaire du jour",
        "goal_status_in_progress": "En cours",
        "goal_view_all": "Voir les 10 objectifs ➔",
        "pro_status_header": "Mon statut d'abonnement",
        "pro_features_title": "4 Avantages exclusifs Pro",
        "pro_share_system_title": "Système de pass partagé 1:4",
        "pro_host_active": "Pro Hôte Actif (Partagé avec 3 compagnons)",
        "pro_member_active": "Pro Membre Actif (Hérité de l'hôte)"
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in additions[lang_key].items():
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

body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Added audit keys to AppLocalization.kt successfully!")
