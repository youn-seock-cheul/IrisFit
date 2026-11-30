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
        "cheer_contacts_header": "연락처 친구:",
        "cheer_select_msg_header": "응원 메시지 선택",
        "cheer_btn_send_snowflake": "따뜻한 눈송이 날리기",
        "cheer_msg_1": "오늘도 정말 고생 많았어요!",
        "cheer_msg_2": "당신의 하루를 진심으로 응원해요",
        "cheer_msg_3": "멀리서 따뜻한 마음을 보냅니다",
        "cheer_msg_4": "작은 눈송이가 큰 행운이 되길 바랄게요",
        "pro_sub_desc_host": "방장 결제로 동반자 3명까지 Pro 기능이 공유되고 있습니다.",
        "pro_sub_desc_member": "방장(%s) 님의 상속 권한으로 Pro 기능을 사용 중입니다.",
        "pro_sub_desc_trial": "설치 후 90일 동안 모든 Pro 기능을 무료로 체험하실 수 있습니다. (남은 체험일: %d일)",
        "pro_sub_desc_expired": "90일 체험이 종료되어 Pro 전용 기능이 잠금 상태입니다. 기본 기능(배터리, 화면 사용, 기본 휴식)은 평생 무료입니다.",
        "pro_feat_focus_title": "원근 조절 안구 훈련 (Focus Shift)",
        "pro_feat_focus_sub": "굳어진 눈 초점 근육을 유연하게 풀어주는 안구 체조",
        "pro_feat_pursuit_title": "3D 위성 시선 추적 (Smooth Pursuit)",
        "pro_feat_pursuit_sub": "지구·목성·토성·금성 3D 궤도 안구 근육 스트레칭",
        "pro_feat_health_title": "선택형 건강 데이터 연동 (Health Connect)",
        "pro_feat_health_sub": "수면 시간 & 일간 걸음 수 기반 배터리 회복 보너스",
        "pro_feat_tone_title": "프리미엄 4종 앱 색톤 (Blue·Peach·Lavender·Gray)",
        "pro_feat_tone_sub": "나만의 개성을 더하는 고급 테마 컬러 4종",
        "pro_share_card_title": "1명 결제 시 동반자 3명 포함 총 4명 Pro 이용",
        "pro_share_card_sub": "6자리 초대 코드로 가족/연인에게 Pro 권한 무료 선물",
        "pro_btn_view_details": "IrisFit Pro 구독 및 혜택 자세히 보기 ($39.99/년)",
        "pro_btn_invite_members": "동반자 3명 초대 / 멤버 초대 코드 입력",
        "settings_pro_banner_title": "IrisFit 유료 구독 & 4명 동반자 공유",
        "settings_pro_banner_row1_title": "유료 구독 ($4/월 + 3개월 체험)",
        "settings_pro_banner_row1_sub": "원근조절, 시선추적, 헬스연동, 색톤 4종 & 동반자 공유",
        "settings_pro_banner_row2_title": "동반자 4명 공유 초대 코드",
        "settings_pro_banner_row2_sub": "초대 코드 생성 및 동반자 연결 관리",
        "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30분 단위 배터리 상태 추이",
        "metric_today_rest": "오늘 휴식",
        "metric_monthly_streak": "월간 연속",
        "metric_total_training": "누적 훈련",
        "goals_current_challenging_fmt": "현재 도전 중인 목표 (%d개)"
    },
    "en": {
        "cheer_contacts_header": "Contacts:",
        "cheer_select_msg_header": "Select Cheer Message",
        "cheer_btn_send_snowflake": "Send Warm Snowflake",
        "cheer_msg_1": "You worked so hard today!",
        "cheer_msg_2": "Cheering for your day from my heart",
        "cheer_msg_3": "Sending warm thoughts from afar",
        "cheer_msg_4": "May this snowflake bring you good luck",
        "pro_sub_desc_host": "Host subscription active. Shares Pro features with up to 3 companions.",
        "pro_sub_desc_member": "Using Pro features inherited from Host (%s).",
        "pro_sub_desc_trial": "Enjoy all Pro features free for 90 days after install. (%d days remaining)",
        "pro_sub_desc_expired": "90-day trial has ended. Pro features locked. Basic features remain free forever.",
        "pro_feat_focus_title": "Focus Shift Eye Training",
        "pro_feat_focus_sub": "Flexibility exercise for stiff eye focus muscles",
        "pro_feat_pursuit_title": "3D Orbital Smooth Pursuit",
        "pro_feat_pursuit_sub": "Eye muscle stretching on 3D Earth/Jupiter/Saturn orbits",
        "pro_feat_health_title": "Optional Health Connect Sync",
        "pro_feat_health_sub": "Battery recovery bonus from sleep and daily step count",
        "pro_feat_tone_title": "4 Premium App Color Tones",
        "pro_feat_tone_sub": "Custom theme colors: Blue, Peach, Lavender, Gray",
        "pro_share_card_title": "1 Subscription Protects 4 People",
        "pro_share_card_sub": "Gift free Pro access to family/friends with a 6-digit code",
        "pro_btn_view_details": "View IrisFit Pro Benefits ($39.99/yr)",
        "pro_btn_invite_members": "Invite 3 Companions / Enter Code",
        "settings_pro_banner_title": "IrisFit Pro Subscription & 4-Person Share",
        "settings_pro_banner_row1_title": "Pro Subscription ($4/mo + 3-month trial)",
        "settings_pro_banner_row1_sub": "Focus shift, Smooth pursuit, Health sync & 4-person share",
        "settings_pro_banner_row2_title": "Companion Share Invitation Code",
        "settings_pro_banner_row2_sub": "Generate invite code & manage companion connections",
        "timeline_card_sub_fmt": "00:00 ~ %s (%s) Battery trend every 30 mins",
        "metric_today_rest": "Today's Rest",
        "metric_monthly_streak": "Monthly Streak",
        "metric_total_training": "Total Workouts",
        "goals_current_challenging_fmt": "Currently Active Goals (%d)"
    },
    "ja": {
        "cheer_contacts_header": "連絡先友達:",
        "cheer_select_msg_header": "応援メッセージ選択",
        "cheer_btn_send_snowflake": "温かい雪の結晶を送る",
        "cheer_msg_1": "今日もお疲れ様でした！",
        "cheer_msg_2": "あなたの1日を心から応援します",
        "cheer_msg_3": "遠くから温かい気持ちを送ります",
        "cheer_msg_4": "小さな雪の結晶が幸運をもたらしますように",
        "pro_sub_desc_host": "ホスト決済により同伴者3人までPro機能が共有されています。",
        "pro_sub_desc_member": "ホスト（%s）さんの継承権限でPro機能を使用中です。",
        "pro_sub_desc_trial": "インストール後90日間、全Pro機能を無料体験できます。（残り%d日）",
        "pro_sub_desc_expired": "90日間の体験が終了しPro機能がロックされています。基本機能は永久無料です。",
        "pro_feat_focus_title": "遠近調節眼球トレーニング (Focus Shift)",
        "pro_feat_focus_sub": "凝り固まった目のピント筋肉を解きほぐす眼球体操",
        "pro_feat_pursuit_title": "3D 衛星追随眼球トレーニング (Smooth Pursuit)",
        "pro_feat_pursuit_sub": "地球・木星・土星・金星3D軌道による眼筋ストレッチ",
        "pro_feat_health_title": "選択型ヘルスケアデータ連携 (Health Connect)",
        "pro_feat_health_sub": "睡眠時間と歩数に基づくバッテリー回復ボーナス",
        "pro_feat_tone_title": "プレミアム4種アプリ色調 (Blue・Peach・Lavender・Gray)",
        "pro_feat_tone_sub": "自分らしさを加える高級テーマカラー4種",
        "pro_share_card_title": "1人決済で同伴者3人含む計4人Pro利用",
        "pro_share_card_sub": "6桁の招待コードで家族・パートナーにPro権限をプレゼント",
        "pro_btn_view_details": "IrisFit Pro サブスクリプション詳細 ($39.99/年)",
        "pro_btn_invite_members": "同伴者3人招待 / メンバーコード入力",
        "settings_pro_banner_title": "IrisFit Pro サブスクリプション & 4人共有",
        "settings_pro_banner_row1_title": "Pro サブスクリプション ($4/月 + 3ヶ月体験)",
        "settings_pro_banner_row1_sub": "遠近調節、視線追跡、ヘルス連携、色調4種 & 同伴者共有",
        "settings_pro_banner_row2_title": "同伴者4人共有招待コード",
        "settings_pro_banner_row2_sub": "招待コード生成および同伴者管理",
        "timeline_card_sub_fmt": "00:00 ~ %s (%s) 30分単位のバッテリー推移",
        "metric_today_rest": "本日の休憩",
        "metric_monthly_streak": "月間連続",
        "metric_total_training": "累計トレーニング",
        "goals_current_challenging_fmt": "現在挑戦中の目標 (%d個)"
    },
    "es": {
        "cheer_contacts_header": "Contactos:",
        "cheer_select_msg_header": "Seleccionar mensaje de ánimo",
        "cheer_btn_send_snowflake": "Enviar copo de nieve cálido",
        "cheer_msg_1": "¡Trabajaste muy duro hoy!",
        "cheer_msg_2": "Animando tu día de todo corazón",
        "cheer_msg_3": "Enviando cálidos pensamientos desde lejos",
        "cheer_msg_4": "Que este copo de nieve te traiga buena suerte",
        "pro_sub_desc_host": "Suscripción de anfitrión activa. Comparte Pro con hasta 3 compañeros.",
        "pro_sub_desc_member": "Usando funciones Pro heredadas del Anfitrión (%s).",
        "pro_sub_desc_trial": "Disfruta de Pro gratis durante 90 días. (%d días restantes)",
        "pro_sub_desc_expired": "Prueba de 90 días finalizada. Funciones de Pro bloqueadas. Funciones básicas gratis.",
        "pro_feat_focus_title": "Entrenamiento de enfoque (Focus Shift)",
        "pro_feat_focus_sub": "Ejercicio de flexibilidad para músculos oculares rígidos",
        "pro_feat_pursuit_title": "Seguimiento ocular 3D (Smooth Pursuit)",
        "pro_feat_pursuit_sub": "Estiramiento ocular en órbita 3D de Tierra, Júpiter, Saturno",
        "pro_feat_health_title": "Sincronización opcional con Health Connect",
        "pro_feat_health_sub": "Bonus de recuperación con datos de sueño y pasos",
        "pro_feat_tone_title": "4 Tonos de color premium para la app",
        "pro_feat_tone_sub": "Colores de tema personalizados: Azul, Melocotón, Lavanda, Gris",
        "pro_share_card_title": "1 Suscripción protege a 4 personas",
        "pro_share_card_sub": "Regala acceso Pro a familiares con un código de 6 dígitos",
        "pro_btn_view_details": "Ver beneficios de IrisFit Pro ($39.99/año)",
        "pro_btn_invite_members": "Invitar a 3 compañeros / Ingresar código",
        "settings_pro_banner_title": "Suscripción IrisFit Pro y pase para 4 personas",
        "settings_pro_banner_row1_title": "Suscripción Pro ($4/mes + 3 meses de prueba)",
        "settings_pro_banner_row1_sub": "Ajuste focal, seguimiento 3D, salud y pase compartido",
        "settings_pro_banner_row2_title": "Código de invitación para 4 compañeros",
        "settings_pro_banner_row2_sub": "Genera códigos y gestiona las conexiones de tus compañeros",
        "timeline_card_sub_fmt": "00:00 ~ %s (%s) Tendencia de batería cada 30 min",
        "metric_today_rest": "Descanso de hoy",
        "metric_monthly_streak": "Racha mensual",
        "metric_total_training": "Entrenamientos totales",
        "goals_current_challenging_fmt": "Objetivos activos actuales (%d)"
    },
    "zh": {
        "cheer_contacts_header": "通讯录好友：",
        "cheer_select_msg_header": "选择鼓励信息",
        "cheer_btn_send_snowflake": "发送温暖雪花",
        "cheer_msg_1": "今天真的辛苦了！",
        "cheer_msg_2": "衷心为你加油打气",
        "cheer_msg_3": "从远方寄去温暖的心意",
        "cheer_msg_4": "愿这片雪花为你带来好运",
        "pro_sub_desc_host": "房主订阅已生效，已与最多3位同伴共享Pro权益。",
        "pro_sub_desc_member": "正在使用来自房主(%s)继承的Pro权益。",
        "pro_sub_desc_trial": "安装后90天内免费体验所有Pro功能。（剩余体验：%d天）",
        "pro_sub_desc_expired": "90天体验已结束，Pro专属功能已锁定。基础功能永久免费。",
        "pro_feat_focus_title": "调节聚焦眼肌训练 (Focus Shift)",
        "pro_feat_focus_sub": "放松僵硬眼焦肌肉的眼球体操",
        "pro_feat_pursuit_title": "3D 卫星视线追踪 (Smooth Pursuit)",
        "pro_feat_pursuit_sub": "地球·木星·土星·金星 3D 轨道眼肌拉伸",
        "pro_feat_health_title": "可选健康数据关联 (Health Connect)",
        "pro_feat_health_sub": "基于睡眠时间和日常步数的电量恢复奖励",
        "pro_feat_tone_title": "高级 4 种应用色调 (Blue·Peach·Lavender·Gray)",
        "pro_feat_tone_sub": "增添个人风格的高级主题色彩 4 种",
        "pro_share_card_title": "一人订阅 4人共享 Pro 权益",
        "pro_share_card_sub": "凭6位邀请码免费赠送家人/伴侣 Pro 权限",
        "pro_btn_view_details": "查看 IrisFit Pro 权益详情 ($39.99/年)",
        "pro_btn_invite_members": "邀请 3 位同伴 / 输入成员邀请码",
        "settings_pro_banner_title": "IrisFit Pro 订阅与 4 人共享",
        "settings_pro_banner_row1_title": "Pro 订阅 ($4/月 + 3个月体验)",
        "settings_pro_banner_row1_sub": "调节聚焦、视线追踪、健康关联及4人共享",
        "settings_pro_banner_row2_title": "同伴 4 人共享邀请码",
        "settings_pro_banner_row2_sub": "生成邀请码及管理同伴关联",
        "timeline_card_sub_fmt": "00:00 ~ %s (已过 %s) 30分钟单位电量趋势",
        "metric_today_rest": "今日休息",
        "metric_monthly_streak": "月度连续",
        "metric_total_training": "累计训练",
        "goals_current_challenging_fmt": "当前挑战中的目标 (%d个)"
    },
    "fr": {
        "cheer_contacts_header": "Contacts :",
        "cheer_select_msg_header": "Sélectionner un message d'encouragement",
        "cheer_btn_send_snowflake": "Envoyer un flocon chaleureux",
        "cheer_msg_1": "Vous avez vraiment travaillé dur aujourd'hui !",
        "cheer_msg_2": "De tout cœur avec vous pour votre journée",
        "cheer_msg_3": "Envoi de pensées chaleureuses de loin",
        "cheer_msg_4": "Que ce flocon vous apporte de la chance",
        "pro_sub_desc_host": "Abonnement hôte actif. Partagé avec jusqu'à 3 compagnons.",
        "pro_sub_desc_member": "Utilisation des fonctions Pro héritées de l'hôte (%s).",
        "pro_sub_desc_trial": "Profitez de toutes les fonctions Pro gratuitement pendant 90j. (%dj restants)",
        "pro_sub_desc_expired": "L'essai de 90j est terminé. Les fonctions Pro sont verrouillées.",
        "pro_feat_focus_title": "Entraînement d'accommodation (Focus Shift)",
        "pro_feat_focus_sub": "Exercice de souplesse pour les muscles de mise au point",
        "pro_feat_pursuit_title": "Poursuite oculaire 3D (Smooth Pursuit)",
        "pro_feat_pursuit_sub": "Étirement des muscles oculaires sur orbites 3D",
        "pro_feat_health_title": "Synchronisation Santé optionnelle",
        "pro_feat_health_sub": "Bonus de récupération basé sur le sommeil et les pas",
        "pro_feat_tone_title": "4 Teintes de couleur d'application premium",
        "pro_feat_tone_sub": "Couleurs de thème personnalisées : Bleu, Pêche, Lavande, Gris",
        "pro_share_card_title": "1 Abonnement protège 4 personnes",
        "pro_share_card_sub": "Offrez l'accès Pro à vos proches avec un code à 6 chiffres",
        "pro_btn_view_details": "Voir les avantages IrisFit Pro ($39.99/an)",
        "pro_btn_invite_members": "Inviter 3 compagnons / Entrer le code",
        "settings_pro_banner_title": "Abonnement IrisFit Pro & Partage 4 personnes",
        "settings_pro_banner_row1_title": "Abonnement Pro ($4/mois + 3 mois d'essai)",
        "settings_pro_banner_row1_sub": "Accommodation, poursuite 3D, santé et partage 4 personnes",
        "settings_pro_banner_row2_title": "Code d'invitation pour 4 compagnons",
        "settings_pro_banner_row2_sub": "Générer un code et gérer les membres",
        "timeline_card_sub_fmt": "00:00 ~ %s (%s) Tendance de batterie toutes les 30 min",
        "metric_today_rest": "Repos du jour",
        "metric_monthly_streak": "Série mensuelle",
        "metric_total_training": "Entraînements totaux",
        "goals_current_challenging_fmt": "Objectifs actifs actuels (%d)"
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

print("Injected Spanish/Global audit keys into AppLocalization.kt successfully!")
