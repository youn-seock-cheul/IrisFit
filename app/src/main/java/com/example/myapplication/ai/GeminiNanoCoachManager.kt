package com.example.myapplication.ai

import android.content.Context
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.AppLocalization
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import java.util.UUID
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
    const val DEFAULT_SYSTEM_PROMPT = """You are Lumi, the on-device eye-rest wellness companion inside IrisFit.
Strict rules:
- Never diagnose disease, prescribe medication, or claim medical treatment.
- Keep responses concise (2-3 sentences), warm, and actionable.
- Start your answer with one action tag: [ACTION:HAPPY_POP], [ACTION:CHEER], [ACTION:SPARKLE], or [ACTION:ANALYZE_GLASSES]."""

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
        lang: String = "ko"
    ): String {
        val effectiveLang = AppLocalization.resolveEffectiveLang(lang)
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

        // 1. On-device Gemini Nano inference if available
        val activeModel = model
        if (activeModel != null && state == ModelState.AVAILABLE) {
            try {
                val prefs = PreferencesManager(context)
                val langRule = languageInstructionFor(lang, tone)
                val batteryInfo = if (currentFatigueScore >= 0) "$currentFatigueScore%" else "unmeasured"
                val customPrompt = prefs.customGeminiSystemPrompt.trim()
                val systemInstruction = if (customPrompt.isNotBlank()) customPrompt else DEFAULT_SYSTEM_PROMPT
                val prompt = """
                    $systemInstruction
                    - User's current Eye Battery score: $batteryInfo.
                    - User's recent Eye Care Checkup memory: ${careMemory.ifBlank { "none recorded yet" }}
                    - Language instruction: $langRule
                    User message: $query
                """.trimIndent()
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) return text
            } catch (_: Exception) {}
        }

        // 2. Smart Local Persona Engine Fallback (covers checkup memory, dryness, screen rules, fatigue, training, and general wellness across all 6 languages)
        val q = query.lowercase()
        val isCalm = tone.contains("calm")
        val suffix = if (isCalm) "_calm" else "_friendly"

        val wantsCheckup = listOf("점검", "검사", "시력", "기록", "번짐", "바둑판", "색감", "checkup", "exam", "clarity", "history", "検査", "視力", "記録", "examen", "visión", "检查", "视力", "记录", "bilan", "vision").any(q::contains)
        val wantsTraining = listOf("훈련", "운동", "트레이닝", "시선", "원근", "train", "exercise", "gym", "workout", "pursuit", "stretch", "トレーニング", "運動", "entrenamiento", "ejercicio", "训练", "锻炼", "exercice", "entraînement").any(q::contains)
        val wantsDryBlink = listOf("건조", "시림", "뻑뻑", "깜빡", "인공눈물", "dry", "blink", "burn", "itch", "乾燥", "まばたき", "seco", "parpadeo", "干涩", "眨眼", "sec", "cligne").any(q::contains)
        val wantsScreenRules = listOf("수칙", "화면", "모니터", "규칙", "20-20", "거리", "자세", "rule", "screen", "monitor", "computer", "distance", "画面", "ルール", "pantalla", "regla", "屏幕", "用眼", "écran", "règle").any(q::contains)
        val wantsFatigue = listOf("피로", "피곤", "배터리", "아파", "침침", "휴식", "tired", "fatigue", "strain", "battery", "rest", "blur", "疲れ", "休憩", "cansad", "fatiga", "疲劳", "休息", "fatigu", "repos").any(q::contains)

        return when {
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
