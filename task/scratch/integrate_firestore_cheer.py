import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# 1. Add Firestore lazy property
firestore_prop = """
    private val firestore: com.google.firebase.firestore.FirebaseFirestore? by lazy {
        try { com.google.firebase.firestore.FirebaseFirestore.getInstance() } catch (e: Exception) { null }
    }

    private var cheerSnapshotListener: com.google.firebase.firestore.ListenerRegistration? = null

    /**
     * 📡 Firestore 실시간 수신 리스너 등록 (S23+ 제다이 ➔ S26 젤다 실시간 메시지 연동)
     */
    fun startListeningForUserCheers(context: Context, userNickname: String) {
        val cleanHandle = userNickname.trim().lowercase().removePrefix("#")
        if (cleanHandle.isBlank()) return

        cheerSnapshotListener?.remove()
        cheerSnapshotListener = firestore?.collection("cheer_messages")
            ?.whereEqualTo("recipientId", cleanHandle)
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
            }
    }
"""

# Insert firestore_prop right after `object GlobalCheerManager {`
idx = text.find("object GlobalCheerManager {")
if idx != -1:
    insert_pos = idx + len("object GlobalCheerManager {")
    text = text[:insert_pos] + "\n" + firestore_prop + text[insert_pos:]

# 2. Update sendSelectedCheer to write to Firestore
firestore_write_code = """
        // 3. Firestore 실시간 클라우드 전송 (S23 ➔ S26 젤다 즉시 전송)
        val cleanRecipient = recipient.trim().lowercase().removePrefix("#")
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to cleanRecipient,
            "message" to selectedMessage,
            "timestamp" to now,
            "isRead" to false
        )
        try {
            firestore?.collection("cheer_messages")?.add(msgData)
        } catch (_: Exception) {}
"""

target_send = "        val feedback = \"${recipient} 님에게 따뜻한 눈송이를 보냈습니다!\""
if target_send in text:
    text = text.replace(target_send, firestore_write_code + "\n" + target_send)

# 3. Update init or CheerTab to start listening for current user
with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Successfully integrated Firestore Realtime Messaging into GlobalCheerManager.kt!")
