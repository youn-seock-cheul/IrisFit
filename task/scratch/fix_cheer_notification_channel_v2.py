import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# 1. Update channelId to v2 to bypass Android OS channel importance caching
text = text.replace('val channelId = "irisfit_cheer_channel"', 'val channelId = "irisfit_cheer_channel_v2"')

# 2. Add Toast in startListeningForUserCheers when cheer arrives
old_receive = """                        receiveCheerItem(cheerItem)
                        showCheerNotification(context, sender, "❄️", msg)"""

new_receive = """                        receiveCheerItem(cheerItem)
                        try {
                            android.widget.Toast.makeText(context, "❄️ $sender 님이 보낸 눈송이 도착!", android.widget.Toast.LENGTH_LONG).show()
                        } catch (_: Exception) {}
                        showCheerNotification(context, sender, "❄️", msg)"""

text = text.replace(old_receive, new_receive)

# 3. Add Success/Failure listeners to Firestore add() in sendSelectedCheer
old_add = """        try {
            firestore?.collection("cheer_messages")?.add(msgData)
        } catch (_: Exception) {}"""

new_add = """        try {
            firestore?.collection("cheer_messages")?.add(msgData)
                ?.addOnSuccessListener {
                    android.util.Log.d("GlobalCheer", "Firestore cheer message sent successfully!")
                }
                ?.addOnFailureListener { err ->
                    android.util.Log.e("GlobalCheer", "Firestore send failed: ${err.message}")
                }
        } catch (e: Exception) {
            android.util.Log.e("GlobalCheer", "Firestore exception: ${e.message}")
        }"""

text = text.replace(old_add, new_add)

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Channel ID updated to v2, Toast added for instant reception feedback, and Firestore listeners attached!")
