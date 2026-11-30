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
        "cheer_card1_title": "3D 눈사람 성장 카드",
        "cheer_card1_guide_btn": "ℹ️ 5단계 안내",
        "cheer_card2_title": "받은 응원 · 1탭 답장",
        "cheer_card3_title": "따뜻한 응원 보내기",
        "snowman_guide_title": "3D 눈사람 5단계 성장 도감",
        "snowman_guide_body": "• 1단계 (바닥 눈덩이): 첫 눈송이 발송 시 생성\n• 2~3단계 (몸통·머리): 차곡차곡 쌓이는 눈사람 실루엣\n• 4단계 (목도리): 따뜻한 겨울 목도리 장착 완료\n• 5단계 (완전체 모자): 100% 완성 시 나와 친구에게 각각 눈 배터리 +15% 쌍방 보상 충전!",
        "cheer_inline_send_btn": "❄️ 따뜻한 눈송이 보내기"
    },
    "en": {
        "cheer_card1_title": "3D Snowman Builder",
        "cheer_card1_guide_btn": "ℹ️ Stage Guide",
        "cheer_card2_title": "Received Cheer & Quick Reply",
        "cheer_card3_title": "Send Warm Cheer",
        "snowman_guide_title": "3D Snowman 5-Stage Guide",
        "snowman_guide_body": "• Stage 1 (Base): Created on first snowflake sent\n• Stages 2-3 (Body & Head): Snowman silhouette grows\n• Stage 4 (Scarf): Warm winter scarf equipped\n• Stage 5 (Complete Hat): 100% completion charges +15% Eye Battery bonus for both you and your friend!",
        "cheer_inline_send_btn": "❄️ Send Snowflake Cheer"
    },
    "ja": {
        "cheer_card1_title": "3D 雪だるまビルダー",
        "cheer_card1_guide_btn": "ℹ️ 5段階ガイド",
        "cheer_card2_title": "受信した応援・ワンタップ返信",
        "cheer_card3_title": "温かい応援を送る",
        "snowman_guide_title": "3D 雪だるま 5段階成長図鑑",
        "snowman_guide_body": "• 1段階 (土台): 最初の雪の送信で生成\n• 2〜3段階 (胴体・頭): 雪だるまのシルエットが成長\n• 4段階 (マフラー): 温かい冬のマフラー装着完了\n• 5段階 (完成形): 100%完成時、あなたと友達の両方に目の健康バッテリー +15% ボーナスチャージ！",
        "cheer_inline_send_btn": "❄️ 雪の結晶の応援を送る"
    },
    "es": {
        "cheer_card1_title": "Constructor 3D de Muñeco",
        "cheer_card1_guide_btn": "ℹ️ Guía de etapas",
        "cheer_card2_title": "Ánimo recibido y respuesta",
        "cheer_card3_title": "Enviar ánimo cálido",
        "snowman_guide_title": "Guía de 5 Etapas del Muñeco",
        "snowman_guide_body": "• Etapa 1 (Base): Se crea al enviar tu primer copo\n• Etapas 2-3 (Cuerpo y Cabeza): El muñeco crece\n• Etapa 4 (Bufanda): Bufanda de invierno equipada\n• Etapa 5 (Completo): ¡100% de finalización otorga +15% de batería ocular para ti y tu amigo!",
        "cheer_inline_send_btn": "❄️ Enviar copo de nieve"
    },
    "zh": {
        "cheer_card1_title": "3D 雪人建造卡片",
        "cheer_card1_guide_btn": "ℹ️ 5阶段指南",
        "cheer_card2_title": "收到的鼓励 · 快捷回复",
        "cheer_card3_title": "发送温暖鼓励",
        "snowman_guide_title": "3D 雪人 5 阶段成长图鉴",
        "snowman_guide_body": "• 第1阶段 (底部): 发送第一片雪花时生成\n• 第2~3阶段 (身体与头部): 雪人轮廓逐渐成长\n• 第4阶段 (围巾): 佩戴温暖的冬日围巾\n• 第5阶段 (完全体礼帽): 100%完成时，你和好友各获得眼健康电量 +15% 双向奖励！",
        "cheer_inline_send_btn": "❄️ 发送雪花鼓励"
    },
    "fr": {
        "cheer_card1_title": "Constructeur 3D de Bonhomme",
        "cheer_card1_guide_btn": "ℹ️ Guide des étapes",
        "cheer_card2_title": "Encouragement reçu & Réponse",
        "cheer_card3_title": "Envoyer un encouragement",
        "snowman_guide_title": "Guide des 5 Étapes du Bonhomme",
        "snowman_guide_body": "• Étape 1 (Base) : Créé au premier flocon envoyé\n• Étapes 2-3 (Corps et Tête) : La silhouette grandit\n• Étape 4 (Écharpe) : Écharpe d'hiver équipée\n• Étape 5 (Complet) : 100% de complétion accorde +15% de bonus de batterie pour vous et votre ami !",
        "cheer_inline_send_btn": "❄️ Envoyer un flocon"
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

print("Injected 3-card cheer keys into AppLocalization.kt successfully!")
