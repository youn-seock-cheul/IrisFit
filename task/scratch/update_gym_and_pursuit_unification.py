import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

# 6-language translations for unified Gym & Pursuit
keys_ko = """        "gym_focus_guide" to "가까이·멀리 초점을 옮겨 굳은 모양체근을 풀어줍니다.",
        "gym_focus_btn_1" to "호흡 초점 이완",
        "gym_focus_btn_2" to "빠른 초점 전환",
        "gym_focus_btn_3" to "물결 초점 릴랙스",
        "gym_focus_btn_4" to "입체 거리 조절",
        "pursuit_guide_sub" to "지금 눈 상태에 맞는 궤적을 골라 20초간 시선을 풀어주세요.",
        "pursuit_btn_1" to "좌우 밸런스 (∞)",
        "pursuit_btn_2" to "상하 피로회복 (8)",
        "pursuit_btn_3" to "360° 시야확장 (○)",
        "pursuit_btn_4" to "리듬 릴랙스 (S)",
"""

keys_en = """        "gym_focus_guide" to "Shifts focus near and far to relax stiff ciliary muscles.",
        "gym_focus_btn_1" to "Breath Focus",
        "gym_focus_btn_2" to "Rapid Shift",
        "gym_focus_btn_3" to "Wave Relax",
        "gym_focus_btn_4" to "Stereo Distance",
        "pursuit_guide_sub" to "Choose a trajectory that matches your current eye state and relax for 20s.",
        "pursuit_btn_1" to "Left-Right (∞)",
        "pursuit_btn_2" to "Up-Down (8)",
        "pursuit_btn_3" to "360° Vision (○)",
        "pursuit_btn_4" to "Rhythm Relax (S)",
"""

keys_ja = """        "gym_focus_guide" to "近くや遠くに焦点を移し、硬くなった毛様体筋をほぐします。",
        "gym_focus_btn_1" to "呼吸焦点弛緩",
        "gym_focus_btn_2" to "高速焦点切替",
        "gym_focus_btn_3" to "波紋リラックス",
        "gym_focus_btn_4" to "立体距離調整",
        "pursuit_guide_sub" to "今の目の状態に合った軌道を選んで、20秒間視線をほぐしてください。",
        "pursuit_btn_1" to "左右バランス (∞)",
        "pursuit_btn_2" to "上下疲労回復 (8)",
        "pursuit_btn_3" to "360°視野拡張 (○)",
        "pursuit_btn_4" to "リズムリラックス (S)",
"""

keys_es = """        "gym_focus_guide" to "Cambia el enfoque de cerca y lejos para relajar los músculos ciliares rígidos.",
        "gym_focus_btn_1" to "Enfoque Respiro",
        "gym_focus_btn_2" to "Cambio Rápido",
        "gym_focus_btn_3" to "Relax de Olas",
        "gym_focus_btn_4" to "Distancia Estéreo",
        "pursuit_guide_sub" to "Elige una trayectoria adecuada para tus ojos y relájate durante 20s.",
        "pursuit_btn_1" to "Balance Izq-Der (∞)",
        "pursuit_btn_2" to "Fatiga Arriba-Abajo (8)",
        "pursuit_btn_3" to "Visión 360° (○)",
        "pursuit_btn_4" to "Ritmo Relax (S)",
"""

keys_zh = """        "gym_focus_guide" to "通过远近交替对焦放松僵硬的睫状肌。",
        "gym_focus_btn_1" to "呼吸对焦放松",
        "gym_focus_btn_2" to "快速对焦切换",
        "gym_focus_btn_3" to "波纹对焦放松",
        "gym_focus_btn_4" to "立体距离调节",
        "pursuit_guide_sub" to "选择适合您当前眼部状态的轨迹，放松20秒。",
        "pursuit_btn_1" to "左右平衡 (∞)",
        "pursuit_btn_2" to "上下疲劳恢复 (8)",
        "pursuit_btn_3" to "360°视野扩展 (○)",
        "pursuit_btn_4" to "节奏放松 (S)",
"""

keys_fr = """        "gym_focus_guide" to "Déplace la mise au point de près et de loin pour détendre les muscles ciliaires.",
        "gym_focus_btn_1" to "Focus Respiration",
        "gym_focus_btn_2" to "Changement Rapide",
        "gym_focus_btn_3" to "Relax Vagues",
        "gym_focus_btn_4" to "Distance Stéréo",
        "pursuit_guide_sub" to "Choisissez une trajectoire adaptée à vos yeux et détendez-vous pendant 20 s.",
        "pursuit_btn_1" to "Équilibre G-D (∞)",
        "pursuit_btn_2" to "Fatigue Haut-Bas (8)",
        "pursuit_btn_3" to "Vision 360° (○)",
        "pursuit_btn_4" to "Rythme Relax (S)",
"""

for target, payload in [
    ('internal val stringsKo = mapOf(', keys_ko),
    ('internal val stringsEn = mapOf(', keys_en),
    ('internal val stringsJa = mapOf(', keys_ja),
    ('internal val stringsEs = mapOf(', keys_es),
    ('internal val stringsZh = mapOf(', keys_zh),
    ('internal val stringsFr = mapOf(', keys_fr)
]:
    idx = text.find(target)
    if idx != -1:
        text = text[:idx + len(target)] + "\n" + payload + text[idx + len(target):]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("Gym and Pursuit unification keys added successfully!")
