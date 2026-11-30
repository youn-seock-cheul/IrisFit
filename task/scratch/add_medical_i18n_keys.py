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

medical_additions = {
    "ko": {
        "cheer_slot_fmt": "슬롯 %d",
        "tag_tokyo_yuki": "#도쿄_유키",
        "tag_seoul_minsu": "#서울_민수",
        "tag_ny_sam": "#뉴욕_샘",
        "pro_feat_focus_title": "원근 조절 안구 훈련 (모양체 초점 이완)",
        "pro_feat_focus_sub": "굳어진 눈 초점 조절 근육(모양체근)을 유연하게 풀어주는 안구 체조",
        "pro_feat_pursuit_title": "3D 위성 시선 추적 (외안근 스트레칭)",
        "pro_feat_pursuit_sub": "지구·목성·토성 3D 궤도 추적으로 안구 운동 근육(외안근) 피로 해소",
        "camera_exam_card_title": "랜드로트 C 시표 안과 자가 측정 (40cm)",
        "camera_exam_card_desc": "전면 카메라 40cm 정밀 거리 측정 및 10단계 랜드로트 C 시표 반응형 테스트."
    },
    "en": {
        "cheer_slot_fmt": "Slot %d",
        "tag_tokyo_yuki": "#Tokyo_Yuki",
        "tag_seoul_minsu": "#Seoul_Minsu",
        "tag_ny_sam": "#NY_Sam",
        "pro_feat_focus_title": "Focus Shift & Accommodation (Ciliary Muscle)",
        "pro_feat_focus_sub": "Ophthalmological accommodation exercises to relax tense ciliary muscles",
        "pro_feat_pursuit_title": "3D Orbital Smooth Pursuit (Extraocular Muscle)",
        "pro_feat_pursuit_sub": "Extraocular muscle stretching along 3D orbits of Earth, Jupiter, and Saturn",
        "camera_exam_card_title": "Landolt C Optotype Distance Self-Check (40cm)",
        "camera_exam_card_desc": "40cm distance calibration via front camera with 10-level Landolt C optotype visual test."
    },
    "ja": {
        "cheer_slot_fmt": "スロット %d",
        "tag_tokyo_yuki": "#東京_ユキ",
        "tag_seoul_minsu": "#ソウル_ミンス",
        "tag_ny_sam": "#NY_サム",
        "pro_feat_focus_title": "遠近焦点調節トレーニング（毛様体筋リラクゼーション）",
        "pro_feat_focus_sub": "凝り固まった目のピント調節筋（毛様体筋）を柔軟にする眼球体操",
        "pro_feat_pursuit_title": "3D 軌道滑行性眼球運動（外眼筋ストレッチ）",
        "pro_feat_pursuit_sub": "地球・木星・土星の3D軌道追随で外眼筋の疲労を解消",
        "camera_exam_card_title": "ランドロト環視標距離検知セルフチェック (40cm)",
        "camera_exam_card_desc": "フロントカメラによる40cm距離校正と10段階ランドルト環視標応答テスト。"
    },
    "es": {
        "cheer_slot_fmt": "Ranura %d",
        "tag_tokyo_yuki": "#Tokio_Yuki",
        "tag_seoul_minsu": "#Seúl_Minsu",
        "tag_ny_sam": "#NY_Sam",
        "pro_feat_focus_title": "Entrenamiento de acomodación focal (Músculo ciliar)",
        "pro_feat_focus_sub": "Ejercicios oftalmológicos para relajar los músculos ciliares rígidos",
        "pro_feat_pursuit_title": "Seguimiento ocular suave 3D (Músculos extraoculares)",
        "pro_feat_pursuit_sub": "Estiramiento ocular a lo largo de órbitas 3D de la Tierra, Júpiter y Saturno",
        "camera_exam_card_title": "Auto-chequeo de distancia Anillo de Landolt (40cm)",
        "camera_exam_card_desc": "Calibración de distancia a 40cm con cámara frontal y prueba visual de optotipo Landolt C de 10 niveles."
    },
    "zh": {
        "cheer_slot_fmt": "插槽 %d",
        "tag_tokyo_yuki": "#东京_由纪",
        "tag_seoul_minsu": "#首尔_民秀",
        "tag_ny_sam": "#纽约_山姆",
        "pro_feat_focus_title": "睫状肌调节与远近对焦训练 (Focus Shift)",
        "pro_feat_focus_sub": "放松僵硬眼焦睫状肌的眼科康复体操",
        "pro_feat_pursuit_title": "3D 轨道平稳视线追踪 (眼外肌拉伸)",
        "pro_feat_pursuit_sub": "沿着地球、木星、土星 3D 轨迹缓解眼外肌疲劳",
        "camera_exam_card_title": "兰氏环视标距离自测 (40cm)",
        "camera_exam_card_desc": "通过前置摄像头精准测距40cm并提供10阶段兰氏环视标观察体验。"
    },
    "fr": {
        "cheer_slot_fmt": "Emplacement %d",
        "tag_tokyo_yuki": "#Tokyo_Yuki",
        "tag_seoul_minsu": "#Séoul_Minsu",
        "tag_ny_sam": "#NY_Sam",
        "pro_feat_focus_title": "Entraînement d'accommodation visuelle (Muscle ciliaire)",
        "pro_feat_focus_sub": "Exercices ophtalmologiques pour assouplir les muscles ciliaires tendus",
        "pro_feat_pursuit_title": "Poursuite oculaire fluide 3D (Muscles extra-oculaires)",
        "pro_feat_pursuit_sub": "Étirements oculaires le long d'orbites 3D de la Terre, Jupiter et Saturne",
        "camera_exam_card_title": "Auto-examen d'optotype Anneau de Landolt (40cm)",
        "camera_exam_card_desc": "Étalonnage précis à 40cm par caméra avant et test visuel d'optotype Landolt C en 10 étapes."
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in medical_additions[lang_key].items():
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

print("Injected medical & slot keys into AppLocalization.kt successfully!")
