import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Replace startListeningForUserCheers with single-field query (No Composite Index required!)
old_listener_block = """        cheerSnapshotListener?.remove()
        cheerSnapshotListener = firestore?.collection("cheer_messages")
            ?.whereIn("recipientId", listOf(rawHandle, baseName).distinct())
            ?.whereEqualTo("isRead", false)
            ?.addSnapshotListener { snapshots, e ->
                if (e != null || snapshots == null) return@addSnapshotListener
                for (doc in snapshots.documentChanges) {
                    if (doc.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                        val data = doc.document.data
                        val sender = data["senderId"] as? String ?: "친구"
                        val msg = data["message"] as? String ?: "따뜻한 눈송이가 도착했어요!"
                        val cheerItem = ReceivedCheerItem(
                            id = doc.document.id,
                            maskedUserId = sender,
                            countryFlag = "❄️",
                            message = msg,
                            timeAgo = "방금 전",
                            timestampMs = System.currentTimeMillis()
                        )
                        receiveCheerItem(cheerItem)
                        showCheerNotification(context, sender, "❄️", msg)
                    }
                }
            }"""

new_listener_block = """        cheerSnapshotListener?.remove()
        cheerSnapshotListener = firestore?.collection("cheer_messages")
            ?.whereEqualTo("recipientId", baseName)
            ?.addSnapshotListener { snapshots, e ->
                if (e != null) {
                    android.util.Log.e("GlobalCheer", "Firestore listener error: ${e.message}")
                    return@addSnapshotListener
                }
                if (snapshots == null) return@addSnapshotListener
                for (doc in snapshots.documentChanges) {
                    if (doc.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                        val data = doc.document.data
                        if (data["isRead"] == true) continue
                        val sender = data["senderId"] as? String ?: "친구"
                        val msg = data["message"] as? String ?: "따뜻한 눈송이가 도착했어요!"
                        val cheerItem = ReceivedCheerItem(
                            id = doc.document.id,
                            maskedUserId = sender,
                            countryFlag = "❄️",
                            message = msg,
                            timeAgo = "방금 전",
                            timestampMs = System.currentTimeMillis()
                        )
                        receiveCheerItem(cheerItem)
                        showCheerNotification(context, sender, "❄️", msg)
                    }
                }
            }"""

if old_listener_block in text:
    text = text.replace(old_listener_block, new_listener_block)
else:
    print("Warning: old_listener_block not found exactly!")

# Ensure sendSelectedCheer stores baseName as recipientId
old_msg_data = """        val fullRecipient = recipient.trim().lowercase().removePrefix("#")
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to fullRecipient,
            "message" to selectedMessage,
            "timestamp" to now,
            "isRead" to false
        )"""

new_msg_data = """        val recipientBaseName = extractBaseNickname(recipient)
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to recipientBaseName,
            "message" to selectedMessage,
            "timestamp" to now,
            "isRead" to false
        )"""

if old_msg_data in text:
    text = text.replace(old_msg_data, new_msg_data)

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Fixed Firestore Composite Index bug successfully!")
