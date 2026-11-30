import re

filepath_gcm = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath_gcm, "r", encoding="utf-8") as f:
    text_gcm = f.read()

# Add StateFlow for reactive nickname & tag code
reactive_code = """
    private val _myNicknameState = MutableStateFlow("")
    val myNicknameState: StateFlow<String> = _myNicknameState.asStateFlow()

    private val _myTagCodeState = MutableStateFlow("")
    val myTagCodeState: StateFlow<String> = _myTagCodeState.asStateFlow()

    fun updateMyProfile(context: Context, newNickname: String, newTagCode: String) {
        val cleanNick = newNickname.trim()
        val cleanTag = newTagCode.trim().removePrefix("#")
        _myNicknameState.value = cleanNick
        _myTagCodeState.value = cleanTag
        registerOrUpdateUserProfile(context, cleanNick, cleanTag)
    }
"""

idx = text_gcm.find("object GlobalCheerManager {")
if idx != -1:
    insert_pos = idx + len("object GlobalCheerManager {")
    text_gcm = text_gcm[:insert_pos] + "\n" + reactive_code + text_gcm[insert_pos:]

# Update init to populate StateFlow
old_init = "        fetchRealPhoneContacts(context)"
new_init = """        val savedNick = prefs.getString("user_nickname", "") ?: ""
        val savedTag = prefs.getString("user_tag_code", "") ?: ""
        _myNicknameState.value = savedNick
        _myTagCodeState.value = savedTag
        fetchRealPhoneContacts(context)"""

text_gcm = text_gcm.replace(old_init, new_init)

with open(filepath_gcm, "w", encoding="utf-8") as out:
    out.write(text_gcm)

print("Added reactive profile StateFlow to GlobalCheerManager.kt!")
