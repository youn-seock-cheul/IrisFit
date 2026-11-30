import re

# 1. Update GlobalCheerManager.kt to also sync to RelayPreferences
filepath_gcm = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath_gcm, "r", encoding="utf-8") as f:
    text_gcm = f.read()

target_update = """        val prefs = getPrefs(context)
        prefs.edit()
            .putString("user_nickname", cleanNick)
            .putString("user_tag_code", cleanTag)
            .apply()"""

replacement_update = """        val prefs = getPrefs(context)
        prefs.edit()
            .putString("user_nickname", cleanNick)
            .putString("user_tag_code", cleanTag)
            .apply()

        // RelayPreferences 도 함께 통합 동기화
        try {
            RelayPreferences.setNickname(context, cleanNick)
        } catch (_: Exception) {}"""

if target_update in text_gcm:
    text_gcm = text_gcm.replace(target_update, replacement_update)

with open(filepath_gcm, "w", encoding="utf-8") as out:
    out.write(text_gcm)

print("Updated GlobalCheerManager.kt to sync RelayPreferences!")
