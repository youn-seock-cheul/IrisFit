import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

# 6-language translations for prescription pursuit modes
rx_ko = """        "pursuit_prescription_guide" to "지금 눈 상태에 맞는 궤적을 선택해 20초간 부드럽게 시선을 풀어주세요.",
        "pursuit_rx_1_title" to "좌우 밸런스 이완 (∞)",
        "pursuit_rx_1_desc" to "양안의 균형을 맞추고 굳은 외안근을 넓게 풀어줍니다",
        "pursuit_rx_1_badge" to "💻 모니터 집중 후",
        "pursuit_rx_2_title" to "상하 읽기 피로 회복 (8)",
        "pursuit_rx_2_desc" to "위아래 시선 이동 근육을 이완해 스마트폰·문서 피로를 덜어줍니다",
        "pursuit_rx_2_badge" to "📱 스마트폰 사용 후",
        "pursuit_rx_3_title" to "360° 주변 시야 스트레칭 (○)",
        "pursuit_rx_3_desc" to "좁아진 시야각을 넓히고 안구 전체를 부드럽게 회전 스트레칭합니다",
        "pursuit_rx_3_badge" to "👀 눈이 뻑뻑할 때",
        "pursuit_rx_4_title" to "초점 전환 리듬 릴랙스 (S)",
        "pursuit_rx_4_desc" to "부드러운 곡선 추적으로 긴장된 시신경과 초점 조절력을 유연하게 합니다",
        "pursuit_rx_4_badge" to "🌿 취침 전 힐링",
"""

rx_en = """        "pursuit_prescription_guide" to "Select the trajectory that fits your eye condition and gently relax for 20s.",
        "pursuit_rx_1_title" to "Left-Right Balance Relaxation (∞)",
        "pursuit_rx_1_desc" to "Balances both eyes and relaxes stiff extraocular muscles",
        "pursuit_rx_1_badge" to "💻 After Screen Work",
        "pursuit_rx_2_title" to "Vertical Reading Fatigue Relief (8)",
        "pursuit_rx_2_desc" to "Relaxes vertical eye movement muscles from phone and doc reading",
        "pursuit_rx_2_badge" to "📱 After Smartphone Use",
        "pursuit_rx_3_title" to "360° Peripheral Vision Stretching (○)",
        "pursuit_rx_3_desc" to "Widens narrowed field of view and smoothly stretches entire eye",
        "pursuit_rx_3_badge" to "👀 When Eyes Feel Dry",
        "pursuit_rx_4_title" to "Focus Shift Rhythm Relax (S)",
        "pursuit_rx_4_desc" to "Smooth curve tracking relaxes tense optic nerves and focus ability",
        "pursuit_rx_4_badge" to "🌿 Bedtime Healing",
"""

rx_ja = """        "pursuit_prescription_guide" to "今の目の状態に合った軌道を選んで、20秒間優しく視線をほぐしてください。",
        "pursuit_rx_1_title" to "左右バランスリラックス (∞)",
        "pursuit_rx_1_desc" to "両目のバランスを整え、硬くなった外眼筋を広げます",
        "pursuit_rx_1_badge" to "💻 モニター集中後",
        "pursuit_rx_2_title" to "上下読書疲労回復 (8)",
        "pursuit_rx_2_desc" to "上下の視線移動筋を弛緩させ、スマホや書類の疲れを軽減します",
        "pursuit_rx_2_badge" to "📱 スマホ使用後",
        "pursuit_rx_3_title" to "360°周辺視野ストレッチ (○)",
        "pursuit_rx_3_desc" to "狭まった視野角を広げ、眼球全体を優しく回転ストレッチします",
        "pursuit_rx_3_badge" to "👀 目が乾くとき",
        "pursuit_rx_4_title" to "焦点切替リズムリラックス (S)",
        "pursuit_rx_4_desc" to "滑らかな曲線追従で緊張した視神経と焦点調節力を柔軟にします",
        "pursuit_rx_4_badge" to "🌿 就寝前のヒーリング",
"""

rx_es = """        "pursuit_prescription_guide" to "Selecciona la trayectoria adecuada para el estado de tus ojos y relájate durante 20s.",
        "pursuit_rx_1_title" to "Relax de Balance Izq-Der (∞)",
        "pursuit_rx_1_desc" to "Equilibra ambos ojos y relaja los músculos extrínsecos rígidos",
        "pursuit_rx_1_badge" to "💻 Tras el monitor",
        "pursuit_rx_2_title" to "Alivio de Fatiga de Lectura (8)",
        "pursuit_rx_2_desc" to "Relaja los músculos de movimiento vertical por lectura y móvil",
        "pursuit_rx_2_badge" to "💻 Tras el móvil",
        "pursuit_rx_3_title" to "Estiramiento de Visión Periférica 360° (○)",
        "pursuit_rx_3_desc" to "Amplía el campo visual reducido y estira suavemente todo el ojo",
        "pursuit_rx_3_badge" to "👀 Ojos secos",
        "pursuit_rx_4_title" to "Relajación de Ritmo de Enfoque (S)",
        "pursuit_rx_4_desc" to "El seguimiento curvo suave relaja los nervios ópticos tensos",
        "pursuit_rx_4_badge" to "🌿 Sanación nocturna",
"""

rx_zh = """        "pursuit_prescription_guide" to "选择适合您当前眼部状况的轨迹，温柔放松20秒。",
        "pursuit_rx_1_title" to "左右平衡放松 (∞)",
        "pursuit_rx_1_desc" to "平衡双眼，充分放松僵硬的眼外肌",
        "pursuit_rx_1_badge" to "💻 盯着屏幕后",
        "pursuit_rx_2_title" to "上下阅读疲劳恢复 (8)",
        "pursuit_rx_2_desc" to "放松上下视线移动肌肉，缓解手机与文档疲劳",
        "pursuit_rx_2_badge" to "📱 使用智能手机后",
        "pursuit_rx_3_title" to "360°周边视野拉伸 (○)",
        "pursuit_rx_3_desc" to "拓宽变窄的视野，温和拉伸整个眼球",
        "pursuit_rx_3_badge" to "👀 眼睛干涩时",
        "pursuit_rx_4_title" to "焦点转换节奏放松 (S)",
        "pursuit_rx_4_desc" to "通过平滑曲线追踪放松紧张的视神经和对焦调节力",
        "pursuit_rx_4_badge" to "🌿 睡前治愈",
"""

rx_fr = """        "pursuit_prescription_guide" to "Sélectionnez la trajectoire adaptée à l'état de vos yeux et détendez-vous pendant 20 s.",
        "pursuit_rx_1_title" to "Relaxation d'Équilibrage G-D (∞)",
        "pursuit_rx_1_desc" to "Équilibre les deux yeux et détend les muscles extra-oculaires rigides",
        "pursuit_rx_1_badge" to "💻 Après écran",
        "pursuit_rx_2_title" to "Soulagement de Fatigue de Lecture (8)",
        "pursuit_rx_2_desc" to "Détend les muscles de mouvement vertical pour réduire la fatigue du smartphone",
        "pursuit_rx_2_badge" to "📱 Après smartphone",
        "pursuit_rx_3_title" to "Étirement de Vision Périphérique 360° (○)",
        "pursuit_rx_3_desc" to "Élargit le champ de visión et étire en douceur tout l'œil",
        "pursuit_rx_3_badge" to "👀 Yeux secs",
        "pursuit_rx_4_title" to "Relaxation du Rythme de Mise au Point (S)",
        "pursuit_rx_4_desc" to "Le suivi de courbe fluide détend les nerfs optiques tendus",
        "pursuit_rx_4_badge" to "🌿 Guérison nocturne",
"""

# Insert into stringsKo
target_ko = "internal val stringsKo = mapOf("
idx = text.find(target_ko)
if idx != -1:
    text = text[:idx + len(target_ko)] + "\n" + rx_ko + text[idx + len(target_ko):]

# Insert into stringsEn
target_en = "internal val stringsEn = mapOf("
idx = text.find(target_en)
if idx != -1:
    text = text[:idx + len(target_en)] + "\n" + rx_en + text[idx + len(target_en):]

# Insert into stringsJa
target_ja = "internal val stringsJa = mapOf("
idx = text.find(target_ja)
if idx != -1:
    text = text[:idx + len(target_ja)] + "\n" + rx_ja + text[idx + len(target_ja):]

# Insert into stringsEs
target_es = "internal val stringsEs = mapOf("
idx = text.find(target_es)
if idx != -1:
    text = text[:idx + len(target_es)] + "\n" + rx_es + text[idx + len(target_es):]

# Insert into stringsZh
target_zh = "internal val stringsZh = mapOf("
idx = text.find(target_zh)
if idx != -1:
    text = text[:idx + len(target_zh)] + "\n" + rx_zh + text[idx + len(target_zh):]

# Insert into stringsFr
target_fr = "internal val stringsFr = mapOf("
idx = text.find(target_fr)
if idx != -1:
    text = text[:idx + len(target_fr)] + "\n" + rx_fr + text[idx + len(target_fr):]

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("Pursuit prescription keys added to all 6 languages successfully!")
