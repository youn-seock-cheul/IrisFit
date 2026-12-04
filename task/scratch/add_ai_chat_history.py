import re

# 1. Update GeminiNanoCoachManager.kt
filepath_ai = "app/src/main/java/com/example/myapplication/ai/GeminiNanoCoachManager.kt"
with open(filepath_ai, "r", encoding="utf-8") as f:
    text_ai = f.read()

imports = """import org.json.JSONArray
import org.json.JSONObject
import com.example.myapplication.data.PreferencesManager
"""

if "import org.json.JSONArray" not in text_ai:
    text_ai = text_ai.replace("import android.content.Context", "import android.content.Context\n" + imports)

history_funcs = """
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
"""

if "fun saveChatHistory" not in text_ai:
    text_ai = text_ai[:text_ai.rfind("}")] + history_funcs + "\n}"

with open(filepath_ai, "w", encoding="utf-8") as out:
    out.write(text_ai)


# 2. Update AiCoachBottomSheet.kt
filepath_ui = "app/src/production/kotlin/com/example/myapplication/ui/AiCoachBottomSheet.kt"
with open(filepath_ui, "r", encoding="utf-8") as f:
    text_ui = f.read()

# Replace initialization logic
target_init = """    val listState = rememberLazyListState()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var inputText by remember { mutableStateOf("") }
    var isTtsEnabled by remember { mutableStateOf(false) } // 기본 OFF
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        IrisVoiceManager.init(context)
        val welcomeMsg = "안녕하세요! 눈 건강 코치 아이리예요. 오늘 눈 컨디션은 어떠신가요? 편하게 물어보세요."
        messages.add(ChatMessage("coach", welcomeMsg))
        if (GeminiNanoCoachManager.currentState() == GeminiNanoCoachManager.ModelState.UNKNOWN ||
            GeminiNanoCoachManager.currentState() == GeminiNanoCoachManager.ModelState.ERROR) {
            GeminiNanoCoachManager.checkAvailability(context)
        }
    }"""

replacement_init = """    val listState = rememberLazyListState()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var inputText by remember { mutableStateOf("") }
    var isTtsEnabled by remember { mutableStateOf(false) } // 기본 OFF
    var busy by remember { mutableStateOf(false) }

    // 대화 내역 저장
    fun saveHistory() {
        GeminiNanoCoachManager.saveChatHistory(context, messages.toList())
    }

    LaunchedEffect(Unit) {
        IrisVoiceManager.init(context)

        // 이전 대화 내역 복원
        val savedMessages = GeminiNanoCoachManager.loadChatHistory(context)
        if (savedMessages.isNotEmpty()) {
            messages.addAll(savedMessages)
            // 조금 기다렸다가 스크롤 맨 아래로 이동
            kotlinx.coroutines.delay(100L)
            listState.scrollToItem(messages.size - 1)
        } else {
            val welcomeMsg = "안녕하세요! 눈 건강 코치 아이리예요. 오늘 눈 컨디션은 어떠신가요? 편하게 물어보세요."
            messages.add(ChatMessage("coach", welcomeMsg))
            saveHistory()
        }

        if (GeminiNanoCoachManager.currentState() == GeminiNanoCoachManager.ModelState.UNKNOWN ||
            GeminiNanoCoachManager.currentState() == GeminiNanoCoachManager.ModelState.ERROR) {
            GeminiNanoCoachManager.checkAvailability(context)
        }
    }"""

if target_init in text_ui:
    text_ui = text_ui.replace(target_init, replacement_init)
else:
    print("Warning: target_init not found in AiCoachBottomSheet")

# Inject saveHistory() after sending and receiving messages.
target_send = """            messages.add(ChatMessage("user", question))
            inputText = ""
            busy = true

            // Send to Local Persona Engine (or Nano)
            val currentFatigueScore = sessionModel.eyeBatteryStats.eyeHealthScore
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore)
            messages.add(ChatMessage("coach", answer))"""

replacement_send = """            messages.add(ChatMessage("user", question))
            inputText = ""
            busy = true
            saveHistory()

            // Send to Local Persona Engine (or Nano)
            val currentFatigueScore = sessionModel.eyeBatteryStats.eyeHealthScore
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore)
            messages.add(ChatMessage("coach", answer))
            saveHistory()"""
text_ui = text_ui.replace(target_send, replacement_send)


# Also in the handleQuickChip function
target_chip = """        messages.add(ChatMessage("user", text))
        busy = true
        coroutineScope.launch {
            kotlinx.coroutines.delay(500)
            val currentFatigueScore = sessionModel.eyeBatteryStats.eyeHealthScore
            val answer = GeminiNanoCoachManager.getCoachResponse(text, currentFatigueScore)
            messages.add(ChatMessage("coach", answer))
            busy = false"""

replacement_chip = """        messages.add(ChatMessage("user", text))
        busy = true
        saveHistory()
        coroutineScope.launch {
            kotlinx.coroutines.delay(500)
            val currentFatigueScore = sessionModel.eyeBatteryStats.eyeHealthScore
            val answer = GeminiNanoCoachManager.getCoachResponse(text, currentFatigueScore)
            messages.add(ChatMessage("coach", answer))
            saveHistory()
            busy = false"""

if target_chip in text_ui:
    text_ui = text_ui.replace(target_chip, replacement_chip)
else:
    print("Warning: target_chip not found in AiCoachBottomSheet")

with open(filepath_ui, "w", encoding="utf-8") as out:
    out.write(text_ui)

print("AI Chat history local save implementation completed!")
