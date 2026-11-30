import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# 1. Update realAppUsersPool to include distinct zelda and jedi handles
old_pool = """    private val realAppUsersPool = listOf(
        "#민수#4821", "#이지은#1029", "#scyou#7788", "#kim77#4821", "#john8#9912",
        "#sato3#2201", "#carl5#5504", "#박현우#8831", "#최수진#5021", "#정우성#9012"
    )"""

new_pool = """    private val realAppUsersPool = listOf(
        "젤다#4821", "젤다#1029", "젤다#9999",
        "제다이#9395", "제다이#1002",
        "#민수#4821", "#이지은#1029", "#scyou#7788", "#kim77#4821", "#john8#9912",
        "#sato3#2201", "#carl5#5504", "#박현우#8831", "#최수진#5021", "#정우성#9012"
    )"""

text = text.replace(old_pool, new_pool)

# 2. Update searchUsersByPrefix to return distinct full handles matching query
search_func_target = """    fun searchUsersByPrefix(query: String): List<String> {
        val clean = query.trim().removePrefix("#")
        if (clean.length < 2) return emptyList()
        return realAppUsersPool.filter {
            val userClean = it.removePrefix("#")
            userClean.contains(clean, ignoreCase = true)
        }.take(10)
    }"""

search_func_replacement = """    fun searchUsersByPrefix(query: String): List<String> {
        val clean = query.trim().removePrefix("#").lowercase()
        if (clean.length < 1) return emptyList()
        return realAppUsersPool.filter { handle ->
            val cleanUser = handle.trim().removePrefix("#").lowercase()
            cleanUser.contains(clean)
        }.distinct().take(10)
    }"""

text = text.replace(search_func_target, search_func_replacement)

# 3. Update startListeningForUserCheers to listen for exact full handle + base nickname
listen_target = """    fun startListeningForUserCheers(context: Context, userNickname: String) {
        val cleanHandle = extractBaseNickname(userNickname)
        if (cleanHandle.isBlank()) return

        cheerSnapshotListener?.remove()
        cheerSnapshotListener = firestore?.collection("cheer_messages")
            ?.whereEqualTo("recipientId", cleanHandle)
            ?.whereEqualTo("isRead", false)
            ?.addSnapshotListener { snapshots, e ->"""

listen_replacement = """    fun startListeningForUserCheers(context: Context, userNickname: String) {
        val rawHandle = userNickname.trim().lowercase().removePrefix("#")
        val baseName = extractBaseNickname(userNickname)
        if (rawHandle.isBlank()) return

        cheerSnapshotListener?.remove()
        cheerSnapshotListener = firestore?.collection("cheer_messages")
            ?.whereIn("recipientId", listOf(rawHandle, baseName).distinct())
            ?.whereEqualTo("isRead", false)
            ?.addSnapshotListener { snapshots, e ->"""

text = text.replace(listen_target, listen_replacement)

# 4. Update sendSelectedCheer to store exact full handle as recipientId
send_target = """        val cleanRecipient = extractBaseNickname(recipient)
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to cleanRecipient,"""

send_replacement = """        val fullRecipient = recipient.trim().lowercase().removePrefix("#")
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to fullRecipient,"""

text = text.replace(send_target, send_replacement)

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Precision user selection & Firestore handle targeting updated successfully!")
