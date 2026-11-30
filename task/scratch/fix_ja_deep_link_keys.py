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
        "cheer_share_my_link_btn": "내 응원 초대 링크 공유하기",
        "cheer_recent_friends_header": "최근 응원한 친구:",
        "cheer_search_prefix_hint": "닉네임 입력 (태그# 없이 검색 가능)"
    },
    "en": {
        "cheer_share_my_link_btn": "Share My Cheer Invite Link",
        "cheer_recent_friends_header": "Recent Cheer Friends:",
        "cheer_search_prefix_hint": "Enter nickname (no #tag needed)"
    },
    "ja": {
        "cheer_share_my_link_btn": "応援招待リンクを共有",
        "cheer_recent_friends_header": "最近応援したフレンド:",
        "cheer_search_prefix_hint": "ニックネームを入力（#タグ不要）"
    },
    "es": {
        "cheer_share_my_link_btn": "Compartir mi enlace de invitación",
        "cheer_recent_friends_header": "Amigos recientes:",
        "cheer_search_prefix_hint": "Ingresa apodo (sin #código)"
    },
    "zh": {
        "cheer_share_my_link_btn": "共享我的鼓励邀请链接",
        "cheer_recent_friends_header": "最近鼓励的好友:",
        "cheer_search_prefix_hint": "输入昵称 (无需输入#标签)"
    },
    "fr": {
        "cheer_share_my_link_btn": "Partager mon lien d'invitation",
        "cheer_recent_friends_header": "Amis récents d'encouragement :",
        "cheer_search_prefix_hint": "Entrez un pseudo (sans #code)"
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

print("Injected corrected ja deep link keys into AppLocalization.kt successfully!")
