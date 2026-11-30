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
        "snowman_guide_title": "자연물 3D 눈사람 5단계 성장 도감",
        "snowman_guide_body": "• 1단계 (시작): 뽀얀 눈 언덕 + 점선 가이드 / 배터리 +5% 즉시 충전\n• 2단계 (바닥): 굴려 뭉친 3D 하단 눈덩이 생성 / 배터리 +5% 즉시 충전\n• 3단계 (머리): 하단 눈덩이 위 머리 2단 적층 / 배터리 +5% 즉시 충전\n• 4단계 (얼굴): 까만 조약돌 눈·입 + 당근 코 + 나뭇가지 팔 / 배터리 +5% 즉시 충전\n• 5단계 (완전체): 솔방울·겨울 열매 장식 + 조약돌 단추 + 눈꽃 파티클 / 배터리 +15% 대보상 후 리셋!",
        "cheer_mutual_reward_toast": "🎉 눈사람 완성! 눈 건강 배터리 +15% 쌍방 보너스가 충전되었습니다!"
    },
    "en": {
        "snowman_guide_title": "Nature 3D Snowman 5-Stage Guide",
        "snowman_guide_body": "• Stage 1 (Start): Snowy hill + Dotted guide / +5% Battery bonus\n• Stage 2 (Base): Rolled 3D bottom snowball / +5% Battery bonus\n• Stage 3 (Head): 2-tier stacked head snowball / +5% Battery bonus\n• Stage 4 (Face): Pebble eyes & mouth + Carrot nose + Twig arms / +5% Battery bonus\n• Stage 5 (Complete): Pinecone/berry crown + Pebble buttons + Particles / +15% Grand bonus & Reset!",
        "cheer_mutual_reward_toast": "🎉 Snowman completed! Eye Battery +15% bonus charged for both you and your friend!"
    },
    "ja": {
        "snowman_guide_title": "自然物 3D 雪だるま 5段階成長図鑑",
        "snowman_guide_body": "• 1段階 (開始): 雪の丘 + 点線ガイド / バッテリー +5% 即時チャージ\n• 2段階 (土台): 転がして丸めた3D下部雪玉 / バッテリー +5% 即時チャージ\n• 3段階 (頭): 下部雪玉の上に頭を2段積層 / バッテリー +5% 即時チャージ\n• 4段階 (顔): 黒い小石の目・口 + 人参の鼻 + 小枝の腕 / バッテリー +5% 即時チャージ\n• 5段階 (完成形): 松ぼっくり・木の実の飾り + 小石のボタン + 雪の結晶パーティクル / バッテリー +15% 大報酬＆リセット！",
        "cheer_mutual_reward_toast": "🎉 雪だるま完成！あなたと友達の両方に目の健康バッテリー +15% ボーナスチャージ完了！"
    },
    "es": {
        "snowman_guide_title": "Guía de 5 Etapas del Muñeco de Nieve",
        "snowman_guide_body": "• Etapa 1 (Inicio): Colina nevada + Guía / +5% de batería\n• Etapa 2 (Base): Nieve base 3D / +5% de batería\n• Etapa 3 (Cabeza): Cabeza apilada / +5% de batería\n• Etapa 4 (Rostro): Ojos de piedra + Nariz de zanahoria + Brazos de rama / +5% de batería\n• Etapa 5 (Completo): Corona de piña y bayas + Botones de piedra + Partículas / ¡+15% Gran bono y reinicio!",
        "cheer_mutual_reward_toast": "🎉 ¡Muñeco completado! ¡Batería ocular +15% para ti y tu amigo!"
    },
    "zh": {
        "snowman_guide_title": "自然物 3D 雪人 5 阶段成长图鉴",
        "snowman_guide_body": "• 第1阶段 (开始): 雪丘 + 点线指引 / 电量 +5% 即时充能\n• 第2阶段 (底部): 滚出的 3D 下层雪球 / 电量 +5% 即时充能\n• 第3阶段 (头部): 底部雪球上方叠放头部 / 电量 +5% 即时充能\n• 第4阶段 (面部): 黑色小石子眼睛嘴巴 + 胡萝卜鼻子 + 树枝手臂 / 电量 +5% 即时充能\n• 第5阶段 (完全体): 松果浆果装饰 + 石子纽扣 + 雪花粒子 / 电量 +15% 大奖并重置！",
        "cheer_mutual_reward_toast": "🎉 雪人完成！你和好友都获得了眼健康电量 +15% 奖励！"
    },
    "fr": {
        "snowman_guide_title": "Guide des 5 Étapes du Bonhomme",
        "snowman_guide_body": "• Étape 1 (Début) : Colline de neige + Guide / +5% de batterie\n• Étape 2 (Base) : Boule de neige 3D / +5% de batterie\n• Étape 3 (Tête) : Tête empilée / +5% de batterie\n• Étape 4 (Visage) : Yeux en caillou + Nez de carotte + Bras en branches / +5% de batterie\n• Étape 5 (Complet) : Couronne de pomme de pin et baies + Boutons de pierre + Particules / +15% Grand bonus & Réinitialisation !",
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

print("Injected nature snowman keys into AppLocalization.kt successfully!")
