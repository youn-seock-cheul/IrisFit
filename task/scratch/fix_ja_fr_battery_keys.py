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
        "battery_share_toggle": "내 눈 배터리 상태 친구에게 공유",
        "battery_private_label": "비공개",
        "battery_offline_label": "미접속",
        "cheer_btn_select_user": "선택"
    },
    "en": {
        "battery_share_toggle": "Share My Eye Battery with Friends",
        "battery_private_label": "Private",
        "battery_offline_label": "Offline",
        "cheer_btn_select_user": "Select"
    },
    "ja": {
        "battery_share_toggle": "目のバッテリー状態をフレンドと共有",
        "battery_private_label": "非公開",
        "battery_offline_label": "オフライン",
        "cheer_btn_select_user": "選択"
    },
    "es": {
        "battery_share_toggle": "Compartir mi batería ocular con amigos",
        "battery_private_label": "Privado",
        "battery_offline_label": "Desconectado",
        "cheer_btn_select_user": "Seleccionar"
    },
    "zh": {
        "battery_share_toggle": "向好友共享我的眼电量状态",
        "battery_private_label": "未公开",
        "battery_offline_label": "未在线",
        "cheer_btn_select_user": "选择"
    },
    "fr": {
        "battery_share_toggle": "Partager l'état de ma batterie oculaire avec mes amis",
        "battery_private_label": "Privé",
        "battery_offline_label": "Hors ligne",
        "cheer_btn_select_user": "Choisir"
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

print("Injected corrected ja and fr battery keys into AppLocalization.kt successfully!")
