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
        "smart_eye_care_subtitle": "스마트 눈 피로도 케어 & 시력 보호",
        "cheer_compact_progress": "눈사람 성장 %d/5",
        "cheer_badge_unread": "새 응원 %d",
        "cheer_btn_inbox_reply": "받은 응원 · 답장",
        "cheer_btn_send_modal": "+ 응원 보내기",
        "cheer_dialog_inbox_title": "받은 응원 및 1탭 답장",
        "cheer_dialog_send_title": "따뜻한 눈송이 응원 보내기",
        "cheer_reward_bonus_toast": "🎉 눈사람 100% 완성! 눈 건강 배터리 +15% 보너스가 충전되었습니다!"
    },
    "en": {
        "smart_eye_care_subtitle": "Smart Eye Fatigue Care & Vision Protection",
        "cheer_compact_progress": "Snowman %d/5",
        "cheer_badge_unread": "New %d",
        "cheer_btn_inbox_reply": "Inbox & Reply",
        "cheer_btn_send_modal": "+ Send Cheer",
        "cheer_dialog_inbox_title": "Received Cheer & Quick Reply",
        "cheer_dialog_send_title": "Send Warm Snowflake Cheer",
        "cheer_reward_bonus_toast": "🎉 Snowman completed! Eye Health Battery +15% bonus charged!"
    },
    "ja": {
        "smart_eye_care_subtitle": "スマート目の疲労ケア＆視力保護",
        "cheer_compact_progress": "雪だるま %d/5",
        "cheer_badge_unread": "新着 %d",
        "cheer_btn_inbox_reply": "受信箱・返信",
        "cheer_btn_send_modal": "+ 応援を送る",
        "cheer_dialog_inbox_title": "受信した応援とワンタップ返信",
        "cheer_dialog_send_title": "温かい雪の結晶の応援を送る",
        "cheer_reward_bonus_toast": "🎉 雪だるま完成！目の健康バッテリー +15% ボーナスチャージ完了！"
    },
    "es": {
        "smart_eye_care_subtitle": "Cuidado de fatiga ocular y protección visual",
        "cheer_compact_progress": "Muñeco %d/5",
        "cheer_badge_unread": "Nuevo %d",
        "cheer_btn_inbox_reply": "Bandeja y respuesta",
        "cheer_btn_send_modal": "+ Enviar ánimo",
        "cheer_dialog_inbox_title": "Ánimo recibido y respuesta rápida",
        "cheer_dialog_send_title": "Enviar copo de nieve de ánimo",
        "cheer_reward_bonus_toast": "🎉 ¡Muñeco completado! ¡Batería ocular +15% de bonificación!"
    },
    "zh": {
        "smart_eye_care_subtitle": "智能眼疲劳护理与视力保护",
        "cheer_compact_progress": "雪人进度 %d/5",
        "cheer_badge_unread": "新鼓励 %d",
        "cheer_btn_inbox_reply": "收件箱 · 回复",
        "cheer_btn_send_modal": "+ 发送鼓励",
        "cheer_dialog_inbox_title": "收到的鼓励与快捷回复",
        "cheer_dialog_send_title": "发送温暖雪花鼓励",
        "cheer_reward_bonus_toast": "🎉 雪人完成！眼健康电量 +15% 奖励已充能！"
    },
    "fr": {
        "smart_eye_care_subtitle": "Soin intelligent de la fatigue visuelle & protection",
        "cheer_compact_progress": "Bonhomme %d/5",
        "cheer_badge_unread": "Nouveau %d",
        "cheer_btn_inbox_reply": "Boîte & Réponse",
        "cheer_btn_send_modal": "+ Envoyer",
        "cheer_dialog_inbox_title": "Encouragement reçu & Réponse rapide",
        "cheer_dialog_send_title": "Envoyer un flocon chaleureux",
        "cheer_reward_bonus_toast": "🎉 Bonhomme complété ! Bonus de batterie oculaire +15% !"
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

print("Injected compact cheer keys into AppLocalization.kt successfully!")
