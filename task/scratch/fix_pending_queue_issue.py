import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Fix archiveCurrentSnowman or reset logic to consume pending queue
target_reset = """    fun resetSentCountForTesting(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, 0).apply()
        _sentCheersCount.value = 0
    }"""

replacement_reset = """    fun resetSentCountForTesting(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, 0).apply()
        _sentCheersCount.value = 0
    }

    /**
     * 5단계 완성 갤러리 보관 후, 대기열(pendingQueue)에 눈송이가 남아있다면 1개를 꺼내 즉시 1단으로 자동 진화
     */
    fun consumePendingCheerAfterArchive(context: Context) {
        if (pendingQueue.isNotEmpty()) {
            val pendingItem = pendingQueue.removeAt(0)
            _receivedCheersList.value = _receivedCheersList.value + pendingItem

            // 즉시 1회차 눈송이 전송 처리 (내부 발송 로직 재사용)
            val prefs = getPrefs(context)
            val updatedSent = 1
            prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, updatedSent).apply()
            _sentCheersCount.value = updatedSent

            // 대기 중이던 응원 알림 노출
            showCheerNotification(context, pendingItem.maskedUserId, "❄️", pendingItem.message)
        }
    }"""

if target_reset in text:
    text = text.replace(target_reset, replacement_reset)
else:
    print("Warning: reset target not found")

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

# Fix CheerTab to call consumePendingCheerAfterArchive
filepath_tab = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"
with open(filepath_tab, "r", encoding="utf-8") as f:
    tab_text = f.read()

target_archive = """                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)"""

replacement_archive = """                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)"""

if target_archive in tab_text:
    tab_text = tab_text.replace(target_archive, replacement_archive)
else:
    print("Warning: archive target not found")

with open(filepath_tab, "w", encoding="utf-8") as out:
    out.write(tab_text)

print("Pending Queue consumption logic applied!")
