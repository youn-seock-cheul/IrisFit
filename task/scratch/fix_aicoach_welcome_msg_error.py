import re

filepath_ui = "app/src/production/kotlin/com/example/myapplication/ui/AiCoachBottomSheet.kt"
with open(filepath_ui, "r", encoding="utf-8") as f:
    text_ui = f.read()

target = """        if (!ttsMuted) {
            IrisVoiceManager.speak(context, welcomeMsg, lang, prefs.aiTone, prefs.isTtsEnabled)
        }"""

replacement = """        if (!ttsMuted && messages.isNotEmpty()) {
            IrisVoiceManager.speak(context, messages.last().message, lang, prefs.aiTone, prefs.isTtsEnabled)
        }"""

if target in text_ui:
    text_ui = text_ui.replace(target, replacement)
    with open(filepath_ui, "w", encoding="utf-8") as out:
        out.write(text_ui)
    print("Fixed welcomeMsg unresolved reference!")
else:
    print("Warning: target not found!")
