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
        "nav_cheer": "눈송이 응원",
        "inbox_empty": "아직 도착한 응원이 없어요. 친구에게 눈송이를 보내보세요!",
        "cheer_card_sub": "지인과 따뜻한 눈송이 응원을 주고받아요"
    },
    "en": {
        "nav_cheer": "Cheer",
        "inbox_empty": "No cheers received yet. Send a snowflake to a friend!",
        "cheer_card_sub": "Exchange warm snowflake cheers with friends"
    },
    "ja": {
        "nav_cheer": "応援",
        "inbox_empty": "まだ届いた応援はありません。友達に雪の結晶を送りましょう！",
        "cheer_card_sub": "友達と温かい雪の結晶の応援を送り合おう"
    },
    "es": {
        "nav_cheer": "Ánimo",
        "inbox_empty": "Aún no hay ánimos. ¡Envía un copo de nieve a un amigo!",
        "cheer_card_sub": "Intercambia ánimos con tus amigos"
    },
    "zh": {
        "nav_cheer": "鼓励",
        "inbox_empty": "还没有收到的鼓励。给朋友发一片雪花吧！",
        "cheer_card_sub": "与好友互致温暖的雪花鼓励"
    },
    "fr": {
        "nav_cheer": "Encouragement",
        "inbox_empty": "Aucun encouragement reçu. Envoyez un flocon à un ami !",
        "cheer_card_sub": "Échangez des encouragements chaleureux"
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

print("Injected cheer tab keys into AppLocalization.kt successfully!")
