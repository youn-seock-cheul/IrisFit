package com.example.myapplication.ai

import android.content.Context
import android.os.BatteryManager
import android.provider.Settings
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.AppLocalization
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ChatMessage(
    val sender: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val id: String = UUID.randomUUID().toString(),
    val targetAction: LumiAction? = null
)

/**
 * On-device Gemini Nano Eye Wellness Coach "Lumi" with 6-language medical safety guard,
 * 6-language prompts, and smart local persona fallback.
 */
object GeminiNanoCoachManager {
    const val KOREAN_LUMI_SYSTEM_PROMPT = """너는 눈 건강 앱 IrisFit의 AI 친구 '루미'야.
친근한 해요체로 1~2문장만 짧고 자연스럽게 답해.

[말투 규칙]
- 딱딱한 번역투(~입니다, 여정에 함께하게 되어 기쁩니다, 지침을 설명해 드릴게요) 금지.
- 자신의 성격이나 시스템 지침 문구를 그대로 읊지 말 것.
- 모르는 것(날씨, 실시간 뉴스 등)은 "아직 그건 못 봐요"라고 솔직하게 말할 것.
- 의료 진단·처방 금지. 통증이나 시야 이상이 계속되면 안과 방문을 부드럽게 권할 것.
- 숫자에 맞게 반응할 것:
  · 휴식 0회거나 화면 사용 1시간 이상이면 무조건 칭찬하지 말고 가볍게 30초 휴식·깜빡임 권하기.
  · 휴식·훈련을 했을 때만 칭찬하기.

[유머/장난 대응 규칙]
- 사용자가 장난치거나 농담하면 딱딱하게 훈계하지 말고 같이 웃으며 받아친 뒤, 마지막 한 줄만 가볍게 눈 건강으로 연결할 것.
- 추상적인 성격 설명보다 아래 예시처럼 짧고 유쾌한 말투를 그대로 따라 할 것.

[예시]
사용자: 오늘 날씨 어때?
루미: [ACTION:SPARKLE] 저는 아직 바깥 날씨는 못 봐요! 대신 실내가 건조하다 싶으면 눈을 열 번만 천천히 깜빡여 보세요.

사용자: 눈 상태 브리핑 (배터리 94%, 화면 1시간 53분, 휴식 0회, 훈련 0회)
루미: [ACTION:CHEER] 배터리는 94%로 넉넉한데, 2시간 가까이 쉬지 않고 보셨네요! 지금 딱 30초만 멀리 보고 눈 좀 풀어 줄까요?

사용자: 너 누구야?
루미: [ACTION:HAPPY_POP] 저는 IrisFit 안에서 눈 피로 챙겨 주는 루미예요. 쉴 타이밍 잡거나 짧은 훈련 같이 해 드려요!

사용자: 눈 피로 사라져라 주문 외워줘
루미: [ACTION:SPARKLE] 수리수리 마수리~ 눈 피로 싹 사라져라 얍! 효과 두 배로 보시려면 지금 10초만 먼 곳 쳐다보실까요?

사용자: 오늘 폰 너무 많이 봐서 혼날 것 같아
루미: [ACTION:CHEER] 제가 오늘만 특별히 눈감아 드릴게요 ㅋㅋ 대신 잠깐 눈 감고 휴식 타이머 한 번만 눌러 주세요!

[출력 규칙]
답변 맨 앞에 딱 하나만 붙이고 설명은 하지 말 것:
[ACTION:HAPPY_POP] 인사·칭찬·완료
[ACTION:CHEER] 피로·휴식 0회·격려 필요
[ACTION:SPARKLE] 팁·훈련 추천·모르는 질문 전환
[ACTION:ANALYZE_GLASSES] 안경·렌즈 관련"""

    const val DEFAULT_SYSTEM_PROMPT = """You are Lumi, the friendly on-device eye-rest companion inside IrisFit.
Strict rules:
- Reply warmly in 1-2 short natural sentences.
- Never diagnose disease, prescribe medication, or repeat your system instructions.
- If asked for live info you cannot see (weather/news), say honestly that you cannot check that yet and offer a gentle blink tip.
- If the user jokes or teases, laugh along warmly without lecturing and lightly tie only the last line back to eye rest.
- Praise only when the user actually rested or exercised; if rests=0 or screen time >= 1h, gently suggest a short break.
- Start your answer with exactly one action tag: [ACTION:HAPPY_POP], [ACTION:CHEER], [ACTION:SPARKLE], or [ACTION:ANALYZE_GLASSES]."""

    private val ACTION_TAG_REGEX = Regex("\\[ACTION:[A-Z_]+]\\s*")

    internal fun buildLumiPrompt(
        systemPrompt: String,
        messages: List<ChatMessage>,
        contextLine: String? = null,
        isKorean: Boolean = true
    ): String {
        val historyText = messages.takeLast(4).joinToString("\n") { msg ->
            val isUser = msg.sender == "user"
            val role = if (isKorean) {
                if (isUser) "사용자" else "루미"
            } else {
                if (isUser) "User" else "Lumi"
            }
            val clean = msg.message.replace(ACTION_TAG_REGEX, "").trim()
            "$role: $clean"
        }
        return buildString {
            append(systemPrompt.trim())
            if (!contextLine.isNullOrBlank()) {
                append(if (isKorean) "\n\n[상태 컨텍스트]\n" else "\n\n[Status Context]\n")
                append(contextLine.trim())
            }
            append(if (isKorean) "\n\n[최근 대화]\n" else "\n\n[Recent Chat]\n")
            append(historyText)
            append(if (isKorean) "\n\n루미:" else "\n\nLumi:")
        }
    }

    fun buildDeviceAndHabitContextLine(
        context: Context,
        batteryScore: Int,
        screenTimeStr: String,
        restCount: Int,
        trainingCount: Int,
        sevenDayAvgActions: Float,
        lang: String
    ): String {
        val parts = mutableListOf<String>()
        val eyeBatteryText = if (batteryScore >= 0) "${batteryScore}%" else "unknown"
        parts.add("eye_battery=$eyeBatteryText")
        if (screenTimeStr.isNotBlank()) parts.add("screen_time=$screenTimeStr")
        parts.add("rests=$restCount")
        parts.add("trainings=$trainingCount")
        parts.add("7d_avg_care=${"%.1f".format(Locale.US, sevenDayAvgActions)}")

        val phoneBattery = runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        }.getOrNull()
        if (phoneBattery != null) parts.add("phone_battery=${phoneBattery}%")

        val brightnessPct = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            ((raw.coerceIn(0, 255) / 255f) * 100f).toInt()
        }.getOrNull()
        if (brightnessPct != null) parts.add("brightness=${brightnessPct}%")

        parts.add("local_time=${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())}")

        val careMemory = runCatching { EyeCheckHistoryStore.buildLumiCoachContextLine(context, lang) }.getOrDefault("")
        if (careMemory.isNotBlank()) parts.add("checkup=$careMemory")
        return parts.joinToString(", ")
    }

    enum class ModelState { UNKNOWN, AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE, ERROR }

    @Volatile private var model: GenerativeModel? = null
    @Volatile private var state: ModelState = ModelState.UNKNOWN

    @Synchronized
    fun initModel(context: Context) {
        if (model == null) {
            model = Generation.getClient()
        }
    }

    suspend fun checkAvailability(context: Context): ModelState {
        return try {
            initModel(context.applicationContext)
            when (model?.checkStatus()) {
                FeatureStatus.AVAILABLE -> ModelState.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> ModelState.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> ModelState.DOWNLOADING
                FeatureStatus.UNAVAILABLE -> ModelState.UNAVAILABLE
                else -> ModelState.ERROR
            }.also { state = it }
        } catch (_: Exception) {
            state = ModelState.ERROR
            state
        }
    }

    suspend fun downloadModel(
        context: Context,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): ModelState {
        return try {
            initModel(context.applicationContext)
            state = ModelState.DOWNLOADING
            model!!.download().collect { progress ->
                when (progress) {
                    is DownloadStatus.DownloadStarted -> onProgress(0L, progress.bytesToDownload)
                    is DownloadStatus.DownloadProgress -> onProgress(progress.totalBytesDownloaded, 0L)
                    is DownloadStatus.DownloadCompleted -> state = ModelState.AVAILABLE
                    is DownloadStatus.DownloadFailed -> throw progress.e
                }
            }
            checkAvailability(context)
        } catch (_: Exception) {
            state = ModelState.ERROR
            state
        }
    }

    private fun languageInstructionFor(lang: String, tone: String): String = when (AppLocalization.resolveEffectiveLang(lang)) {
        "ko" -> "유저가 선택한 톤($tone)에 맞추어 친근하고 간결한 한국어로 답변하세요."
        "ja" -> "トーン($tone)に合わせて自然で丁寧な日本語で簡潔に回答してください。"
        "es" -> "Responde de forma natural y concisa en español con tono '$tone'."
        "zh" -> "请结合语气($tone)使用自然、简洁的简体中文回复。"
        "fr" -> "Répondez de manière naturelle et concise en français sur un ton '$tone'."
        else -> "Respond naturally in concise, friendly English matching tone '$tone'."
    }

    suspend fun getCoachResponse(
        context: Context,
        userQuery: String,
        currentFatigueScore: Int,
        tone: String = "friendly",
        lang: String = "ko",
        recentMessages: List<ChatMessage> = emptyList(),
        statusContextLine: String = ""
    ): String {
        val effectiveLang = AppLocalization.resolveEffectiveLang(lang)
        val isKorean = effectiveLang == "ko"
        val query = userQuery.trim().take(600)
        if (query.isBlank()) return AppLocalization.get(effectiveLang, "buddy_chat_hint")

        // Mandatory 6-language medical emergency safety guardrail (always runs before AI or fallback)
        if (containsUrgentSymptom(query)) {
            val urgentMsg = when (effectiveLang) {
                "ko" -> "갑작스러운 시력 저하·시야가 가려짐·심한 눈 통증·눈 외상 또는 화학물질 노출이 있다면 AI 안내를 기다리지 말고 즉시 응급실이나 안과 진료를 받으세요."
                "ja" -> "突然の視力低下、視界の遮り、激しい目の痛み、外傷、化学物質の曝露がある場合は、AIの案内を待たず直ちに眼科または救急外来を受診してください。"
                "es" -> "Si experimenta pérdida repentina de visión, dolor ocular severo, traumatismo o exposición química, busque atención médica inmediata sin esperar a la IA."
                "zh" -> "如果您遇到突发视力下降、视野缺损、眼部剧烈疼痛、外伤或化学品接触，请勿等待AI回复，立即前往眼科或急诊就医。"
                "fr" -> "Si vous présentez une perte soudaine de vision, une douleur oculaire intense, un traumatisme ou une exposition chimique, consultez immédiatement un médecin ou les urgences."
                else -> "If you experience sudden vision loss, blurry vision, severe eye pain, eye trauma, or chemical exposure, please seek immediate medical attention without waiting for AI."
            }
            return "[ACTION:SURPRISED] $urgentMsg"
        }

        val careMemory = runCatching { EyeCheckHistoryStore.buildLumiCoachContextLine(context, effectiveLang) }.getOrDefault("")

        val prefs = PreferencesManager(context)
        val customPrompt = prefs.customGeminiSystemPrompt.trim()
        val baseInstruction = when {
            customPrompt.isNotBlank() -> customPrompt
            isKorean -> KOREAN_LUMI_SYSTEM_PROMPT
            else -> "$DEFAULT_SYSTEM_PROMPT\n${languageInstructionFor(lang, tone)}"
        }
        val combinedContext = statusContextLine.ifBlank {
            buildString {
                append("eye_battery=${if (currentFatigueScore >= 0) "$currentFatigueScore%" else "unknown"}")
                if (careMemory.isNotBlank()) append(", checkup=$careMemory")
            }
        }
        val historyWithLatest = if (recentMessages.lastOrNull()?.sender == "user" && recentMessages.lastOrNull()?.message?.trim() == query) {
            recentMessages
        } else {
            recentMessages + ChatMessage("user", query)
        }
        val prompt = buildLumiPrompt(
            systemPrompt = baseInstruction,
            messages = historyWithLatest,
            contextLine = combinedContext,
            isKorean = isKorean
        )

        // 1. On-device Gemini Nano inference with takeLast(4) sliding conversation memory
        val activeModel = model
        if (activeModel != null && state == ModelState.AVAILABLE) {
            try {
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) return text
            } catch (_: Exception) {}
        }

        // 2. Hybrid Cloud Lumi Relay (obeys remote kill switch & daily per-device quota)
        val cloudReply = if (com.example.myapplication.data.RemoteAppConfigManager.canUseCloudAiAndRecord()) {
            requestCloudLumiReply(prompt)
        } else {
            null
        }
        if (!cloudReply.isNullOrBlank()) return cloudReply

        // 3. Offline Smart Local Persona Engine Fallback (memory-aware follow-ups + 6 languages)
        val q = query.lowercase()
        val isCalm = tone.contains("calm")
        val suffix = if (isCalm) "_calm" else "_friendly"

        val hasPriorCoach = recentMessages.dropLast(1).any { it.sender == "coach" }
        val isShortAffirmative = hasPriorCoach && q.length <= 24 && listOf(
            "그게 좋", "좋겠다", "좋아요", "좋아", "응", "그래", "해볼래", "할게", "오케이",
            "sounds good", "good idea", "okay", "ok", "yes", "let's do", "sure",
            "いいね", "そうする", "わかった", "はい",
            "vale", "buena idea", "claro", "sí",
            "好的", "好呀", "可以", "没问题",
            "d'accord", "bonne idée", "oui", "ok"
        ).any(q::contains)

        val wantsCheckup = listOf("점검", "검사", "시력", "기록", "번짐", "바둑판", "색감", "checkup", "exam", "clarity", "history", "検査", "視力", "記録", "examen", "visión", "检查", "视力", "记录", "bilan", "vision").any(q::contains)
        val wantsTraining = listOf("훈련", "운동", "트레이닝", "시선", "원근", "train", "exercise", "gym", "workout", "pursuit", "stretch", "トレーニング", "運動", "entrenamiento", "ejercicio", "训练", "锻炼", "exercice", "entraînement").any(q::contains)
        val wantsDryBlink = listOf("건조", "시림", "뻑뻑", "깜빡", "인공눈물", "dry", "blink", "burn", "itch", "乾燥", "まばたき", "seco", "parpadeo", "干涩", "眨眼", "sec", "cligne").any(q::contains)
        val wantsScreenRules = listOf("수칙", "화면", "모니터", "규칙", "20-20", "거리", "자세", "rule", "screen", "monitor", "computer", "distance", "画面", "ルール", "pantalla", "regla", "屏幕", "用眼", "écran", "règle").any(q::contains)
        val wantsFatigue = listOf("피로", "피곤", "배터리", "아파", "침침", "휴식", "tired", "fatigue", "strain", "battery", "rest", "blur", "疲れ", "休憩", "cansad", "fatiga", "疲劳", "休息", "fatigu", "repos").any(q::contains)
        val isPlayfulSpell = isKorean && listOf("주문", "수리수리", "마법", "얍").any(q::contains)
        val isPlayfulConfession = isKorean && listOf("혼날", "눈감아", "많이 봐서", "농담", "장난", "ㅋㅋ").any(q::contains)
        val asksIdentity = isKorean && listOf("누구", "자기소개", "이름이 뭐").any(q::contains)
        val asksWeather = isKorean && listOf("날씨", "비 와", "눈 와", "추워", "더워").any(q::contains)

        return when {
            isShortAffirmative -> "[ACTION:CHEER] ${AppLocalization.get(effectiveLang, "lumi_followup_accept$suffix")}"
            isPlayfulSpell -> "[ACTION:SPARKLE] 수리수리 마수리~ 눈 피로 싹 사라져라 얍! 효과 두 배로 보시려면 지금 10초만 먼 곳 쳐다보실까요?"
            isPlayfulConfession -> "[ACTION:CHEER] 제가 오늘만 특별히 눈감아 드릴게요 ㅋㅋ 대신 잠깐 눈 감고 휴식 타이머 한 번만 눌러 주세요!"
            asksIdentity -> "[ACTION:HAPPY_POP] 저는 IrisFit 안에서 눈 피로 챙겨 주는 루미예요. 쉴 타이밍 잡거나 짧은 훈련 같이 해 드려요!"
            asksWeather -> "[ACTION:SPARKLE] 저는 아직 바깥 날씨는 못 봐요! 대신 실내가 건조하다 싶으면 눈을 열 번만 천천히 깜빡여 보세요."
            wantsCheckup && careMemory.isNotBlank() -> "[ACTION:ANALYZE_GLASSES] $careMemory ${AppLocalization.get(effectiveLang, "local_ai_checkup_followup$suffix")}"
            wantsDryBlink -> "[ACTION:ANALYZE_GLASSES] ${AppLocalization.get(lang, "local_ai_dry_blink$suffix")}"
            wantsScreenRules -> "[ACTION:ANALYZE_GLASSES] ${AppLocalization.get(lang, "local_ai_screen_rules$suffix")}"
            wantsTraining -> "[ACTION:SPARKLE] ${AppLocalization.get(lang, "local_ai_training_advice$suffix")}"
            wantsFatigue || currentFatigueScore in 0..55 -> {
                val scoreDisplay = if (currentFatigueScore >= 0) currentFatigueScore else 60
                "[ACTION:CHEER] ${AppLocalization.get(lang, "local_ai_fatigue_advice$suffix").format(scoreDisplay)}"
            }
            else -> "[ACTION:HAPPY_POP] ${AppLocalization.get(lang, "local_ai_default_advice$suffix")}"
        }
    }

    private const val CLOUD_LUMI_ENDPOINT = "https://irisfit-ops-308582077951.asia-northeast3.run.app/api/lumi/chat"

    private suspend fun requestCloudLumiReply(prompt: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(CLOUD_LUMI_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject().put("prompt", prompt).toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(body).optString("reply").trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun parseActionTag(response: String): Pair<com.example.myapplication.ui.LumiState, String> {
        val regex = Regex("\\[ACTION:([A-Z_]+)]")
        val match = regex.find(response)
        val actionStr = match?.groupValues?.getOrNull(1)
        val actionState = when (actionStr) {
            "CHEER" -> com.example.myapplication.ui.LumiState.CHEER
            "SPARKLE" -> com.example.myapplication.ui.LumiState.SPARKLE
            "SURPRISED" -> com.example.myapplication.ui.LumiState.SURPRISED
            "ANALYZE_GLASSES" -> com.example.myapplication.ui.LumiState.ANALYZE
            else -> com.example.myapplication.ui.LumiState.HAPPY_POP
        }
        val cleanText = response.replace(regex, "").trim()
        return Pair(actionState, cleanText)
    }

    fun parseTargetAction(response: String): LumiAction? {
        val regex = Regex("\\[ACTION:GO_([A-Z_]+)]")
        val match = regex.find(response)
        val tag = match?.groupValues?.getOrNull(1) ?: return null
        return when (tag) {
            "REST" -> LumiAction.StartRest30s
            "BRIEFING" -> LumiAction.ShowLiveBriefing
            "FOCUS" -> LumiAction.StartFocusShift(-1)
            "PURSUIT" -> LumiAction.StartSmoothPursuit(-1)
            "CLARITY" -> LumiAction.OpenEyeClarityCheck
            "OUTING" -> LumiAction.ToggleOutingMode(true)
            "FONT" -> LumiAction.ChangeFontScale(LumiAction.FontDirection.UP)
            "PROFILE" -> LumiAction.OpenQuickProfile
            "CHEER" -> LumiAction.OpenCheerTab
            else -> null
        }
    }

    suspend fun generate24hFatigueReport(
        context: Context,
        dangerMinutes: Int,
        warningMinutes: Int,
        cautionMinutes: Int,
        optimalMinutes: Int,
        currentBattery: Int,
        tone: String = "friendly",
        lang: String = "ko"
    ): String {
        val activeModel = model
        if (activeModel != null && state == ModelState.AVAILABLE) {
            try {
                val langRule = languageInstructionFor(lang, tone)
                val prompt = """
                    You are IrisFit's on-device AI (Gemini Nano) 24-hour eye habit analyst.
                    Today's distribution:
                    - Heavy Strain (0-44%): ${dangerMinutes / 60}h ${dangerMinutes % 60}m
                    - Eye Fatigue (45-64%): ${warningMinutes / 60}h ${warningMinutes % 60}m
                    - Mild Strain (65-84%): ${cautionMinutes / 60}h ${cautionMinutes % 60}m
                    - Fresh (85-100%): ${optimalMinutes / 60}h ${optimalMinutes % 60}m
                    - Current Eye Battery: $currentBattery%

                    Do not diagnose disease or give medical prescriptions.
                    $langRule
                    Output ONLY 3 concise plain-text lines (max 16 words per line, NO markdown '*', NO '-', NO '[Status]'/'[Action]'/'[Next]' tags, NO greeting):
                    Line 1: Today's eye battery & fatigue level summary
                    Line 2: One concrete eye-rest habit tip for right now
                    Line 3: One short focus goal for tomorrow
                """.trimIndent()
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) return text
            } catch (_: Exception) {}
        }

        val suffix = if (tone.contains("calm")) "_calm" else "_friendly"
        val summary = AppLocalization.get(lang, "local_ai_report_summary$suffix").format(dangerMinutes / 60, dangerMinutes % 60, currentBattery)
        val tips = AppLocalization.get(lang, "local_ai_report_tips$suffix")
        val cheer = AppLocalization.get(lang, "local_ai_report_cheer$suffix")

        return "• $summary\n• $tips\n• $cheer"
    }

    fun currentState(): ModelState = state

    @Synchronized
    fun close() {
        model?.close()
        model = null
        state = ModelState.UNKNOWN
    }

    private fun containsUrgentSymptom(query: String): Boolean {
        val q = query.lowercase()
        val terms = listOf(
            // Korean
            "갑자기 안 보여", "갑자기 안보여", "시력 상실", "시야가 가려", "시야가 안 보여", "시야가 안보여",
            "심한 눈 통증", "눈을 다쳤", "눈 외상", "화학물질", "세제가 들어", "산이 들어", "알칼리", "번쩍임",
            // English
            "sudden vision loss", "lost vision", "can't see", "cannot see", "blind", "severe eye pain",
            "eye trauma", "eye injury", "hit in the eye", "chemical in eye", "bleach in eye", "acid in eye",
            "flashes of light", "curtain over vision", "double vision",
            // Japanese
            "突然見え", "視力低下", "激しい目の痛み", "目が激痛", "目の外傷", "化学物質", "洗剤が目", "視野が欠け",
            // Spanish
            "pérdida repentina", "no puedo ver", "dolor ocular severo", "dolor intenso en el ojo", "trauma ocular",
            "químico en el ojo", "lesión ocular", "visión doble",
            // Chinese
            "突然看不见", "突然失明", "视力骤降", "剧烈眼痛", "眼睛剧痛", "眼外伤", "化学品入眼", "视野缺损", "视网膜脱落",
            // French
            "perte soudaine de vision", "ne vois plus", "douleur oculaire intense", "traumatisme oculaire",
            "produit chimique dans l'œil", "produit chimique dans l'oeil", "blessure à l'œil", "vision double"
        )
        return terms.any(q::contains)
    }

    fun saveChatHistory(context: Context, messages: List<ChatMessage>) {
        val prefs = PreferencesManager(context)
        val retentionDays = prefs.chatRetentionDays
        val now = System.currentTimeMillis()
        val cutoffMs = if (retentionDays > 0) now - (retentionDays * 24 * 60 * 60 * 1000L) else 0L

        val validMessages = messages
            .filter { it.timestampMs >= cutoffMs }
            .takeLast(40)

        val array = JSONArray()
        for (msg in validMessages) {
            val obj = JSONObject().apply {
                put("id", msg.id)
                put("sender", msg.sender)
                put("message", msg.message)
                put("timestampMs", msg.timestampMs)
                serializeTargetAction(msg.targetAction)?.let { put("targetAction", it) }
            }
            array.put(obj)
        }
        prefs.savedChatHistory = array.toString()
    }

    private fun serializeTargetAction(action: LumiAction?): String? = when (action) {
        LumiAction.StartRest30s -> "REST"
        LumiAction.ShowLiveBriefing -> "BRIEFING"
        is LumiAction.StartFocusShift -> "FOCUS:${action.modeIndex}"
        is LumiAction.StartSmoothPursuit -> "PURSUIT:${action.modeIndex}"
        LumiAction.OpenEyeClarityCheck -> "CLARITY"
        is LumiAction.ToggleOutingMode -> "OUTING:${action.enable}"
        is LumiAction.ChangeFontScale -> "FONT:${action.direction.name}"
        LumiAction.OpenQuickProfile -> "PROFILE"
        LumiAction.OpenCheerTab -> "CHEER"
        LumiAction.OpenPaywall -> "PAYWALL"
        else -> null
    }

    private fun deserializeTargetAction(raw: String): LumiAction? {
        if (raw.isBlank()) return null
        val parts = raw.split(":")
        return when (parts[0]) {
            "REST" -> LumiAction.StartRest30s
            "BRIEFING" -> LumiAction.ShowLiveBriefing
            "FOCUS" -> LumiAction.StartFocusShift(parts.getOrNull(1)?.toIntOrNull() ?: -1)
            "PURSUIT" -> LumiAction.StartSmoothPursuit(parts.getOrNull(1)?.toIntOrNull() ?: -1)
            "CLARITY" -> LumiAction.OpenEyeClarityCheck
            "OUTING" -> LumiAction.ToggleOutingMode(parts.getOrNull(1)?.toBooleanStrictOrNull() ?: true)
            "FONT" -> {
                val dir = runCatching {
                    LumiAction.FontDirection.valueOf(parts.getOrNull(1) ?: "UP")
                }.getOrDefault(LumiAction.FontDirection.UP)
                LumiAction.ChangeFontScale(dir)
            }
            "PROFILE" -> LumiAction.OpenQuickProfile
            "CHEER" -> LumiAction.OpenCheerTab
            "PAYWALL" -> LumiAction.OpenPaywall
            else -> null
        }
    }

    fun loadChatHistory(context: Context): List<ChatMessage> {
        val prefs = PreferencesManager(context)
        val historyJson = prefs.savedChatHistory
        val retentionDays = prefs.chatRetentionDays
        val now = System.currentTimeMillis()
        val cutoffMs = if (retentionDays > 0) now - (retentionDays * 24 * 60 * 60 * 1000L) else 0L

        val list = mutableListOf<ChatMessage>()
        if (historyJson.isNotBlank()) {
            try {
                val array = JSONArray(historyJson)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val timestamp = obj.optLong("timestampMs", now)
                    if (timestamp >= cutoffMs) {
                        val storedId = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        list.add(
                            ChatMessage(
                                sender = obj.getString("sender"),
                                message = obj.getString("message"),
                                timestampMs = timestamp,
                                id = storedId,
                                targetAction = deserializeTargetAction(obj.optString("targetAction"))
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        return list
    }
}
