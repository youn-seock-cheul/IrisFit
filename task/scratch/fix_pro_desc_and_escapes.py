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

# Clean pro_tab_sub
pro_tab_sub_clean = {
    "ko": "눈 건강 배터리, 화면 사용 통계, 눈 휴식, 글로벌 응원 릴레이는 평생 무료입니다.\n설치 후 90일 동안 모든 Pro 기능을 무료로 사용하실 수 있습니다. (남은 체험일: %d일)",
    "en": "Eye Health Battery, screen usage statistics, eye rest, and global cheer relay are free forever.\nEnjoy all Pro features free for 90 days after installation. (%d trial days remaining)",
    "ja": "目のバッテリー、画面使用統計、目の休憩、応援リレーは永久無料です。\nインストール後90日間、全Pro機能を無料でお試しいただけます。（残り体験日数：%d日）",
    "es": "La batería de salud ocular, las estadísticas de uso, el descanso ocular y los ánimos son gratis para siempre.\nDisfruta de Pro gratis durante 90 días tras la instalación. (%d días restantes)",
    "zh": "眼健康电量、屏幕使用统计、护眼休息和雪花鼓励永久免费。\n安装后90天内可免费使用所有Pro功能。（剩余试用天数：%d天）",
    "fr": "La batterie oculaire, les statistiques d'écran, les pauses et les flocons sont gratuits à vie.\nProfitez de toutes les fonctions Pro gratuitement pendant 90 jours. (%d jours d'essai restants)"
}

pro_desc_additions = {
    "ko": {
        "pro_sub_desc_host": "방장 결제로 동반자 3명까지 Pro 기능이 공유되고 있습니다.",
        "pro_sub_desc_member": "방장(%s) 님의 상속 권한으로 Pro 기능을 사용 중입니다.",
        "pro_sub_desc_trial": "설치 후 90일 동안 모든 Pro 기능을 무료로 체험하실 수 있습니다. (남은 체험일: %d일)",
        "pro_sub_desc_expired": "90일 체험이 종료되어 Pro 전용 기능이 잠금 상태입니다. 기본 기능(배터리, 화면 사용, 기본 휴식)은 평생 무료입니다."
    },
    "en": {
        "pro_sub_desc_host": "Host subscription active. Shares Pro features with up to 3 companions.",
        "pro_sub_desc_member": "Using Pro features inherited from Host (%s).",
        "pro_sub_desc_trial": "Enjoy all Pro features free for 90 days after install. (%d days remaining)",
        "pro_sub_desc_expired": "90-day trial has ended. Pro features locked. Basic features remain free forever."
    },
    "ja": {
        "pro_sub_desc_host": "ホスト決済により同伴者3人までPro機能が共有されています。",
        "pro_sub_desc_member": "ホスト（%s）さんの継承権限でPro機能を使用中です。",
        "pro_sub_desc_trial": "インストール後90日間、全Pro機能を無料体験できます。（残り%d日）",
        "pro_sub_desc_expired": "90日間の体験が終了しPro機能がロックされています。基本機能は永久無料です。"
    },
    "es": {
        "pro_sub_desc_host": "Suscripción de anfitrión activa. Comparte Pro con hasta 3 compañeros.",
        "pro_sub_desc_member": "Usando funciones Pro heredadas del Anfitrión (%s).",
        "pro_sub_desc_trial": "Disfruta de Pro gratis durante 90 días. (%d días restantes)",
        "pro_sub_desc_expired": "Prueba de 90 días finalizada. Funciones Pro bloqueadas. Funciones básicas gratis."
    },
    "zh": {
        "pro_sub_desc_host": "房主订阅已生效，已与最多3位同伴共享Pro权益。",
        "pro_sub_desc_member": "正在使用来自房主(%s)继承的Pro权益。",
        "pro_sub_desc_trial": "安装后90天内免费体验所有Pro功能。（剩余体验：%d天）",
        "pro_sub_desc_expired": "90天体验已结束，Pro专属功能已锁定。基础功能永久免费。"
    },
    "fr": {
        "pro_sub_desc_host": "Abonnement hôte actif. Partagé avec jusqu'à 3 compagnons.",
        "pro_sub_desc_member": "Utilisation des fonctions Pro héritées de l'hôte (%s).",
        "pro_sub_desc_trial": "Profitez de toutes les fonctions Pro gratuitement pendant 90j. (%dj restants)",
        "pro_sub_desc_expired": "L'essai de 90j est terminé. Les fonctions Pro sont verrouillées. Fonctions de base gratuites."
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    d["pro_tab_sub"] = pro_tab_sub_clean[lang_key]
    for k, v in pro_desc_additions[lang_key].items():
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

print("Fixed pro_tab_sub escaped newlines and added pro_sub_desc keys successfully!")
