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
        "cheer_viral_share_btn": "⛄ 내 눈사람에 눈 보태주기 (친구 초대)",
        "cheer_viral_share_msg": "%s님의 눈사람이 %d%% 완성되었어요! ❄️ 눈송이를 보내 눈사람을 완성해 주세요",
        "cheer_reaction_thanks": "❤️ 고마워",
        "cheer_reaction_rest": "☕ 눈 쉴게",
        "cheer_reaction_strength": "💪 힘내자",
        "cheer_reply_hint": "따뜻한 한마디 답장하기 (최대 30자)...",
        "cheer_mutual_reward_toast": "🎉 눈사람 5/5 완성! 나와 친구에게 각각 눈 배터리 +15% 보너스가 지급되었습니다!"
    },
    "en": {
        "cheer_viral_share_btn": "⛄ Help Build My Snowman (Invite Friends)",
        "cheer_viral_share_msg": "%s's snowman is %d%% complete! ❄️ Send a snowflake to help finish it",
        "cheer_reaction_thanks": "❤️ Thanks",
        "cheer_reaction_rest": "☕ Resting",
        "cheer_reaction_strength": "💪 Stay Strong",
        "cheer_reply_hint": "Quick reply (max 30 chars)...",
        "cheer_mutual_reward_toast": "🎉 Snowman completed! Eye Battery +15% bonus charged for both you and your friend!"
    },
    "ja": {
        "cheer_viral_share_btn": "⛄ 私の雪だるま作りを手伝う（友達招待）",
        "cheer_viral_share_msg": "%sさんの雪だるまが %d%% 完成しました！❄️ 雪の結晶を送って完成させよう",
        "cheer_reaction_thanks": "❤️ ありがとう",
        "cheer_reaction_rest": "☕ 目を休める",
        "cheer_reaction_strength": "💪 ファイト",
        "cheer_reply_hint": "温かい一言を返信 (30文字以内)...",
        "cheer_mutual_reward_toast": "🎉 雪だるま完成！あなたと友達の両方に目の健康バッテリー +15% ボーナス支給完了！"
    },
    "es": {
        "cheer_viral_share_btn": "⛄ Ayúdame a armar mi muñeco (Invitar amigos)",
        "cheer_viral_share_msg": "¡El muñeco de %s está al %d%%! ❄️ Envía un copo de nieve para terminarlo",
        "cheer_reaction_thanks": "❤️ Gracias",
        "cheer_reaction_rest": "☕ Descansando",
        "cheer_reaction_strength": "💪 Ánimo",
        "cheer_reply_hint": "Respuesta rápida (max 30 car.)...",
        "cheer_mutual_reward_toast": "🎉 ¡Muñeco completado! ¡Batería ocular +15% para ti y tu amigo!"
    },
    "zh": {
        "cheer_viral_share_btn": "⛄ 帮我的雪人添雪 (邀请好友)",
        "cheer_viral_share_msg": "%s 的雪人已完成 %d%%！❄️ 发送一片雪花来帮TA完成吧",
        "cheer_reaction_thanks": "❤️ 谢谢",
        "cheer_reaction_rest": "☕ 休息眼睛",
        "cheer_reaction_strength": "💪 加油",
        "cheer_reply_hint": "写一句暖心回复 (最多30字)...",
        "cheer_mutual_reward_toast": "🎉 雪人完成！你和好友都获得了眼健康电量 +15% 奖励！"
    },
    "fr": {
        "cheer_viral_share_btn": "⛄ Aidez-moi à construire mon bonhomme (Inviter)",
        "cheer_viral_share_msg": "Le bonhomme de %s est à %d%% ! ❄️ Envoyez un flocon pour l'aider à le finir",
        "cheer_reaction_thanks": "❤️ Merci",
        "cheer_reaction_rest": "☕ Repos",
        "cheer_reaction_strength": "💪 Courage",
        "cheer_reply_hint": "Réponse rapide (max 30 car.)...",
        "cheer_mutual_reward_toast": "🎉 Bonhomme complété ! Bonus de batterie +15% pour vous et votre ami !"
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

print("Injected viral cheer keys into AppLocalization.kt successfully!")
