package com.example.myapplication.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.example.myapplication.data.PreferencesManager

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.flow.collect
import com.example.myapplication.session.AppLocalization

data class ChatMessage(
    val sender: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/** On-device Gemini Nano coach with Smart Local AI Persona Engine Fallback for unsupported devices (e.g. Galaxy S23). */
object GeminiNanoCoachManager {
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

    suspend fun getCoachResponse(
        userQuery: String,
        currentFatigueScore: Int,
        tone: String = "friendly",
        lang: String = "ko"
    ): String {
        val query = userQuery.trim().take(600)
        if (query.isBlank()) return AppLocalization.get(lang, "buddy_chat_hint")

        if (containsUrgentSymptom(query)) {
            val urgentMsg = when (lang) {
                "en" -> "If you experience sudden vision loss, blurry vision, severe eye pain, trauma, or chemical exposure, please seek immediate medical attention without waiting for AI."
                "ja" -> "突然の視力低下、視界の遮り、激しい目の痛み、外傷、化学物質の曝露がある場合は、直ちに眼科を受診してください。"
                "es" -> "Si experimenta pérdida repentina de visión, dolor ocular severo o exposición química, busque atención médica inmediata."
                "zh" -> "如果您遇到突发视力下降、视物模糊、眼部剧烈疼痛或化学品接触，请立即就医。"
                "fr" -> "Si vous présentez une perte soudaine de vision, une douleur oculaire ou une exposition chimique, consultez immédiatement un médecin."
                else -> "갑작스러운 시력 저하·시야가 가려짐·심한 눈 통증·눈 외상 또는 화학물질 노출이 있다면 AI 안내를 기다리지 말고 즉시 응급실이나 안과 진료를 받으세요."
            }
            return "[ACTION:SURPRISED] $urgentMsg"
        }

        // 1. Try Gemini Nano if available
        val activeModel = model
        if (activeModel != null && state == ModelState.AVAILABLE) {
            try {
                val prompt = """
                    당신은 IrisFit의 한국어 눈 건강 생활습관 코치 '루미'입니다. 온디바이스 AI로 생성하는 일반 웰니스 정보만 제공합니다.
                    반드시 지킬 규칙:
                    - 답변 맨 앞에 루미의 행동 태그를 반드시 하나 포함하세요: [ACTION:HAPPY], [ACTION:CHEER], [ACTION:GRUMPY], [ACTION:SURPRISED], [ACTION:ANALYZE_GLASSES] 중 하나.
                    - [ACTION:HAPPY]: 일반 질문 및 반가운 대화
                    - [ACTION:CHEER]: 안구 운동/휴식 권유
                    - [ACTION:GRUMPY]: 피로도 경고 (배터리 <= 30점)
                    - [ACTION:ANALYZE_GLASSES]: 시표 검사나 건강 데이터 심층 분석 시
                    - [ACTION:SURPRISED]: 긴급 증상
                    - 질환을 진단하거나 약·치료법을 처방하지 마세요.
                    - 친근하고 차분한 '해요체' 한국어로 답하고, 공백 포함 32자 이내의 간결한 한 문장으로 작성할 것.

                    현재 앱 참고 피로 점수: ${currentFatigueScore.coerceIn(0, 100)}점
                    사용자 질문: $query
                """.trimIndent()
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) return text
            } catch (_: Exception) {}
        }

        // 2. --- Smart Local AI Persona Engine (Fallback for Galaxy S23 & unsupported devices) ---
        val prefix = if (tone == "calm") {
            when (lang) {
                "en" -> "As your coach: "
                "ja" -> "コーチとしてご案内します。"
                "es" -> "Como su coach: "
                "zh" -> "作为您的教练："
                "fr" -> "En tant que coach : "
                else -> "코치로서 안내해 드려요. "
            }
        } else {
            when (lang) {
                "en" -> "Hello! "
                "ja" -> "こんにちは！"
                "es" -> "¡Hola! "
                "zh" -> "您好！"
                "fr" -> "Bonjour ! "
                else -> "안녕하세요! "
            }
        }

        val q = query.lowercase()
        return when {
            q.contains("훈련") || q.contains("운동") || q.contains("best") || q.contains("training") || q.contains("训练") || q.contains("entraînement") ->
                "[ACTION:CHEER] " + prefix + AppLocalization.get(lang, "local_ai_training_advice").format(currentFatigueScore)
            q.contains("피로") || q.contains("눈") || q.contains("아프") || q.contains("fatigue") || q.contains("tired") || q.contains("疲") || q.contains("fatiga") ->
                "[ACTION:GRUMPY] " + prefix + AppLocalization.get(lang, "local_ai_fatigue_advice")
            else ->
                "[ACTION:HAPPY] " + prefix + AppLocalization.get(lang, "local_ai_default_advice")
        }
    }

    /**
     * AI 응답 문자열에서 [ACTION:...] 태그를 파싱하여 루미의 LumiState와 깨끗한 텍스트로 분리
     */
    fun parseActionTag(response: String): Pair<com.example.myapplication.ui.LumiState, String> {
        val regex = Regex("\\[ACTION:(HAPPY|CHEER|GRUMPY|SLEEP|SURPRISED|SPARKLE|ANALYZE_GLASSES)\\]")
        val match = regex.find(response)
        val actionState = when (match?.groupValues?.get(1)) {
            "HAPPY" -> com.example.myapplication.ui.LumiState.HAPPY_POP
            "CHEER", "SPARKLE" -> com.example.myapplication.ui.LumiState.CHEER
            "GRUMPY" -> com.example.myapplication.ui.LumiState.GRUMPY
            "SLEEP" -> com.example.myapplication.ui.LumiState.SLEEPING
            "SURPRISED" -> com.example.myapplication.ui.LumiState.SURPRISED
            "ANALYZE_GLASSES" -> com.example.myapplication.ui.LumiState.ANALYZE
            else -> com.example.myapplication.ui.LumiState.HAPPY_POP
        }
        val cleanText = response.replace(regex, "").trim()
        return Pair(actionState, cleanText)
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
                val prompt = """
                    당신은 IrisFit Pro의 온디바이스 AI(Gemini Nano) 24시간 눈 피로 분석 코치입니다.
                    오늘 유저의 24시간 피로도 분포 데이터:
                    - 🔴 위험 구간 (0~44%): ${dangerMinutes / 60}시간 ${dangerMinutes % 60}분
                    - 🟠 경고 구간 (45~64%): ${warningMinutes / 60}시간 ${warningMinutes % 60}분
                    - 🟡 주의 구간 (65~84%): ${cautionMinutes / 60}시간 ${cautionMinutes % 60}분
                    - 🟢 최상 구간 (85~100%): ${optimalMinutes / 60}시간 ${optimalMinutes % 60}분
                    - 현재 눈 건강 배터리: $currentBattery%

                    다음 구조로 친근하고 명확하게 한국어로 4문장 이내 24시간 피로 분석 리포트를 작성하세요:
                    1) 오늘 총 피로 분포 요약 (위험 구간 노출 중심 분석)
                    2) 눈 건강을 보호하기 위한 맞춤형 실행 팁 2가지
                    3) 내일의 눈 건강 다짐 응원 메시지
                """.trimIndent()
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) return text
            } catch (_: Exception) {}
        }

        // --- Smart Local AI Persona Engine (Fallback for Report with tone & lang) ---
        val prefix = if (tone == "calm") {
            when (lang) {
                "en" -> "Coach Analysis Report: "
                "ja" -> "コーチ分析レポートです。"
                "es" -> "Informe de análisis del coach: "
                "zh" -> "教练分析报告："
                "fr" -> "Rapport d'analyse du coach : "
                else -> "코치로서 분석한 리포트입니다. "
            }
        } else {
            when (lang) {
                "en" -> "Here is your eye condition report! "
                "ja" -> "目のコンディションレポートが届きました！"
                "es" -> "¡Aquí está tu informe de condición ocular! "
                "zh" -> "您的眼部状态报告来啦！"
                "fr" -> "Voici votre rapport d'état oculaire ! "
                else -> "눈 컨디션 분석 리포트가 도착했어요! "
            }
        }

        val intro = prefix + AppLocalization.get(lang, "local_ai_report_intro")
        val summary = AppLocalization.get(lang, "local_ai_report_summary").format(dangerMinutes / 60, dangerMinutes % 60, currentBattery)
        val tips = AppLocalization.get(lang, "local_ai_report_tips")
        val cheer = AppLocalization.get(lang, "local_ai_report_cheer")

        return "$intro\n\n1) $summary\n\n2) $tips\n\n3) $cheer"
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
        val terms = listOf("갑자기 안 보여", "갑자기 안보여", "시력 상실", "시야가 가려", "시야가 안 보여", "시야가 안보여", "심한 눈 통증", "눈을 다쳤", "눈 외상", "화학물질", "세제가 들어", "산이 들어", "알칼리")
        return terms.any(q::contains)
    }

    fun saveChatHistory(context: Context, messages: List<ChatMessage>) {
        val prefs = PreferencesManager(context)
        val array = JSONArray()
        // 최근 40개 메시지만 저장 (일정 데이터 쌓이면 자동 삭제 / 롤링 윈도우)
        val recentMessages = messages.takeLast(40)

        for (msg in recentMessages) {
            val obj = JSONObject().apply {
                put("sender", msg.sender)
                put("message", msg.message)
                put("timestampMs", msg.timestampMs)
            }
            array.put(obj)
        }
        prefs.savedChatHistory = array.toString()
    }

    fun loadChatHistory(context: Context): List<ChatMessage> {
        val prefs = PreferencesManager(context)
        val historyJson = prefs.savedChatHistory
        val list = mutableListOf<ChatMessage>()
        if (historyJson.isNotBlank()) {
            try {
                val array = JSONArray(historyJson)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        ChatMessage(
                            sender = obj.getString("sender"),
                            message = obj.getString("message"),
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            } catch (_: Exception) {}
        }
        return list
    }

}