package com.example.myapplication.ai

import com.example.myapplication.ui.theme.AppColorTone

/**
 * Strongly typed actions Lumi AI Coach can execute directly across IrisFit
 * via 6-language voice/text commands or 1-tap Quick Action Chips.
 */
sealed interface LumiAction {
    data object StartRest30s : LumiAction
    data class StartFocusShift(val modeIndex: Int = -1) : LumiAction
    data class StartSmoothPursuit(val modeIndex: Int = -1) : LumiAction
    data object OpenEyeClarityCheck : LumiAction
    data class ChangeFontScale(val direction: FontDirection) : LumiAction
    data class ChangeColorTone(val tone: AppColorTone) : LumiAction
    data class ChangeLanguage(val langCode: String) : LumiAction
    data class ToggleOutingMode(val enable: Boolean) : LumiAction
    data class ChangeVoiceVolume(val direction: VolumeDirection) : LumiAction
    data class ChangeVoiceTone(val calm: Boolean) : LumiAction
    data object ShowLiveBriefing : LumiAction
    data object OpenCheerTab : LumiAction
    data object OpenQuickProfile : LumiAction
    data object OpenPaywall : LumiAction

    enum class FontDirection { UP, DOWN, RESET }
    enum class VolumeDirection { UP, DOWN, MUTE, UNMUTE }
}

/**
 * Deterministic 6-language (ko/en/ja/es/zh/fr) natural-language command parser for Lumi AI.
 * Runs instantly on-device with zero network requirement before falling back to conversational AI.
 */
object LumiActionRouter {

    fun parse(rawInput: String): LumiAction? {
        val q = rawInput.trim().lowercase()
        if (q.isBlank()) return null

        // 1. Font Scale commands
        if (containsAny(q,
                "기본 글씨", "원래 글씨", "원래 크기", "글씨 보통", "폰트 보통", "기본 크기",
                "default font", "normal font", "reset font", "normal text",
                "元のサイズ", "標準の文字", "tamaño normal", "fuente normal",
                "默认字体", "恢复字体", "taille normale", "police normale"
            )) return LumiAction.ChangeFontScale(LumiAction.FontDirection.RESET)

        if (containsAny(q,
                "글씨 크", "글자 크", "폰트 크", "글씨 키", "글자 키", "폰트 키", "글씨가 작", "크게 해",
                "bigger font", "larger font", "bigger text", "larger text", "increase font", "make text bigger",
                "文字を大き", "字を大きく", "フォントを大き",
                "letra más grande", "texto más grande", "texto grande", "fuente grande",
                "字体大", "字大", "放大字体", "字体调大",
                "texte plus grand", "police plus grande", "agrandir le texte"
            )) return LumiAction.ChangeFontScale(LumiAction.FontDirection.UP)

        if (containsAny(q,
                "글씨 작", "글자 작", "폰트 작", "글씨 줄", "글자 줄", "폰트 줄", "작게 해",
                "smaller font", "smaller text", "decrease font", "make text smaller",
                "文字を小さ", "字を小さく", "フォントを小さ",
                "letra más pequeña", "texto pequeño", "fuente pequeña",
                "字体小", "字小", "缩小字体", "字体调小",
                "texte plus petit", "police plus petite", "réduire le texte"
            )) return LumiAction.ChangeFontScale(LumiAction.FontDirection.DOWN)

        // 2. Voice Volume & Mute commands
        if (containsAny(q,
                "조용히", "음소거", "소리 꺼", "목소리 꺼", "말하지 마", "말 그만", "음성 꺼",
                "mute", "be quiet", "stop talking", "voice off", "sound off", "silence",
                "ミュート", "静かに", "声オフ", "音声オフ",
                "silencio", "silenciar", "apagar voz", "cállate",
                "静音", "闭嘴", "关闭语音", "别说话",
                "muet", "couper le son", "coupe la voix", "silence"
            )) return LumiAction.ChangeVoiceVolume(LumiAction.VolumeDirection.MUTE)

        if (containsAny(q,
                "소리 켜", "목소리 켜", "음성 켜", "말해줘", "음소거 해제",
                "unmute", "voice on", "sound on", "speak again",
                "音声オン", "声オン", "ミュート解除",
                "activar voz", "encender sonido", "quitar silencio",
                "打开语音", "开启声音", "取消静音",
                "activer la voix", "remettre le son"
            )) return LumiAction.ChangeVoiceVolume(LumiAction.VolumeDirection.UNMUTE)

        if (containsAny(q,
                "소리 키", "소리 크", "볼륨 키", "볼륨 크", "목소리 크", "크게 말", "안 들려", "소리가 작",
                "volume up", "louder", "speak louder", "increase volume", "turn up",
                "音量上げ", "大きく話", "声大きく", "ボリューム上げ",
                "subir volumen", "más alto", "habla más fuerte",
                "调大音量", "声音大", "大声点",
                "augmenter le volume", "plus fort", "monte le son"
            )) return LumiAction.ChangeVoiceVolume(LumiAction.VolumeDirection.UP)

        if (containsAny(q,
                "소리 줄", "소리 작", "볼륨 줄", "볼륨 작", "볼륨 낮", "목소리 작", "작게 말", "소리가 커",
                "volume down", "quieter", "softer", "decrease volume", "turn down", "lower volume",
                "音量下げ", "小さく話", "声小さく", "ボリューム下げ",
                "bajar volumen", "más bajo", "habla más bajo",
                "调小音量", "声音小", "小声点",
                "baisser le volume", "moins fort", "baisse le son"
            )) return LumiAction.ChangeVoiceVolume(LumiAction.VolumeDirection.DOWN)

        // 3. Voice Tone commands
        if (containsAny(q,
                "차분한 말투", "차분하게", "calm tone", "calm voice", "落ち着いた声",
                "tono tranquilo", "温柔语气", "沉稳语气", "ton calme"
            )) return LumiAction.ChangeVoiceTone(calm = true)

        if (containsAny(q,
                "다정한 말투", "친근한 말투", "활기찬 말투", "friendly tone", "friendly voice",
                "明るい声", "tono amigable", "亲切语气", "ton amical"
            )) return LumiAction.ChangeVoiceTone(calm = false)

        // 4. Outing Mode (YouTube / Reading Dust Lumi Overlay)
        val mentionsOuting = containsAny(q,
            "외출", "유튜브", "먼지", "오버레이", "다른 앱 위",
            "outing", "youtube", "overlay", "floating buddy", "dust lumi",
            "お出かけ", "オーバーレイ", "modo salida", "superposición",
            "外出模式", "悬浮窗", "mode sortie", "superposition"
        )
        if (mentionsOuting) {
            val wantsOff = containsAny(q,
                "꺼", "끄", "중지", "종료", "그만", "숨겨",
                "off", "stop", "disable", "hide", "close",
                "オフ", "止め", "終了", "apagar", "desactivar", "关闭", "停止", "désactiver", "arrêter"
            )
            return LumiAction.ToggleOutingMode(enable = !wantsOff)
        }

        // 5. Color Tone change commands
        val mentionsToneOrColor = containsAny(q,
            "색", "톤", "테마", "컬러", "배경",
            "color", "tone", "theme", "色", "テーマ", "カラー", "tono", "tema", "颜色", "色调", "主题", "couleur", "thème"
        )
        if (mentionsToneOrColor) {
            when {
                containsAny(q, "화이트", "하얀", "흰", "기본 톤", "white", "白", "blanco", "blanc") ->
                    return LumiAction.ChangeColorTone(AppColorTone.WHITE)
                containsAny(q, "초록", "그린", "에메랄드", "녹색", "green", "emerald", "緑", "verde", "绿", "vert") ->
                    return LumiAction.ChangeColorTone(AppColorTone.GREEN)
                containsAny(q, "파란", "파랑", "블루", "하늘", "blue", "青", "azul", "蓝", "bleu") ->
                    return LumiAction.ChangeColorTone(AppColorTone.BLUE)
                containsAny(q, "보라", "라벤더", "퍼플", "lavender", "purple", "紫", "lavanda", "紫", "lavande") ->
                    return LumiAction.ChangeColorTone(AppColorTone.LAVENDER)
                containsAny(q, "피치", "복숭아", "분홍", "핑크", "코랄", "peach", "pink", "coral", "桃", "ピーチ", "durazno", "melocotón", "蜜桃", "pêche") ->
                    return LumiAction.ChangeColorTone(AppColorTone.PEACH)
                containsAny(q, "그레이", "회색", "차콜", "gray", "grey", "グレー", "gris", "灰") ->
                    return LumiAction.ChangeColorTone(AppColorTone.GRAY)
            }
        }

        // 6. Language change commands
        val wantsSwitchLang = containsAny(q,
            "언어", "바꿔", "변경", "전환", "switch to", "change language", "in english", "speak english",
            "言語", "に変え", "idioma", "cambiar a", "切换", "语言", "langue", "passer en"
        )
        if (wantsSwitchLang) {
            when {
                containsAny(q, "한국어", "한글", "korean", "韓国語", "coreano", "韩语", "coréen") ->
                    return LumiAction.ChangeLanguage("ko")
                containsAny(q, "영어", "english", "英語", "inglés", "ingles", "英语", "英文", "anglais") ->
                    return LumiAction.ChangeLanguage("en")
                containsAny(q, "일본어", "일어", "japanese", "日本語", "japonés", "japones", "日语", "japonais") ->
                    return LumiAction.ChangeLanguage("ja")
                containsAny(q, "스페인어", "spanish", "スペイン語", "español", "espanol", "西班牙语", "espagnol") ->
                    return LumiAction.ChangeLanguage("es")
                containsAny(q, "중국어", "중문", "chinese", "中国語", "chino", "中文", "汉语", "chinois") ->
                    return LumiAction.ChangeLanguage("zh")
                containsAny(q, "프랑스어", "불어", "french", "フランス語", "francés", "frances", "法语", "français", "francais") ->
                    return LumiAction.ChangeLanguage("fr")
            }
        }

        // 7. Quick Profile / Avatar picker
        if (containsAny(q,
                "프로필", "얼굴 바", "아바타", "캐릭터 바",
                "profile", "avatar", "change face", "プロフィール", "perfil", "头像", "profil"
            )) return LumiAction.OpenQuickProfile

        // 8. 6-Step Eye Care Checkup (clarity, line blur, grid, contrast, color, blink/dryness)
        if (containsAny(q,
                "시력 검사", "눈 검사", "자가점검", "자가 점검", "6단계", "선 번짐", "난시", "바둑판", "격자", "색감", "건조도", "선명도", "40cm", "셀프 검사",
                "eye check", "eye checkup", "clarity test", "vision check", "eye exam", "6-step", "astigmatism", "grid check", "color check",
                "視力チェック", "目のチェック", "6段階", "線のにじみ", "マス目", "色の見え方",
                "prueba visual", "examen visual", "chequeo ocular", "6 pasos", "cuadrícula",
                "视力测试", "护眼检测", "6步", "方格", "色彩辨识", "线条平衡",
                "test visuel", "examen visuel", "bilan visuel", "6 étapes", "grille"
            )) return LumiAction.OpenEyeClarityCheck

        // 9. Eye Training: Specific Focus & Blink modes (0..7) and Smooth Pursuit modes (0..7)
        if (containsAny(q, "두 눈 모으", "폭주", "eye teaming", "寄り目", "reunión", "聚散", "rapproche"))
            return LumiAction.StartFocusShift(modeIndex = 4)
        if (containsAny(q, "계단 초점", "3단", "focus ladder", "3段ピント", "escalera", "阶梯对焦", "escalier"))
            return LumiAction.StartFocusShift(modeIndex = 5)
        if (containsAny(q, "창밖", "6m", "먼 곳 휴식", "20-20", "window rest", "窓の外", "ventana", "窗外", "fenêtre"))
            return LumiAction.StartFocusShift(modeIndex = 6)
        if (containsAny(q, "따뜻한 눈", "눈 감기 휴식", "closed-eye", "閉眼", "descanso cálido", "闭眼休憩", "repos tiède"))
            return LumiAction.StartFocusShift(modeIndex = 7)
        if (containsAny(q, "좌우 번갈", "left-right", "左右交互", "izquierda-derecha", "左右交替", "gauche-droite"))
            return LumiAction.StartFocusShift(modeIndex = 3)
        if (containsAny(q, "물결 이완", "파동", "ripple", "波紋", "ondas", "波纹", "ondes"))
            return LumiAction.StartFocusShift(modeIndex = 2)
        if (containsAny(q,
                "깜빡임 훈련", "깜빡이기 훈련", "블링크 훈련", "완전 깜빡임", "blink training", "blink exercise", "full blink",
                "まばたきトレーニング", "うるおいまばたき", "entrenamiento de parpadeo", "眨眼训练", "exercice de clignement"
            )) return LumiAction.StartFocusShift(modeIndex = 1)
        if (containsAny(q,
                "원근", "초점 훈련", "초점 운동", "포커스", "근거리", "가까이 멀리",
                "focus shift", "near far", "focus training", "遠近", "フォーカストレーニング",
                "cambio de enfoque", "远近调焦", "变焦训练", "mise au point"
            )) return LumiAction.StartFocusShift(modeIndex = -1)

        if (containsAny(q, "대각선", "x자", "diagonal", "斜めx", "estiramiento en x", "斜向x", "en x"))
            return LumiAction.StartSmoothPursuit(modeIndex = 4)
        if (containsAny(q, "달팽이", "나선", "spiral", "うずまき", "espiral", "螺旋", "spirale"))
            return LumiAction.StartSmoothPursuit(modeIndex = 5)
        if (containsAny(q, "포인트 점프", "4방향", "4-point", "ポイント移動", "4 puntos", "定点跳转", "4 points"))
            return LumiAction.StartSmoothPursuit(modeIndex = 6)
        if (containsAny(q, "마름모", "끝점 머물기", "diamond", "ひし形", "rombo", "菱形", "losange"))
            return LumiAction.StartSmoothPursuit(modeIndex = 7)
        if (containsAny(q, "s자", "s-wave", "s字", "ola s", "s形", "vague s"))
            return LumiAction.StartSmoothPursuit(modeIndex = 3)
        if (containsAny(q, "큰 원", "양방향 원", "big circle", "two-way circle", "大きな円", "círculo doble", "大圆", "grand cercle"))
            return LumiAction.StartSmoothPursuit(modeIndex = 2)
        if (containsAny(q, "세로 8", "8자 운동", "팔자 운동", "figure-8", "縦8", "ocho vertical", "8字", "huit vertical"))
            return LumiAction.StartSmoothPursuit(modeIndex = 1)
        if (containsAny(q,
                "시선 추적", "눈동자 추적", "눈 추적", "∞", "무한대", "스트레칭",
                "smooth pursuit", "eye tracking", "pursuit", "eye stretch", "視線追跡",
                "seguimiento visual", "视线追踪", "suivi visuel", "suivi oculaire"
            )) return LumiAction.StartSmoothPursuit(modeIndex = -1)

        // 10. Instant 30s Eye Rest
        if (containsAny(q,
                "30초", "눈 쉬", "쉬자", "쉬고 싶", "휴식 시작", "휴식 하자", "휴식하자", "타이머",
                "start rest", "take a rest", "eye rest", "30s rest", "take a break",
                "30秒", "休憩しよう", "目を休め", "descanso de 30", "descansar ojos", "empezar descanso",
                "休息30秒", "开始休息", "护眼休息", "pause de 30", "reposer mes yeux", "lancer une pause"
            )) return LumiAction.StartRest30s

        // 11. Live Health / Battery / Sleep Briefing
        if (containsAny(q,
                "브리핑", "눈 상태", "배터리 어때", "배터리 몇", "배터리 알려", "오늘 어때", "수면 어때", "리포트",
                "my battery", "how are my eyes", "eye status", "briefing", "today summary", "check status",
                "バッテリー", "目の状態", "今日の状態", "mi batería", "estado ocular", "resumen de hoy",
                "电量多少", "眼部状态", "今日报告", "ma batterie", "bilan du jour", "état de mes yeux"
            )) return LumiAction.ShowLiveBriefing

        // 12. Cheer & Lumi Friends Collection
        if (containsAny(q,
                "응원", "눈사람", "루미 프렌즈", "도감", "컬렉션", "친구한테",
                "cheer", "snowman", "lumi friends", "collection", "gallery",
                "応援", "雪だるま", "ルミフレンズ", "図鑑", "ánimo", "muñeco", "colección",
                "应援", "雪人", "露米伙伴", "图鉴", "encouragement", "bonhomme", "amis de lumi"
            )) return LumiAction.OpenCheerTab

        // 13. Pro Benefits / Paywall
        if (containsAny(q,
                "프로 혜택", "구독", "결제", "유료", "pro plan", "upgrade to pro", "subscribe", "paywall",
                "proプラン", "購読", "suscripción", "会员", "订阅", "abonnement"
            )) return LumiAction.OpenPaywall

        return null
    }

    private fun containsAny(text: String, vararg tokens: String): Boolean =
        tokens.any { text.contains(it) }
}
