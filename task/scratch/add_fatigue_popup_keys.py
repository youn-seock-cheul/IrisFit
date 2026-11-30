import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        pattern2 = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n'
        m = re.search(pattern2, text, re.DOTALL)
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
        "fatigue_popup_title": "눈 건강 배터리 충전 필요",
        "fatigue_popup_sub": "경고 · 방전 임박 단계",
        "fatigue_popup_body": "오늘 스마트폰 사용으로 눈이 많이 지쳐있습니다. 상쾌한 안구 운동으로 눈 건강 배터리를 충전해 보세요.",
        "fatigue_btn_gym": "원근 조절 훈련 시작",
        "fatigue_btn_pursuit": "시선 추적 훈련 시작"
    },
    "en": {
        "fatigue_popup_title": "Eye Health Battery Recharge Needed",
        "fatigue_popup_sub": "Warning · Critical Battery Level",
        "fatigue_popup_body": "Your eyes are fatigued from screen use today. Recharge your eye health battery with refreshing eye exercises.",
        "fatigue_btn_gym": "Start Focus Shift Training",
        "fatigue_btn_pursuit": "Start Smooth Pursuit Training"
    },
    "ja": {
        "fatigue_popup_title": "目の健康バッテリー充電が必要",
        "fatigue_popup_sub": "警告 · 残量低下段階",
        "fatigue_popup_body": "本日のスマホ使用により目が疲れています。爽やかな眼球運動で目の健康バッテリーを充電しましょう。",
        "fatigue_btn_gym": "遠近調節トレーニング開始",
        "fatigue_btn_pursuit": "視線追跡トレーニング開始"
    },
    "es": {
        "fatigue_popup_title": "Recarga de batería ocular necesaria",
        "fatigue_popup_sub": "Advertencia · Nivel crítico",
        "fatigue_popup_body": "Tus ojos están fatigados por el uso de la pantalla hoy. Recarga tu batería ocular con ejercicios.",
        "fatigue_btn_gym": "Iniciar entrenamiento de enfoque",
        "fatigue_btn_pursuit": "Iniciar seguimiento ocular"
    },
    "zh": {
        "fatigue_popup_title": "需要为眼健康电量充电",
        "fatigue_popup_sub": "警告 · 电量即将耗尽",
        "fatigue_popup_body": "今天使用手机导致眼睛较为疲劳。通过清爽的眼球运动为眼健康电量充电吧。",
        "fatigue_btn_gym": "开始远近对焦训练",
        "fatigue_btn_pursuit": "开始平稳视线追踪"
    },
    "fr": {
        "fatigue_popup_title": "Recharge de la batterie oculaire requise",
        "fatigue_popup_sub": "Avertissement · Niveau critique",
        "fatigue_popup_body": "Vos yeux sont fatigués par l'écran aujourd'hui. Rechargez votre batterie oculaire avec des exercices.",
        "fatigue_btn_gym": "Démarrer l'accommodation",
        "fatigue_btn_pursuit": "Démarrer la poursuite"
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in additions[lang_key].items():
        d[k] = v

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d.get(k, ko[k])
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

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    orig_text = f.read()

pos = orig_text.find("    fun resolveEffectiveLang")
methods = orig_text[pos:]

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Injected fatigue popup keys successfully!")
