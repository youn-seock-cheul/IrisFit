import re

filepath_tab = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"
filepath_modal = "app/src/production/kotlin/com/example/myapplication/ui/CheerSendModalDialog.kt"

# Fix CheerTab.kt
with open(filepath_tab, "r", encoding="utf-8") as f:
    text_tab = f.read()

target_send_tab = """                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { _, feedback ->
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            searchQuery = ""
                            selectedHashtag = null
                        }"""
replacement_send_tab = """                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { _, feedback ->
                            com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            searchQuery = ""
                            selectedHashtag = null
                        }"""
text_tab = text_tab.replace(target_send_tab, replacement_send_tab)

with open(filepath_tab, "w", encoding="utf-8") as f:
    f.write(text_tab)

# Fix CheerSendModalDialog.kt
with open(filepath_modal, "r", encoding="utf-8") as f:
    text_modal = f.read()

target_send_modal = """                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { success, feedback ->
                            isSending = false
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            if (success) onDismissRequest()
                        }"""
replacement_send_modal = """                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { success, feedback ->
                            isSending = false
                            if (success) {
                                com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                            }
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            if (success) onDismissRequest()
                        }"""
text_modal = text_modal.replace(target_send_modal, replacement_send_modal)

with open(filepath_modal, "w", encoding="utf-8") as f:
    f.write(text_modal)

print("Cheer send sound missing issue fixed!")
