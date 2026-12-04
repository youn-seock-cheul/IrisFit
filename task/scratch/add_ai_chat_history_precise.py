import re

filepath_ui = "app/src/production/kotlin/com/example/myapplication/ui/AiCoachBottomSheet.kt"
with open(filepath_ui, "r", encoding="utf-8") as f:
    text_ui = f.read()

# 1. Inject saveHistory() into AiCoachBottomSheet
target_init_rx = re.compile(r'val messages = remember \{ mutableStateListOf<ChatMessage>\(\) \}\n\s*var input by remember \{ mutableStateOf\(""\) \}\n\s*var busy by remember \{ mutableStateOf\(false\) \}\n\n\s*val listState = rememberLazyListState\(\)\n\n\s*DisposableEffect\(Unit\) \{\n\s*onDispose \{\n\s*IrisVoiceManager\.stop\(\)\n\s*\}\n\s*\}\n\n\s*LaunchedEffect\(Unit\) \{\n\s*val welcomeMsg = AppLocalization\.get\(lang, "buddy_chat_welcome"\)\n\s*messages\.add\(ChatMessage\("coach", welcomeMsg\)\)')

replacement_init = """val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    fun saveHistory() {
        GeminiNanoCoachManager.saveChatHistory(context, messages.toList())
    }

    DisposableEffect(Unit) {
        onDispose {
            IrisVoiceManager.stop()
        }
    }

    LaunchedEffect(Unit) {
        val savedMessages = GeminiNanoCoachManager.loadChatHistory(context)
        if (savedMessages.isNotEmpty()) {
            messages.addAll(savedMessages)
            kotlinx.coroutines.delay(100L)
            if (messages.size > 0) {
                listState.scrollToItem(messages.size - 1)
            }
        } else {
            val welcomeMsg = AppLocalization.get(lang, "buddy_chat_welcome")
            messages.add(ChatMessage("coach", welcomeMsg))
            saveHistory()
        }"""

if target_init_rx.search(text_ui):
    text_ui = target_init_rx.sub(replacement_init, text_ui)
else:
    print("Warning: target_init_rx not found")

# 2. Inject saveHistory() into send()
target_send = """        messages.add(ChatMessage("user", question))
        busy = true
        scope.launch {
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore, tone = prefs.aiTone, lang = lang)
            messages.add(ChatMessage("coach", answer))
            busy = false"""

replacement_send = """        messages.add(ChatMessage("user", question))
        busy = true
        saveHistory()
        scope.launch {
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore, tone = prefs.aiTone, lang = lang)
            messages.add(ChatMessage("coach", answer))
            saveHistory()
            busy = false"""

if target_send in text_ui:
    text_ui = text_ui.replace(target_send, replacement_send)
else:
    print("Warning: target_send not found")

# 3. Inject saveHistory() into QuickPromptChips click (it just uses send(it) now)
# Looking at code: `QuickPromptChips(lang = lang, onChipClick = { send(it) })`
# Since it calls `send(it)`, it will naturally hit `saveHistory()`.

with open(filepath_ui, "w", encoding="utf-8") as out:
    out.write(text_ui)

print("AI Chat history local save successfully injected via precise replacement!")
