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
        "cheer_cooldown_badge_fmt": "%ds 대기 중",
        "cheer_ready_badge": "눈송이 보낼 수 있음",
        "cheer_sent_count_badge_fmt": "오늘 %d개 보냄"
    },
    "en": {
        "cheer_cooldown_badge_fmt": "%ds Cooldown",
        "cheer_ready_badge": "Ready to Send",
        "cheer_sent_count_badge_fmt": "%d Sent Today"
    },
    "ja": {
        "cheer_cooldown_badge_fmt": "%ds 待機中",
        "cheer_ready_badge": "雪の結晶送信可能",
        "cheer_sent_count_badge_fmt": "本日%d個送信"
    },
    "es": {
        "cheer_cooldown_badge_fmt": "%ds En espera",
        "cheer_ready_badge": "Listo para enviar",
        "cheer_sent_count_badge_fmt": "%d Enviados hoy"
    },
    "zh": {
        "cheer_cooldown_badge_fmt": "%ds 等待中",
        "cheer_ready_badge": "可发送雪花",
        "cheer_sent_count_badge_fmt": "今日已发 %d 个"
    },
    "fr": {
        "cheer_cooldown_badge_fmt": "%ds Attente",
        "cheer_ready_badge": "Prêt à envoyer",
        "cheer_sent_count_badge_fmt": "%d Envoyés aujourd'hui"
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

print("Injected circle keys into AppLocalization.kt successfully!")
