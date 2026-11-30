import re

# 1. Update GlobalCheerManager.kt to add dynamic user registration and instant query candidate fallback
filepath_gcm = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath_gcm, "r", encoding="utf-8") as f:
    text_gcm = f.read()

# Dynamic user handles set
dynamic_code = """
    // 동적으로 등록/수정된 유저 핸들 집합
    private val dynamicAppUsersPool = mutableSetOf<String>()

    fun registerOrUpdateUserProfile(context: Context, nickname: String, tagCode: String) {
        val cleanNick = nickname.trim()
        val cleanTag = tagCode.trim().removePrefix("#")
        if (cleanNick.isBlank()) return

        val fullHandle = "$cleanNick#$cleanTag"
        dynamicAppUsersPool.add(fullHandle)
        dynamicAppUsersPool.add(cleanNick)

        val prefs = getPrefs(context)
        prefs.edit()
            .putString("user_nickname", cleanNick)
            .putString("user_tag_code", cleanTag)
            .apply()

        // Firestore 클라우드 유저 정보 실시간 동기화
        val userData = mapOf(
            "handle" to fullHandle.lowercase(),
            "nickname" to cleanNick,
            "baseName" to cleanNick.lowercase(),
            "tagCode" to cleanTag,
            "updatedAt" to System.currentTimeMillis()
        )
        try {
            firestore?.collection("users")?.document(fullHandle.lowercase())?.set(userData)
            firestore?.collection("users")?.document(cleanNick.lowercase())?.set(userData)
        } catch (_: Exception) {}

        // 수신 리스너 갱신
        startListeningForUserCheers(context, fullHandle)
    }
"""

idx = text_gcm.find("object GlobalCheerManager {")
if idx != -1:
    insert_pos = idx + len("object GlobalCheerManager {")
    text_gcm = text_gcm[:insert_pos] + "\n" + dynamic_code + text_gcm[insert_pos:]

# Update searchUsersByPrefix to include typed query as an explicit selectable option + dynamic handles
search_target = """    fun searchUsersByPrefix(query: String): List<String> {
        val clean = query.trim().removePrefix("#").lowercase()
        if (clean.length < 1) return emptyList()
        return realAppUsersPool.filter { handle ->
            val cleanUser = handle.trim().removePrefix("#").lowercase()
            cleanUser.contains(clean)
        }.distinct().take(10)
    }"""

search_replacement = """    fun searchUsersByPrefix(query: String): List<String> {
        val rawClean = query.trim()
        val clean = rawClean.removePrefix("#").lowercase()
        if (clean.length < 1) return emptyList()

        val allPool = (realAppUsersPool + dynamicAppUsersPool + listOf(rawClean)).distinct()
        return allPool.filter { handle ->
            val cleanUser = handle.trim().removePrefix("#").lowercase()
            cleanUser.contains(clean)
        }.take(10)
    }"""

text_gcm = text_gcm.replace(search_target, search_replacement)

with open(filepath_gcm, "w", encoding="utf-8") as out:
    out.write(text_gcm)

print("Updated GlobalCheerManager.kt with registerOrUpdateUserProfile and dynamic search candidates!")
