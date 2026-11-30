import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Helper for base nickname extraction
helper_code = """
    private fun extractBaseNickname(handle: String): String {
        return handle.trim()
            .removePrefix("#")
            .split("#")[0]
            .split("@")[0]
            .lowercase()
    }
"""

# Insert helper inside GlobalCheerManager
idx = text.find("object GlobalCheerManager {")
if idx != -1:
    insert_pos = idx + len("object GlobalCheerManager {")
    text = text[:insert_pos] + "\n" + helper_code + text[insert_pos:]

# Update startListeningForUserCheers to use extractBaseNickname
old_listen = 'val cleanHandle = userNickname.trim().lowercase().removePrefix("#")'
new_listen = 'val cleanHandle = extractBaseNickname(userNickname)'
text = text.replace(old_listen, new_listen)

# Update sendSelectedCheer to use extractBaseNickname
old_send = 'val cleanRecipient = recipient.trim().lowercase().removePrefix("#")'
new_send = 'val cleanRecipient = extractBaseNickname(recipient)'
text = text.replace(old_send, new_send)

# Update notification priority to HIGH so banner pops up
text = text.replace('NotificationManager.IMPORTANCE_DEFAULT', 'NotificationManager.IMPORTANCE_HIGH')
text = text.replace('NotificationCompat.PRIORITY_DEFAULT', 'NotificationCompat.PRIORITY_HIGH')

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Cheer delivery bug fixed with extractBaseNickname and HIGH priority notifications!")
