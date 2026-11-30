# Master Localization Rebuilder
# Merges all baseline keys and all new feature keys cleanly into AppLocalization.kt

import re

# Let's read current AppLocalization.kt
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

# Comprehensive additions for all new features
new_keys_ko = {
    "nav_cheer": "눈송이 응원",
    "smart_eye_care_subtitle": "스마트 눈 피로도 케어 & 시력 보호",
    "cheer_compact_progress": "눈사람 성장 %d/5",
    "cheer_badge_unread": "새 응원 %d",
    "cheer_btn_inbox_reply": "받은 응원 · 답장",
    "cheer_btn_send_modal": "+ 응원 보내기",
    "cheer_dialog_inbox_title": "받은 응원 및 1탭 답장",
    "cheer_dialog_send_title": "따뜻한 눈송이 응원 보내기",
    "cheer_card1_title": "3D 눈사람 성장 카드",
    "cheer_card1_guide_btn": "ℹ️ 5단계 안내",
    "cheer_card2_title": "받은 응원 · 1탭 답장",
    "cheer_card3_title": "따뜻한 응원 보내기",
    "snowman_guide_title": "자연물 3D 눈사람 5단계 성장 도감",
    "snowman_guide_body": "• 1단계 (시작): 뽀얀 눈 언덕 + 점선 가이드 / 배터리 +5% 즉시 충전\n• 2단계 (바닥): 굴려 뭉친 3D 하단 눈덩이 생성 / 배터리 +5% 즉시 충전\n• 3단계 (머리): 하단 눈덩이 위 머리 2단 적층 / 배터리 +5% 즉시 충전\n• 4단계 (얼굴): 까만 조약돌 눈·입 + 당근 코 + 나뭇가지 팔 / 배터리 +5% 즉시 충전\n• 5단계 (완전체): 솔방울·겨울 열매 장식 + 조약돌 단추 + 눈꽃 파티클 / 배터리 +15% 대보상 후 리셋!",
    "cheer_inline_send_btn": "❄️ 따뜻한 눈송이 보내기",
    "cheer_viral_share_btn": "⛄ 내 눈사람에 눈 보태주기 (친구 초대)",
    "cheer_viral_share_msg": "%s님의 눈사람이 %d%% 완성되었어요! ❄️ 눈송이를 보내 눈사람을 완성해 주세요",
    "cheer_reaction_thanks": "❤️ 고마워",
    "cheer_reaction_rest": "☕ 눈 쉴게",
    "cheer_reaction_strength": "💪 힘내자",
    "cheer_reply_hint": "따뜻한 한마디 답장하기 (최대 30자)...",
    "cheer_mutual_reward_toast": "🎉 눈사람 완성! 눈 건강 배터리 +15% 쌍방 보너스가 충전되었습니다!",
    "cheer_share_my_link_btn": "내 응원 초대 링크 공유하기",
    "cheer_recent_friends_header": "최근 응원한 친구:",
    "cheer_search_prefix_hint": "닉네임 입력 (태그# 없이 검색 가능)",
    "cheer_btn_find_people": "사람 찾기",
    "cheer_app_users_header": "추천 가입 유저:",
    "cheer_target_label": "선택된 응원 대상",
    "cheer_target_none": "미선택 (지인 태그/검색 필수)",
    "onboarding_title": "IrisFit에 오신 것을 환영합니다! 👁️✨",
    "onboarding_sub": "눈 건강 관리를 시작하기 전, 응원과 소통에 사용할 닉네임을 정해 주세요.",
    "onboarding_input_hint": "닉네임 입력 (2~12자)",
    "onboarding_btn_start": "IrisFit 시작하기",
    "onboarding_error_length": "닉네임은 2자 이상 12자 이하로 입력해 주세요.",
    "settings_profile_row_title": "내 프로필 관리",
    "settings_profile_row_sub": "현재 닉네임: %s · 고유 태그 코드 확인 및 수정",
    "profile_dialog_title": "내 프로필 및 고유 코드 관리",
    "profile_copy_code_btn": "내 ID 복사 (%s)",
    "profile_copied_toast": "내 ID (%s)가 클립보드에 복사되었습니다!",
    "profile_btn_save": "프로필 저장",
    "battery_share_toggle": "내 눈 배터리 상태 친구에게 공유",
    "battery_private_label": "비공개",
    "battery_offline_label": "미접속",
    "cheer_btn_select_user": "선택",
    "cheer_slot_fmt": "슬롯 %d",
    "tag_tokyo_yuki": "#도쿄_유키",
    "tag_seoul_minsu": "#서울_민수",
    "tag_ny_sam": "#뉴욕_샘",
    "pro_feat_focus_title": "원근 조절 안구 훈련 (모양체 초점 이완)",
    "pro_feat_focus_sub": "굳어진 눈 초점 조절 근육(모양체근)을 유연하게 풀어주는 안구 체조",
    "pro_feat_pursuit_title": "3D 위성 시선 추적 (외안근 스트레칭)",
    "pro_feat_pursuit_sub": "지구·목성·토성 3D 궤도 추적으로 안구 운동 근육(외안근) 피로 해소",
    "camera_exam_card_title": "랜드로트 C 시표 안과 자가 측정 (40cm)",
    "camera_exam_card_desc": "전면 카메라 40cm 정밀 거리 측정 및 10단계 랜드로트 C 시표 반응형 테스트.",
    "inbox_empty": "아직 도착한 응원이 없어요. 친구에게 눈송이를 보내보세요!",
    "cheer_card_sub": "지인과 따뜻한 눈송이 응원을 주고받아요",
    "tone_white": "화이트",
    "fatigue_popup_title": "눈 건강 배터리 충전 필요",
    "fatigue_popup_sub": "경고 · 방전 임박 단계",
    "fatigue_popup_body": "오늘 스마트폰 사용으로 눈이 많이 지쳐있습니다. 상쾌한 안구 운동으로 눈 건강 배터리를 충전해 보세요.",
    "fatigue_btn_gym": "원근 조절 훈련 시작",
    "fatigue_btn_pursuit": "시선 추적 훈련 시작"
}

new_keys_en = {
    "nav_cheer": "Cheer",
    "smart_eye_care_subtitle": "Smart Eye Fatigue Care & Vision Protection",
    "cheer_compact_progress": "Snowman %d/5",
    "cheer_badge_unread": "New %d",
    "cheer_btn_inbox_reply": "Inbox & Reply",
    "cheer_btn_send_modal": "+ Send Cheer",
    "cheer_dialog_inbox_title": "Received Cheer & Quick Reply",
    "cheer_dialog_send_title": "Send Warm Snowflake Cheer",
    "cheer_card1_title": "3D Snowman Builder",
    "cheer_card1_guide_btn": "ℹ️ Stage Guide",
    "cheer_card2_title": "Received Cheer & Quick Reply",
    "cheer_card3_title": "Send Warm Cheer",
    "snowman_guide_title": "3D Snowman 5-Stage Guide",
    "snowman_guide_body": "• Stage 1 (Start): Snowy hill + Dotted guide / +5% Battery bonus\n• Stage 2 (Base): Rolled 3D bottom snowball / +5% Battery bonus\n• Stage 3 (Head): 2-tier stacked head snowball / +5% Battery bonus\n• Stage 4 (Face): Pebble eyes & mouth + Carrot nose + Twig arms / +5% Battery bonus\n• Stage 5 (Complete): Pinecone/berry crown + Pebble buttons + Particles / +15% Grand bonus & Reset!",
    "cheer_inline_send_btn": "❄️ Send Snowflake Cheer",
    "cheer_viral_share_btn": "⛄ Help Build My Snowman (Invite)",
    "cheer_viral_share_msg": "%s's snowman is %d%% complete! ❄️ Send a snowflake to help finish it",
    "cheer_reaction_thanks": "❤️ Thanks",
    "cheer_reaction_rest": "☕ Resting",
    "cheer_reaction_strength": "💪 Stay Strong",
    "cheer_reply_hint": "Quick reply (max 30 chars)...",
    "cheer_mutual_reward_toast": "🎉 Snowman completed! Eye Health Battery +15% bonus charged for both you and your friend!",
    "cheer_share_my_link_btn": "Share My Cheer Invite Link",
    "cheer_recent_friends_header": "Recent Cheer Friends:",
    "cheer_search_prefix_hint": "Enter nickname (no #tag needed)",
    "cheer_btn_find_people": "Find People",
    "cheer_app_users_header": "Recommended Users:",
    "cheer_target_label": "Selected Target",
    "cheer_target_none": "None (Please select or type target)",
    "onboarding_title": "Welcome to IrisFit! 👁️✨",
    "onboarding_sub": "Before managing your eye health, set a nickname for cheers and connection.",
    "onboarding_input_hint": "Enter nickname (2-12 chars)",
    "onboarding_btn_start": "Get Started with IrisFit",
    "onboarding_error_length": "Please enter a nickname between 2 and 12 characters.",
    "settings_profile_row_title": "My Profile Management",
    "settings_profile_row_sub": "Current: %s · View & edit your unique ID tag",
    "profile_dialog_title": "Manage Profile & Unique ID",
    "profile_copy_code_btn": "Copy My ID (%s)",
    "profile_copied_toast": "My ID (%s) copied to clipboard!",
    "profile_btn_save": "Save Profile",
    "battery_share_toggle": "Share My Eye Battery with Friends",
    "battery_private_label": "Private",
    "battery_offline_label": "Offline",
    "cheer_btn_select_user": "Select",
    "cheer_slot_fmt": "Slot %d",
    "tag_tokyo_yuki": "#Tokyo_Yuki",
    "tag_seoul_minsu": "#Seoul_Minsu",
    "tag_ny_sam": "#NY_Sam",
    "pro_feat_focus_title": "Focus Shift & Accommodation (Ciliary Muscle)",
    "pro_feat_focus_sub": "Ophthalmological accommodation exercises to relax tense ciliary muscles",
    "pro_feat_pursuit_title": "3D Orbital Smooth Pursuit (Extraocular Muscle)",
    "pro_feat_pursuit_sub": "Extraocular muscle stretching along 3D orbits of Earth, Jupiter, and Saturn",
    "camera_exam_card_title": "Landolt C Optotype Distance Self-Check (40cm)",
    "camera_exam_card_desc": "40cm distance calibration via front camera with 10-level Landolt C optotype visual test.",
    "inbox_empty": "No cheers received yet. Send a snowflake to a friend!",
    "cheer_card_sub": "Exchange warm snowflake cheers with friends",
    "tone_white": "White",
    "fatigue_popup_title": "Eye Health Battery Recharge Needed",
    "fatigue_popup_sub": "Warning · Critical Battery Level",
    "fatigue_popup_body": "Your eyes are fatigued from screen use today. Recharge your eye health battery with refreshing eye exercises.",
    "fatigue_btn_gym": "Start Focus Shift Training",
    "fatigue_btn_pursuit": "Start Smooth Pursuit Training"
}

new_keys_ja = {
    "nav_cheer": "応援",
    "smart_eye_care_subtitle": "スマート目の疲労ケア＆視力保護",
    "cheer_compact_progress": "雪だるま %d/5",
    "cheer_badge_unread": "新着 %d",
    "cheer_btn_inbox_reply": "受信箱・返信",
    "cheer_btn_send_modal": "+ 応援を送る",
    "cheer_dialog_inbox_title": "受信した応援とワンタップ返信",
    "cheer_dialog_send_title": "温かい雪の結晶の応援を送る",
    "cheer_card1_title": "3D 雪だるまビルダー",
    "cheer_card1_guide_btn": "ℹ️ 5段階ガイド",
    "cheer_card2_title": "受信した応援・ワンタップ返信",
    "cheer_card3_title": "温かい応援を送る",
    "snowman_guide_title": "自然物 3D 雪だるま 5段階成長図鑑",
    "snowman_guide_body": "• 1段階 (土台): 雪の丘 + 点線ガイド / バッテリー +5% 即時チャージ\n• 2段階 (土台): 転がして丸めた3D下部雪玉 / バッテリー +5% 即時チャージ\n• 3段階 (頭): 下部雪玉の上に頭を2段積層 / バッテリー +5% 即時チャージ\n• 4段階 (顔): 黒い小石の目・口 + 人参の鼻 + 小枝の腕 / バッテリー +5% 即時チャージ\n• 5段階 (完成形): 松ぼっくり・木の実の飾り + 小石のボタン + 雪の結晶パーティクル / バッテリー +15% 大報酬＆リセット！",
    "cheer_inline_send_btn": "❄️ 雪の結晶の応援を送る",
    "cheer_viral_share_btn": "⛄ 私の雪だるま作りを手伝う",
    "cheer_viral_share_msg": "%sさんの雪だるまが %d%% 完成しました！❄️ 雪の結晶を送って完成させよう",
    "cheer_reaction_thanks": "❤️ ありがとう",
    "cheer_reaction_rest": "☕ 目を休める",
    "cheer_reaction_strength": "💪 ファイト",
    "cheer_reply_hint": "温かい一言を返信 (30文字以内)...",
    "cheer_mutual_reward_toast": "🎉 雪だるま完成！あなたと友達の両方に目の健康バッテリー +15% ボーナスチャージ完了！",
    "cheer_share_my_link_btn": "応援招待リンクを共有",
    "cheer_recent_friends_header": "最近応援したフレンド:",
    "cheer_search_prefix_hint": "ニックネームを入力（#タグ不要）",
    "cheer_btn_find_people": "ユーザー検索",
    "cheer_app_users_header": "おすすめユーザー:",
    "cheer_target_label": "選択された対象",
    "cheer_target_none": "未選択 (友達/タグの選択が必要です)",
    "onboarding_title": "IrisFitへようこそ！👁️✨",
    "onboarding_sub": "目の健康管理を始める前に、応援で使用するニックネームを設定してください。",
    "onboarding_input_hint": "ニックネーム入力 (2〜12文字)",
    "onboarding_btn_start": "IrisFitを始める",
    "onboarding_error_length": "ニックネームは2文字以上12文字以下で入力してください。",
    "settings_profile_row_title": "マイプロフィール管理",
    "settings_profile_row_sub": "現在のニックネーム: %s · 固有タグコード確認・変更",
    "profile_dialog_title": "プロフィール＆固有コード管理",
    "profile_copy_code_btn": "IDをコピー (%s)",
    "profile_copied_toast": "ID (%s) がクリップボードにコピーされました！",
    "profile_btn_save": "プロフィール保存",
    "battery_share_toggle": "目のバッテリー状態をフレンドと共有",
    "battery_private_label": "非公開",
    "battery_offline_label": "オフライン",
    "cheer_btn_select_user": "選択",
    "cheer_slot_fmt": "スロット %d",
    "tag_tokyo_yuki": "#東京_ユキ",
    "tag_seoul_minsu": "#ソウル_ミンス",
    "tag_ny_sam": "#NY_サム",
    "pro_feat_focus_title": "遠近焦点調節トレーニング（毛様体筋リラクゼーション）",
    "pro_feat_focus_sub": "凝り固まった目のピント調節筋（毛様体筋）を柔軟にする眼球体操",
    "pro_feat_pursuit_title": "3D 軌道滑行性眼球運動（外眼筋ストレッチ）",
    "pro_feat_pursuit_sub": "地球・木星・土星の3D軌道追随で外眼筋の疲労を解消",
    "camera_exam_card_title": "ランドロト環視標距離検知セルフチェック (40cm)",
    "camera_exam_card_desc": "フロントカメラによる40cm距離校正と10段階ランドルト環視標応答テスト。",
    "inbox_empty": "まだ届いた応援はありません。友達に雪の結晶を送りましょう！",
    "cheer_card_sub": "友達と温かい雪の結晶の応援を送り合おう",
    "tone_white": "ホワイト",
    "fatigue_popup_title": "目の健康バッテリー充電が必要",
    "fatigue_popup_sub": "警告 · 残量低下段階",
    "fatigue_popup_body": "本日のスマホ使用により目が疲れています。爽やかな眼球運動で目の健康バッテリーを充電しましょう。",
    "fatigue_btn_gym": "遠近調節トレーニング開始",
    "fatigue_btn_pursuit": "視線追跡トレーニング開始"
}

new_keys_es = {
    "nav_cheer": "Ánimo",
    "smart_eye_care_subtitle": "Cuidado de fatiga ocular y protección visual",
    "cheer_compact_progress": "Muñeco %d/5",
    "cheer_badge_unread": "Nuevo %d",
    "cheer_btn_inbox_reply": "Bandeja y respuesta",
    "cheer_btn_send_modal": "+ Enviar ánimo",
    "cheer_dialog_inbox_title": "Ánimo recibido y respuesta rápida",
    "cheer_dialog_send_title": "Enviar copo de nieve de ánimo",
    "cheer_card1_title": "Constructor 3D de Muñeco",
    "cheer_card1_guide_btn": "ℹ️ Guía de etapas",
    "cheer_card2_title": "Ánimo recibido y respuesta",
    "cheer_card3_title": "Enviar ánimo cálido",
    "snowman_guide_title": "Guía de 5 Etapas del Muñeco",
    "snowman_guide_body": "• Etapa 1 (Inicio): Colina nevada + Guía / +5% de batería\n• Etapa 2 (Base): Nieve base 3D / +5% de batería\n• Etapa 3 (Cabeza): Cabeza apilada / +5% de batería\n• Etapa 4 (Rostro): Ojos de piedra + Nariz de zanahoria + Brazos / +5% de batería\n• Etapa 5 (Completo): Corona de piña y bayas + Botones + Partículas / ¡+15% Gran bono!",
    "cheer_inline_send_btn": "❄️ Enviar copo de nieve",
    "cheer_viral_share_btn": "⛄ Ayúdame a armar mi muñeco",
    "cheer_viral_share_msg": "¡El muñeco de %s está al %d%%! ❄️ Envía un copo de nieve para terminarlo",
    "cheer_reaction_thanks": "❤️ Gracias",
    "cheer_reaction_rest": "☕ Descansando",
    "cheer_reaction_strength": "💪 Ánimo",
    "cheer_reply_hint": "Respuesta rápida...",
    "cheer_mutual_reward_toast": "🎉 ¡Muñeco completado! ¡Batería ocular +15% para ti y tu amigo!",
    "cheer_share_my_link_btn": "Compartir mi enlace de invitación",
    "cheer_recent_friends_header": "Amigos recientes:",
    "cheer_search_prefix_hint": "Ingresa apodo (sin #código)",
    "cheer_btn_find_people": "Buscar personas",
    "cheer_app_users_header": "Usuarios recomendados:",
    "cheer_target_label": "Destinatario seleccionado",
    "cheer_target_none": "Ninguno (Selecciona un amigo)",
    "onboarding_title": "¡Bienvenido a IrisFit! 👁️✨",
    "onboarding_sub": "Antes de empezar, elige un apodo para enviar y recibir ánimos.",
    "onboarding_input_hint": "Ingresa apodo (2-12 caracteres)",
    "onboarding_btn_start": "Comenzar IrisFit",
    "onboarding_error_length": "Ingresa un apodo entre 2 y 12 caracteres.",
    "settings_profile_row_title": "Gestión de mi perfil",
    "settings_profile_row_sub": "Actual: %s · Ver y editar tu código de ID único",
    "profile_dialog_title": "Gestionar perfil y código único",
    "profile_copy_code_btn": "Copiar mi ID (%s)",
    "profile_copied_toast": "¡Mi ID (%s) se ha copiado al portapapeles!",
    "profile_btn_save": "Guardar perfil",
    "battery_share_toggle": "Compartir mi batería ocular con amigos",
    "battery_private_label": "Privado",
    "battery_offline_label": "Desconectado",
    "cheer_btn_select_user": "Seleccionar",
    "cheer_slot_fmt": "Ranura %d",
    "tag_tokyo_yuki": "#Tokio_Yuki",
    "tag_seoul_minsu": "#Seúl_Minsu",
    "tag_ny_sam": "#NY_Sam",
    "pro_feat_focus_title": "Entrenamiento de acomodación focal (Músculo ciliar)",
    "pro_feat_focus_sub": "Ejercicios oftalmológicos para relajar los músculos ciliares rígidos",
    "pro_feat_pursuit_title": "Seguimiento ocular suave 3D (Músculos extraoculares)",
    "pro_feat_pursuit_sub": "Estiramiento ocular a lo largo de órbitas 3D de la Tierra, Júpiter y Saturno",
    "camera_exam_card_title": "Auto-chequeo de distancia Anillo de Landolt (40cm)",
    "camera_exam_card_desc": "Calibración de distancia a 40cm con cámara frontal y prueba visual de optotipo Landolt C de 10 niveles.",
    "inbox_empty": "Aún no hay ánimos. ¡Envía un copo de nieve a un amigo!",
    "cheer_card_sub": "Intercambia ánimos con tus amigos",
    "tone_white": "Blanco",
    "fatigue_popup_title": "Recarga de batería ocular necesaria",
    "fatigue_popup_sub": "Advertencia · Nivel crítico",
    "fatigue_popup_body": "Tus ojos están fatigados por el uso de la pantalla hoy. Recarga tu batería ocular con ejercicios.",
    "fatigue_btn_gym": "Iniciar entrenamiento de enfoque",
    "fatigue_btn_pursuit": "Iniciar seguimiento ocular"
}

for k, v in new_keys_ko.items():
    ko[k] = v
for k, v in new_keys_en.items():
    en[k] = v
for k, v in new_keys_ja.items():
    ja[k] = v
for k, v in new_keys_es.items():
    es[k] = v

zh = dict(en)
fr = dict(en)

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d.get(k, en.get(k, ko[k]))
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

print("Rebuilt master AppLocalization.kt with all new feature keys successfully!")
