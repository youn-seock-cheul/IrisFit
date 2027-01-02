package com.example.myapplication.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.session.AppLocalization
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * 12-Zodiac 3D Snowman Cheer Relay Manager (v3.0)
 * - Strict verified-recipient check: rejects typos, unregistered handles, and self-sends.
 * - Fair daily snowman growth caps (up to +2 send/link growth, +1 mutual reply/receive bonus only while
 *   today's total growth is below +2 = max +2/day)
 *   while keeping warm cheer messages unrestricted across different verified friends.
 * - Persists snowman stage across days (never wiped at midnight) and guards completed Stage 5.
 * - Uses MainActivity::class.java for reliable notifications with POST_NOTIFICATIONS checks & 6-language text.
 */
object GlobalCheerManager {

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private const val PREF_NAME = "iris_global_cheer_prefs"
    private const val KEY_SNOWMAN_STAGE = "snowman_persistent_stage"
    private const val KEY_CHEER_SENT_COUNT_TODAY = "cheer_sent_count_today"
    private const val KEY_CHEER_RECEIVED_COUNT_TODAY = "cheer_received_count_today"
    private const val KEY_DAILY_SEND_GROWTH = "daily_send_growth_count"
    private const val KEY_DAILY_REPLY_GROWTH = "daily_reply_growth_count"
    private const val KEY_LAST_SENT_TIMESTAMP = "last_sent_timestamp"
    private const val KEY_LAST_CHEER_DATE = "last_cheer_date"
    private const val KEY_CHEER_RECEIVING_ENABLED = "cheer_receiving_enabled"
    private const val KEY_INBOX_JSON = "cheer_inbox_json"
    private const val KEY_RECENT_FRIENDS_JSON = "cheer_recent_friends_json"
    private const val KEY_SENT_TODAY_JSON = "cheer_sent_today_json"
    private const val KEY_DYNAMIC_USERS_JSON = "cheer_dynamic_users_json"
    private const val KEY_PENDING_QUEUE_JSON = "cheer_pending_queue_json"

    const val MAX_INBOX_SLOTS = 2
    const val MAX_PENDING_QUEUE = 10
    const val MAX_DAILY_SEND_GROWTH = 2
    const val MAX_DAILY_REPLY_GROWTH = 1
    const val MAX_DAILY_TOTAL_GROWTH = 2
    const val QUEUE_TTL_MS = 7 * 24 * 60 * 60 * 1000L
    const val COOLDOWN_MS = 10 * 1000L

    data class ReceivedCheerItem(
        val id: String,
        val maskedUserId: String,
        val countryFlag: String,
        val message: String,
        val timeAgo: String,
        val relayChainId: String = "chain_default",
        val timestampMs: Long = System.currentTimeMillis(),
        val isRead: Boolean = false
    )

    private val _myNicknameState = MutableStateFlow("")
    val myNicknameState: StateFlow<String> = _myNicknameState.asStateFlow()

    private val _myTagCodeState = MutableStateFlow("")
    val myTagCodeState: StateFlow<String> = _myTagCodeState.asStateFlow()

    private val dynamicAppUsersPool = mutableSetOf<String>()
    private val sentRecipientIdsToday = mutableSetOf<String>()
    private val pendingQueue = mutableListOf<ReceivedCheerItem>()

    private val _recentCheerFriends = MutableStateFlow<List<String>>(emptyList())
    val recentCheerFriends: StateFlow<List<String>> = _recentCheerFriends.asStateFlow()

    // Persistent 0..5 Snowman progress (does NOT reset at midnight!)
    private val _snowmanStage = MutableStateFlow(0)
    val snowmanStage: StateFlow<Int> = _snowmanStage.asStateFlow()

    private val _sentCheersCount = MutableStateFlow(0)
    val sentCheersCount: StateFlow<Int> = _sentCheersCount.asStateFlow()

    private val _dailySendGrowthUsed = MutableStateFlow(0)
    val dailySendGrowthUsed: StateFlow<Int> = _dailySendGrowthUsed.asStateFlow()

    private val _dailyReplyGrowthUsed = MutableStateFlow(0)
    val dailyReplyGrowthUsed: StateFlow<Int> = _dailyReplyGrowthUsed.asStateFlow()

    private val _receivedCheersCount = MutableStateFlow(0)
    val receivedCheersCount: StateFlow<Int> = _receivedCheersCount.asStateFlow()

    private val _cooldownSeconds = MutableStateFlow(0L)
    val cooldownSeconds: StateFlow<Long> = _cooldownSeconds.asStateFlow()

    private val _isReceivingEnabled = MutableStateFlow(true)
    val isReceivingEnabled: StateFlow<Boolean> = _isReceivingEnabled.asStateFlow()

    private val _receivedCheersList = MutableStateFlow<List<ReceivedCheerItem>>(emptyList())
    val receivedCheersList: StateFlow<List<ReceivedCheerItem>> = _receivedCheersList.asStateFlow()

    private var lastDeepLinkKey: String = ""
    private var lastDeepLinkTimeMs: Long = 0L
    private var cooldownJob: Job? = null
    private var cheerSendInFlight: Boolean = false
    private val replyInFlightIds = mutableSetOf<String>()
    private val notifiedCheerMessageIds = mutableSetOf<String>()

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun resolveLang(context: Context): String =
        AppLocalization.resolveEffectiveLang(LanguageManager.effectiveLanguage(context))

    fun tr(context: Context, key: String): String =
        AppLocalization.get(resolveLang(context), key)

    fun setMyNicknameInMemory(nickname: String) {
        _myNicknameState.value = nickname
    }

    fun getMyHandle(context: Context): String {
        val prefs = getPrefs(context)
        val appPrefs = runCatching { PreferencesManager(context) }.getOrNull()
        val nick = _myNicknameState.value.ifBlank {
            prefs.getString("user_nickname", "") ?: appPrefs?.userNickname.orEmpty()
        }
        val tag = _myTagCodeState.value.ifBlank {
            prefs.getString("user_tag_code", "") ?: appPrefs?.userTagCode.orEmpty()
        }
        return if (nick.isNotBlank() && tag.isNotBlank()) "$nick#$tag" else ""
    }

    fun isSelfHandle(context: Context, handle: String): Boolean {
        val prefs = getPrefs(context)
        val appPrefs = runCatching { PreferencesManager(context) }.getOrNull()
        val nick = _myNicknameState.value.ifBlank {
            prefs.getString("user_nickname", "") ?: appPrefs?.userNickname.orEmpty()
        }.trim()
        val input = handle.trim()
        if (input.isBlank()) return false
        if (nick.isNotBlank() && input.equals(nick, ignoreCase = true)) return true
        val myHandle = getMyHandle(context).trim()
        if (myHandle.isNotBlank() && input.equals(myHandle, ignoreCase = true)) return true
        val handleNick = input.substringBefore('#').trim()
        if (nick.isNotBlank() && handleNick.equals(nick, ignoreCase = true)) return true
        return false
    }

    fun init(context: Context) {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)

        val persistedStage = if (prefs.contains(KEY_SNOWMAN_STAGE)) {
            prefs.getInt(KEY_SNOWMAN_STAGE, 0).coerceIn(0, 5)
        } else {
            prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0).coerceIn(0, 5).also {
                prefs.edit().putInt(KEY_SNOWMAN_STAGE, it).apply()
            }
        }
        _snowmanStage.value = persistedStage
        _sentCheersCount.value = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
        val storedSendGrowth = prefs.getInt(KEY_DAILY_SEND_GROWTH, 0).coerceIn(0, MAX_DAILY_SEND_GROWTH)
        val storedReplyGrowth = prefs.getInt(KEY_DAILY_REPLY_GROWTH, 0).coerceIn(0, MAX_DAILY_REPLY_GROWTH)
        val clampedSendGrowth = storedSendGrowth.coerceAtMost(MAX_DAILY_TOTAL_GROWTH)
        _dailySendGrowthUsed.value = clampedSendGrowth
        _dailyReplyGrowthUsed.value = storedReplyGrowth.coerceAtMost((MAX_DAILY_TOTAL_GROWTH - clampedSendGrowth).coerceAtLeast(0))
        _isReceivingEnabled.value = prefs.getBoolean(KEY_CHEER_RECEIVING_ENABLED, true)
        _cooldownSeconds.value = getRemainingCooldownSeconds(context)

        val savedNick = prefs.getString("user_nickname", "") ?: ""
        val savedTag = prefs.getString("user_tag_code", "") ?: ""
        _myNicknameState.value = savedNick
        _myTagCodeState.value = savedTag

        loadPersistedCollections(prefs)
        FirebaseCheerRepository.initialize(context)
        FirebaseCheerRepository.startInboxListener(context) { messages ->
            syncFirestoreInbox(context, messages)
        }
    }

    private fun loadPersistedCollections(prefs: SharedPreferences) {
        pendingQueue.clear()
        val inboxRaw = prefs.getString(KEY_INBOX_JSON, null)
        if (!inboxRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(inboxRaw)
                val items = mutableListOf<ReceivedCheerItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    items.add(
                        ReceivedCheerItem(
                            id = o.optString("id"),
                            maskedUserId = o.optString("maskedUserId"),
                            countryFlag = o.optString("countryFlag"),
                            message = o.optString("message"),
                            timeAgo = o.optString("timeAgo"),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
                _receivedCheersList.value = items.take(MAX_INBOX_SLOTS)
                _receivedCheersCount.value = _receivedCheersList.value.size
            }
        }

        val pendingRaw = prefs.getString(KEY_PENDING_QUEUE_JSON, null)
        if (!pendingRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(pendingRaw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val item = ReceivedCheerItem(
                        id = o.optString("id"),
                        maskedUserId = o.optString("maskedUserId"),
                        countryFlag = o.optString("countryFlag"),
                        message = o.optString("message"),
                        timeAgo = o.optString("timeAgo"),
                        timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                    )
                    if (item.id.isNotBlank()) pendingQueue.add(item)
                }
            }
        }
        while (pendingQueue.size > MAX_PENDING_QUEUE) pendingQueue.removeAt(0)

        val friendsRaw = prefs.getString(KEY_RECENT_FRIENDS_JSON, null)
        if (!friendsRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(friendsRaw)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) list.add(v)
                }
                _recentCheerFriends.value = list
            }
        }

        val sentTodayRaw = prefs.getString(KEY_SENT_TODAY_JSON, null)
        sentRecipientIdsToday.clear()
        if (!sentTodayRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(sentTodayRaw)
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) sentRecipientIdsToday.add(v)
                }
            }
        }

        val dynamicRaw = prefs.getString(KEY_DYNAMIC_USERS_JSON, null)
        if (!dynamicRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(dynamicRaw)
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) dynamicAppUsersPool.add(v)
                }
            }
        }
    }

    private fun persistInbox(context: Context) {
        val arr = JSONArray()
        _receivedCheersList.value.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("maskedUserId", item.maskedUserId)
                    put("countryFlag", item.countryFlag)
                    put("message", item.message)
                    put("timeAgo", item.timeAgo)
                    put("timestampMs", item.timestampMs)
                }
            )
        }
        getPrefs(context).edit().putString(KEY_INBOX_JSON, arr.toString()).apply()
    }

    private fun persistPendingQueue(context: Context) {
        val arr = JSONArray()
        pendingQueue.takeLast(MAX_PENDING_QUEUE).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("maskedUserId", item.maskedUserId)
                    put("countryFlag", item.countryFlag)
                    put("message", item.message)
                    put("timeAgo", item.timeAgo)
                    put("timestampMs", item.timestampMs)
                }
            )
        }
        getPrefs(context).edit().putString(KEY_PENDING_QUEUE_JSON, arr.toString()).apply()
    }

    private fun persistRecentFriends(context: Context) {
        getPrefs(context).edit()
            .putString(KEY_RECENT_FRIENDS_JSON, JSONArray(_recentCheerFriends.value).toString())
            .apply()
    }

    private fun persistSentToday(context: Context) {
        getPrefs(context).edit()
            .putString(KEY_SENT_TODAY_JSON, JSONArray(sentRecipientIdsToday.toList()).toString())
            .apply()
    }

    private fun persistDynamicUsers(context: Context) {
        getPrefs(context).edit()
            .putString(KEY_DYNAMIC_USERS_JSON, JSONArray(dynamicAppUsersPool.take(40)).toString())
            .apply()
    }

    fun updateMyProfile(
        context: Context,
        newNickname: String,
        newTagCode: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val cleanNick = sanitizeHandlePart(newNickname, 16)
        val cleanTag = newTagCode.filter { it.isDigit() }.padStart(4, '0').take(4)
        if (cleanNick.isBlank()) {
            onResult(false, "invalid_profile")
            return
        }

        // Local First Update: Immediately reflect on device
        _myNicknameState.value = cleanNick
        _myTagCodeState.value = cleanTag
        runCatching {
            val appPrefs = PreferencesManager(context)
            appPrefs.userNickname = cleanNick
            appPrefs.userTagCode = cleanTag
        }
        registerOrUpdateUserProfile(context, cleanNick, cleanTag)

        FirebaseCheerRepository.registerProfile(context, cleanNick, cleanTag) { success, errorCode ->
            onResult(success, errorCode)
        }
    }

    fun registerOrUpdateUserProfile(context: Context, nickname: String, tagCode: String) {
        val cleanNick = sanitizeHandlePart(nickname, 16)
        val cleanTag = tagCode.filter { it.isDigit() }.padStart(4, '0').take(4)
        if (cleanNick.isBlank()) return

        // Do NOT add our own handle into the friend directory (prevents self-cheering)
        val fullHandle = "$cleanNick#$cleanTag"
        dynamicAppUsersPool.removeAll { it.equals(fullHandle, ignoreCase = true) }
        _recentCheerFriends.value = _recentCheerFriends.value.filterNot { it.equals(fullHandle, ignoreCase = true) }
        persistDynamicUsers(context)
        persistRecentFriends(context)

        getPrefs(context).edit()
            .putString("user_nickname", cleanNick)
            .putString("user_tag_code", cleanTag)
            .apply()
    }

    private fun sanitizeHandlePart(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t<>\"']"), "").trim().take(maxLen)

    private fun recordRecentFriend(context: Context, handle: String) {
        val clean = sanitizeHandlePart(handle, 32)
        if (clean.isBlank() || isSelfHandle(context, clean)) return
        val updated = (listOf(clean) + _recentCheerFriends.value.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        _recentCheerFriends.value = updated
        persistRecentFriends(context)
    }

    /**
     * Verified friend directory (strictly excludes self-handle).
     * Populated from real cross-phone deep-link exchanges (and Firestore user lookup once connected).
     */
    fun getVerifiedFriends(context: Context): List<String> {
        val myHandle = getMyHandle(context)
        return (_recentCheerFriends.value + dynamicAppUsersPool)
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(myHandle, ignoreCase = true) }
            .distinctBy { it.lowercase() }
    }

    fun findExactVerifiedFriend(context: Context, rawHandle: String): String? {
        val clean = sanitizeHandlePart(rawHandle, 32)
        if (clean.isBlank() || isSelfHandle(context, clean)) return null
        return getVerifiedFriends(context).firstOrNull { it.equals(clean, ignoreCase = true) }
    }

    private val friendAvatarCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

    fun getCachedFriendAvatarId(handle: String): Int =
        friendAvatarCache[handle.trim().lowercase()] ?: 0

    fun isVerifiedRecipient(context: Context, rawHandle: String): Boolean =
        findExactVerifiedFriend(context, rawHandle) != null

    fun resolveRegisteredRecipient(
        context: Context,
        rawHandle: String,
        onResult: (String?) -> Unit
    ) {
        resolveRegisteredRecipientWithAvatar(context, rawHandle) { handle, _ ->
            onResult(handle)
        }
    }

    fun resolveRegisteredRecipientWithAvatar(
        context: Context,
        rawHandle: String,
        onResult: (String?, Int) -> Unit
    ) {
        val clean = sanitizeHandlePart(rawHandle, 32)
        if (clean.isBlank() || isSelfHandle(context, clean)) {
            onResult(null, 0)
            return
        }
        FirebaseCheerRepository.resolveRegisteredHandleWithAvatar(context, clean) { handle, avatarId ->
            if (handle.isNullOrBlank() || isSelfHandle(context, handle)) {
                onResult(null, 0)
            } else {
                val safeAvatar = ProfileAvatarManager.sanitizeAvatarId(avatarId)
                friendAvatarCache[handle.trim().lowercase()] = safeAvatar
                dynamicAppUsersPool.add(handle)
                persistDynamicUsers(context)
                onResult(handle, safeAvatar)
            }
        }
    }

    fun searchUsersByPrefix(query: String, context: Context? = null): List<String> {
        val clean = query.trim().removePrefix("#").lowercase()
        val myHandle = if (context != null) getMyHandle(context) else {
            val n = _myNicknameState.value
            val t = _myTagCodeState.value
            if (n.isNotBlank() && t.isNotBlank()) "$n#$t" else ""
        }
        val pool = (_recentCheerFriends.value + dynamicAppUsersPool)
            .filter { it.isNotBlank() && !it.equals(myHandle, ignoreCase = true) }
            .distinctBy { it.lowercase() }
        if (clean.isBlank()) return pool.take(10)
        return pool.filter { it.lowercase().contains(clean) }.take(10)
    }

    fun fetchRegisteredAppUsers(context: Context): List<String> {
        return getVerifiedFriends(context).take(8)
    }

    fun getFixedSendMessages(lang: String = ""): List<String> = listOf(
        AppLocalization.get(lang, "cheer_msg_1"),
        AppLocalization.get(lang, "cheer_msg_2"),
        AppLocalization.get(lang, "cheer_msg_3"),
        AppLocalization.get(lang, "cheer_msg_4"),
        AppLocalization.get(lang, "cheer_msg_5"),
        AppLocalization.get(lang, "cheer_msg_6"),
        AppLocalization.get(lang, "cheer_msg_7")
    )

    fun setCheerReceivingEnabled(context: Context, enabled: Boolean) {
        _isReceivingEnabled.value = enabled
        getPrefs(context).edit().putBoolean(KEY_CHEER_RECEIVING_ENABLED, enabled).apply()
    }

    fun hasAlreadySentToRecipientToday(recipientId: String): Boolean =
        sentRecipientIdsToday.any { it.equals(recipientId.trim(), ignoreCase = true) }

    fun injectMockReceivedCheer(context: Context? = null) {
        if (!com.example.myapplication.admin.AdminManager.isMockCheerAllowed) return
        val mockHandle = "IrisFriend#4821"
        dynamicAppUsersPool.add(mockHandle)
        if (context != null) {
            persistDynamicUsers(context)
            recordRecentFriend(context, mockHandle)
        }
        val mock = ReceivedCheerItem(
            id = "mock_${System.currentTimeMillis()}",
            maskedUserId = mockHandle,
            countryFlag = "",
            message = "Time for a quick 20-second eye rest!",
            timeAgo = "Just now"
        )
        receiveCheerItem(mock, context)
    }

    fun receiveCheerItem(item: ReceivedCheerItem, context: Context? = null) {
        if (item.id.startsWith("mock_") && !com.example.myapplication.admin.AdminManager.isMockCheerAllowed) return
        if (_receivedCheersList.value.any { it.id == item.id } || pendingQueue.any { it.id == item.id }) return

        val currentSlots = _receivedCheersList.value
        if (currentSlots.size < MAX_INBOX_SLOTS) {
            _receivedCheersList.value = currentSlots + item
            _receivedCheersCount.value = _receivedCheersList.value.size
            if (context != null) persistInbox(context)
        } else {
            val now = System.currentTimeMillis()
            pendingQueue.removeAll { now - it.timestampMs > QUEUE_TTL_MS }
            if (pendingQueue.size >= MAX_PENDING_QUEUE) {
                val removed = pendingQueue.removeAt(0)
                if (context != null && removed.id.startsWith("firestore_")) {
                    FirebaseCheerRepository.expireQueuedCheer(
                        context,
                        removed.id.removePrefix("firestore_"),
                        disposition = "overflow"
                    )
                }
            }
            pendingQueue.add(item)
        }
        if (context != null) persistPendingQueue(context)
    }

    private fun syncFirestoreInbox(context: Context, messages: List<RemoteCheerMessage>) {
        val now = System.currentTimeMillis()
        val existingLocal = (_receivedCheersList.value + pendingQueue)
            .filterNot { it.id.startsWith("firestore_") }
        val remote = messages.map { message ->
            ReceivedCheerItem(
                id = "firestore_${message.id}",
                maskedUserId = message.senderHandle,
                countryFlag = "",
                message = message.message,
                timeAgo = tr(context, "cheer_time_just_now"),
                timestampMs = message.createdAtMillis
            )
        }
        val merged = (existingLocal + remote)
            .distinctBy { it.id }
            .sortedBy { it.timestampMs }
        val visible = merged.take(MAX_INBOX_SLOTS)
        val waiting = merged.drop(MAX_INBOX_SLOTS)
        val eligibleQueue = waiting.filter { now - it.timestampMs <= QUEUE_TTL_MS }
        val overflow = eligibleQueue.dropLast(MAX_PENDING_QUEUE)
        overflow.filter { it.id.startsWith("firestore_") }.forEach { item ->
            FirebaseCheerRepository.expireQueuedCheer(
                context,
                item.id.removePrefix("firestore_"),
                disposition = "overflow",
                onResult = { _, _ -> }
            )
        }
        waiting.filter { now - it.timestampMs > QUEUE_TTL_MS && it.id.startsWith("firestore_") }
            .forEach { item ->
                FirebaseCheerRepository.expireQueuedCheer(
                    context,
                    item.id.removePrefix("firestore_"),
                    onResult = { _, _ -> }
                )
            }

        _receivedCheersList.value = visible
        _receivedCheersCount.value = visible.size
        pendingQueue.clear()
        pendingQueue.addAll(eligibleQueue.takeLast(MAX_PENDING_QUEUE))
        persistInbox(context)
        persistPendingQueue(context)

        messages.forEach { message ->
            if (notifiedCheerMessageIds.add(message.id)) {
                showCheerNotification(
                    context = context,
                    senderMaskedId = message.senderHandle,
                    countryFlag = "",
                    messageText = message.message,
                    messageId = message.id
                )
            }
        }
    }

    private fun refillSlotFromQueue(context: Context) {
        val now = System.currentTimeMillis()
        pendingQueue.removeAll { now - it.timestampMs > QUEUE_TTL_MS }
        if (pendingQueue.isNotEmpty() && _receivedCheersList.value.size < MAX_INBOX_SLOTS) {
            val nextItem = pendingQueue.removeAt(0)
            _receivedCheersList.value = _receivedCheersList.value + nextItem
            _receivedCheersCount.value = _receivedCheersList.value.size
            persistInbox(context)
        }
        persistPendingQueue(context)
    }

    fun recordShareCooldown(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putLong(KEY_LAST_SENT_TIMESTAMP, System.currentTimeMillis()).apply()
        startCooldownTimer(10L)
    }

    /**
     * Legacy link-share growth helper (+1 up to Stage 5), bounded by MAX_DAILY_SEND_GROWTH (2/day)
     * and MAX_DAILY_TOTAL_GROWTH (2/day).
     *
     * NOTE: No share-sheet-open path calls this anymore — opening the Android share sheet must never
     * count toward daily send growth. Daily send growth now comes only from server-verified in-app
     * cheer delivery in [sendSelectedCheer]. Kept as-is for compatibility.
     * Returns true if the snowman grew +1 stage.
     */
    fun advanceSnowmanOnLinkShare(context: Context, targetName: String? = null): Boolean {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)
        val cooldownSec = getRemainingCooldownSeconds(context)
        if (cooldownSec > 0) return false

        val currentStage = prefs.getInt(KEY_SNOWMAN_STAGE, _snowmanStage.value).coerceIn(0, 5)
        val sendGrowthUsed = prefs.getInt(KEY_DAILY_SEND_GROWTH, _dailySendGrowthUsed.value)
        val replyGrowthUsed = prefs.getInt(KEY_DAILY_REPLY_GROWTH, _dailyReplyGrowthUsed.value)
        val totalGrowthUsed = sendGrowthUsed + replyGrowthUsed
        val canGrow = currentStage < 5 &&
            sendGrowthUsed < MAX_DAILY_SEND_GROWTH &&
            totalGrowthUsed < MAX_DAILY_TOTAL_GROWTH

        val nextStage = if (canGrow) currentStage + 1 else currentStage
        val nextSendGrowth = if (canGrow) sendGrowthUsed + 1 else sendGrowthUsed
        val todayCount = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0) + 1

        prefs.edit()
            .putInt(KEY_SNOWMAN_STAGE, nextStage)
            .putInt(KEY_DAILY_SEND_GROWTH, nextSendGrowth)
            .putInt(KEY_CHEER_SENT_COUNT_TODAY, todayCount)
            .putLong(KEY_LAST_SENT_TIMESTAMP, System.currentTimeMillis())
            .apply()

        _snowmanStage.value = nextStage
        _dailySendGrowthUsed.value = nextSendGrowth
        _sentCheersCount.value = todayCount
        startCooldownTimer(10L)
        if (canGrow) {
            SnowmanSoundManager.playSendCheerSound(context)
        }
        return canGrow
    }

    private fun startCooldownTimer(initialSeconds: Long) {
        cooldownJob?.cancel()
        _cooldownSeconds.value = initialSeconds
        cooldownJob = managerScope.launch {
            for (i in initialSeconds downTo 1L) {
                _cooldownSeconds.value = i
                delay(1000L)
            }
            _cooldownSeconds.value = 0L
        }
    }

    fun getRemainingCooldownSeconds(context: Context): Long {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)
        val lastSent = prefs.getLong(KEY_LAST_SENT_TIMESTAMP, 0L)
        if (lastSent == 0L) return 0L

        val remainingMs = COOLDOWN_MS - (System.currentTimeMillis() - lastSent)
        val sec = if (remainingMs > 0) remainingMs / 1000L else 0L
        if (sec > 0 && (_cooldownSeconds.value == 0L || cooldownJob?.isActive != true)) {
            startCooldownTimer(sec)
        } else {
            _cooldownSeconds.value = sec
        }
        return sec
    }

    fun sendSelectedCheer(
        context: Context,
        selectedMessage: String,
        targetUserId: String? = null,
        isPro: Boolean = false,
        onResult: (Boolean, String) -> Unit
    ) {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)

        val rawRecipient = sanitizeHandlePart(targetUserId.orEmpty(), 32)
        if (rawRecipient.isBlank()) {
            onResult(false, tr(context, "cheer_select_target_hint"))
            return
        }
        if (isSelfHandle(context, rawRecipient)) {
            onResult(false, tr(context, "cheer_err_self_send"))
            return
        }

        val currentStage = prefs.getInt(KEY_SNOWMAN_STAGE, _snowmanStage.value).coerceIn(0, 5)
        if (currentStage >= 5) {
            onResult(false, tr(context, "cheer_stage5_archive_first_toast"))
            return
        }

        val cooldownSec = getRemainingCooldownSeconds(context)
        if (cooldownSec > 0) {
            onResult(false, tr(context, "cheer_err_cooldown_fmt").format(cooldownSec))
            return
        }
        if (cheerSendInFlight) {
            onResult(false, tr(context, "cheer_checking_handle"))
            return
        }
        cheerSendInFlight = true

        FirebaseCheerRepository.resolveRegisteredHandle(context, rawRecipient) { verifiedRecipient ->
            if (verifiedRecipient.isNullOrBlank()) {
                cheerSendInFlight = false
                onResult(false, tr(context, "cheer_err_user_not_found_fmt").format(rawRecipient))
                return@resolveRegisteredHandle
            }
            if (isSelfHandle(context, verifiedRecipient)) {
                cheerSendInFlight = false
                onResult(false, tr(context, "cheer_err_self_send"))
                return@resolveRegisteredHandle
            }
            if (hasAlreadySentToRecipientToday(verifiedRecipient)) {
                cheerSendInFlight = false
                onResult(false, tr(context, "cheer_err_duplicate_today_fmt").format(verifiedRecipient))
                return@resolveRegisteredHandle
            }

            FirebaseCheerRepository.sendCheer(
                context = context,
                senderHandle = getMyHandle(context),
                recipientHandle = verifiedRecipient,
                message = selectedMessage
            ) { delivery ->
                cheerSendInFlight = false
                val isAccepted = delivery.delivered || (delivery.stored && delivery.status == "pending")
                if (!isAccepted) {
                    AppErrorReportBuffer.record(
                        "CheerRelay",
                        "Cheer delivery incomplete: status=${delivery.status}, stored=${delivery.stored}, code=${delivery.failureCode}"
                    )
                    if (delivery.stored) {
                        getPrefs(context).edit()
                            .putLong(KEY_LAST_SENT_TIMESTAMP, System.currentTimeMillis())
                            .apply()
                        startCooldownTimer(10L)
                        recordRecentFriend(context, verifiedRecipient)
                        if (delivery.failureCode != "cooldown") {
                            sentRecipientIdsToday.add(verifiedRecipient)
                            persistSentToday(context)
                        }
                    }
                    val feedback = when {
                        delivery.failureCode == "cooldown" ->
                            tr(context, "cheer_err_cooldown_fmt").format(10)
                        delivery.failureCode == "duplicate_recipient" ->
                            tr(context, "cheer_err_duplicate_today_fmt").format(verifiedRecipient)
                        delivery.failureCode == "self_send" -> tr(context, "cheer_err_self_send")
                        delivery.failureCode == "handle_taken" -> tr(context, "cheer_profile_handle_taken")
                        delivery.failureCode == "recipient_device_missing" -> tr(context, "cheer_delivery_failed")
                        delivery.failureCode == "profile_missing" -> tr(context, "cheer_err_profile_missing")
                        delivery.failureCode == "profile_error" -> tr(context, "cheer_err_profile_error")
                        delivery.failureCode == "profile_changed" -> tr(context, "cheer_err_profile_changed")
                        delivery.failureCode == "handle_not_found" ->
                            tr(context, "cheer_err_user_not_found_fmt").format(verifiedRecipient)
                        delivery.failureCode == "invalid_message" -> tr(context, "cheer_err_invalid_message")
                        else -> tr(context, "cheer_firebase_unavailable")
                    }
                    onResult(false, feedback)
                    return@sendCheer
                }

                val updatedPrefs = getPrefs(context)
                resetDailyCountIfNeeded(updatedPrefs)
                val stage = updatedPrefs.getInt(KEY_SNOWMAN_STAGE, _snowmanStage.value).coerceIn(0, 5)
                val sendGrowthUsed = updatedPrefs.getInt(KEY_DAILY_SEND_GROWTH, _dailySendGrowthUsed.value)
                val replyGrowthUsed = updatedPrefs.getInt(KEY_DAILY_REPLY_GROWTH, _dailyReplyGrowthUsed.value)
                val totalGrowthUsed = sendGrowthUsed + replyGrowthUsed
                val canGrowToday = stage < 5 &&
                    sendGrowthUsed < MAX_DAILY_SEND_GROWTH &&
                    totalGrowthUsed < MAX_DAILY_TOTAL_GROWTH
                val nextStage = if (canGrowToday) (stage + 1).coerceAtMost(5) else stage
                val nextSendGrowth = if (canGrowToday) sendGrowthUsed + 1 else sendGrowthUsed
                val updatedToday = updatedPrefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0) + 1

                updatedPrefs.edit()
                    .putInt(KEY_SNOWMAN_STAGE, nextStage)
                    .putInt(KEY_DAILY_SEND_GROWTH, nextSendGrowth)
                    .putInt(KEY_CHEER_SENT_COUNT_TODAY, updatedToday)
                    .putLong(KEY_LAST_SENT_TIMESTAMP, System.currentTimeMillis())
                    .apply()

                sentRecipientIdsToday.add(verifiedRecipient)
                persistSentToday(context)
                recordRecentFriend(context, verifiedRecipient)

                _snowmanStage.value = nextStage
                _dailySendGrowthUsed.value = nextSendGrowth
                _sentCheersCount.value = updatedToday
                startCooldownTimer(10L)
                if (canGrowToday) SnowmanSoundManager.playSendCheerSound(context)

                val feedback = if (canGrowToday) {
                    tr(context, "cheer_sent_success_fmt").format(verifiedRecipient)
                } else {
                    tr(context, "cheer_sent_daily_cap_fmt").format(verifiedRecipient)
                }
                onResult(true, feedback)
            }
        }
    }

    fun sendThankReplyAndClearSlot(context: Context, cheerId: String, onResult: (Boolean, String) -> Unit) {
        if (!replyInFlightIds.add(cheerId)) {
            onResult(false, tr(context, "cheer_checking_handle"))
            return
        }
        val target = _receivedCheersList.value.firstOrNull { it.id == cheerId }
        if (target == null) {
            replyInFlightIds.remove(cheerId)
            onResult(false, tr(context, "cheer_firebase_unavailable"))
            return
        }

        val finishReply: () -> Unit = {
            replyInFlightIds.remove(cheerId)
            val prefs = getPrefs(context)
            resetDailyCountIfNeeded(prefs)

            val currentList = _receivedCheersList.value
            val updated = currentList.filterNot { it.id == cheerId }
            _receivedCheersList.value = updated
            _receivedCheersCount.value = updated.size
            persistInbox(context)
            refillSlotFromQueue(context)
            persistPendingQueue(context)

            sentRecipientIdsToday.add(target.maskedUserId)
            persistSentToday(context)

            val currentStage = prefs.getInt(KEY_SNOWMAN_STAGE, _snowmanStage.value).coerceIn(0, 5)
            val replyGrowthUsed = prefs.getInt(KEY_DAILY_REPLY_GROWTH, _dailyReplyGrowthUsed.value)
            val sendGrowthUsed = prefs.getInt(KEY_DAILY_SEND_GROWTH, _dailySendGrowthUsed.value)
            val totalGrowthUsed = sendGrowthUsed + replyGrowthUsed
            val canGrow = currentStage < 5 &&
                replyGrowthUsed < MAX_DAILY_REPLY_GROWTH &&
                totalGrowthUsed < MAX_DAILY_TOTAL_GROWTH
            val nextStage = if (canGrow) (currentStage + 1).coerceAtMost(5) else currentStage
            val nextReplyGrowth = if (canGrow) replyGrowthUsed + 1 else replyGrowthUsed

            prefs.edit()
                .putInt(KEY_SNOWMAN_STAGE, nextStage)
                .putInt(KEY_DAILY_REPLY_GROWTH, nextReplyGrowth)
                .apply()
            _snowmanStage.value = nextStage
            _dailyReplyGrowthUsed.value = nextReplyGrowth

            SnowmanSoundManager.playSendCheerSound(context)
            val feedback = if (canGrow) {
                tr(context, "cheer_reply_sent_fmt").format(target.maskedUserId)
            } else {
                tr(context, "cheer_reply_daily_cap_fmt").format(target.maskedUserId)
            }
            onResult(true, feedback)
        }

        if (target.id.startsWith("firestore_")) {
            FirebaseCheerRepository.acknowledgeCheer(
                context,
                target.id.removePrefix("firestore_")
            ) { success, errorCode ->
                if (success) {
                    finishReply()
                } else {
                    replyInFlightIds.remove(cheerId)
                    onResult(false, tr(context, "cheer_firebase_unavailable"))
                }
            }
        } else {
            finishReply()
        }
    }

    fun resetCurrentSnowmanCycle(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putInt(KEY_SNOWMAN_STAGE, 0).apply()
        _snowmanStage.value = 0
        consumePendingCheerAfterArchive(context)
    }

    fun receiveIncomingDeepLinkCheer(
        context: Context,
        fromHandle: String,
        message: String
    ): Boolean {
        val cleanSender = sanitizeHandlePart(fromHandle, 32)
        if (cleanSender.isBlank() || isSelfHandle(context, cleanSender)) return false
        val cleanMsg = sanitizeHandlePart(message, 120).ifBlank {
            getFixedSendMessages(resolveLang(context)).first()
        }

        val now = System.currentTimeMillis()
        val dedupKey = "$cleanSender|$cleanMsg"
        if (dedupKey == lastDeepLinkKey && (now - lastDeepLinkTimeMs) < 3_000L) {
            return false
        }
        lastDeepLinkKey = dedupKey
        lastDeepLinkTimeMs = now

        init(context)
        dynamicAppUsersPool.add(cleanSender)
        persistDynamicUsers(context)
        recordRecentFriend(context, cleanSender)

        val item = ReceivedCheerItem(
            id = "deeplink_$now",
            maskedUserId = cleanSender,
            countryFlag = "",
            message = cleanMsg,
            timeAgo = tr(context, "cheer_time_just_now"),
            timestampMs = now
        )
        receiveCheerItem(item, context)

        // Respect daily mutual growth cap so deep links cannot be replayed infinitely
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)
        val currentStage = prefs.getInt(KEY_SNOWMAN_STAGE, _snowmanStage.value).coerceIn(0, 5)
        val replyGrowthUsed = prefs.getInt(KEY_DAILY_REPLY_GROWTH, _dailyReplyGrowthUsed.value)
        val sendGrowthUsed = prefs.getInt(KEY_DAILY_SEND_GROWTH, _dailySendGrowthUsed.value)
        val totalGrowthUsed = sendGrowthUsed + replyGrowthUsed
        if (currentStage < 5 &&
            replyGrowthUsed < MAX_DAILY_REPLY_GROWTH &&
            totalGrowthUsed < MAX_DAILY_TOTAL_GROWTH
        ) {
            val nextStage = (currentStage + 1).coerceAtMost(5)
            val nextReplyGrowth = replyGrowthUsed + 1
            prefs.edit()
                .putInt(KEY_SNOWMAN_STAGE, nextStage)
                .putInt(KEY_DAILY_REPLY_GROWTH, nextReplyGrowth)
                .apply()
            _snowmanStage.value = nextStage
            _dailyReplyGrowthUsed.value = nextReplyGrowth
        }

        SnowmanSoundManager.playSendCheerSound(context)
        return true
    }

    fun consumePendingCheerAfterArchive(context: Context) {
        if (pendingQueue.isNotEmpty()) {
            val pendingItem = pendingQueue.removeAt(0)
            _receivedCheersList.value = _receivedCheersList.value + pendingItem
            _receivedCheersCount.value = _receivedCheersList.value.size
            persistInbox(context)
            persistPendingQueue(context)

            val prefs = getPrefs(context)
            prefs.edit().putInt(KEY_SNOWMAN_STAGE, 1).apply()
            _snowmanStage.value = 1

            showCheerNotification(context, pendingItem.maskedUserId, "", pendingItem.message)
        }
    }

    fun showCheerNotification(
        context: Context,
        senderMaskedId: String,
        countryFlag: String,
        messageText: String,
        messageId: String? = null
    ) {
        if (!_isReceivingEnabled.value) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = "irisfit_cheer_channel_v2"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channel = NotificationChannel(
            channelId,
            tr(context, "cheer_notif_channel_name"),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = tr(context, "cheer_notif_channel_desc")
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("target_screen", "cheer")
            if (!messageId.isNullOrBlank()) {
                putExtra("clear_message_id", messageId)
            }
        }
        val notifId = messageId.hashCode().takeIf { it != 0 } ?: 1001
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deleteIntent = Intent(context, com.example.myapplication.receiver.CheerNotificationDeleteReceiver::class.java).apply {
            action = "com.irisfit.app.ACTION_DELETE_CHEER_NOTIFICATION"
            if (!messageId.isNullOrBlank()) {
                putExtra("message_id", messageId)
            }
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notifId,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_irisfit)
            .setContentTitle(tr(context, "cheer_notif_title_fmt").format(senderMaskedId))
            .setContentText(messageText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching { notificationManager.notify(notifId, notification) }
    }

    fun openNotificationChannelSettings(context: Context) {
        val channelId = "irisfit_cheer_channel_v2"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (notificationManager != null && notificationManager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(
                channelId,
                tr(context, "cheer_notif_channel_name").ifBlank { "IrisFit Cheer" },
                NotificationManager.IMPORTANCE_DEFAULT
            )
            runCatching { notificationManager.createNotificationChannel(channel) }
        }

        val addNewTaskIfNeeded: Intent.() -> Unit = {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            addNewTaskIfNeeded()
        }
        val appNotifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addNewTaskIfNeeded()
        }
        val appDetailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null)
        ).apply {
            addNewTaskIfNeeded()
        }

        val target = listOf(channelIntent, appNotifIntent, appDetailsIntent)
            .firstOrNull { it.resolveActivity(context.packageManager) != null }
            ?: appNotifIntent

        runCatching { context.startActivity(target) }
            .onFailure { runCatching { context.startActivity(appNotifIntent) } }
    }

    fun showFatigueAlertNotification(context: Context, title: String, messageText: String, actionType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = "irisfit_fatigue_alert_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channel = NotificationChannel(
            channelId,
            tr(context, "fatigue_notif_channel_name"),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = tr(context, "fatigue_notif_channel_desc")
        }
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("fatigue_action", actionType)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_irisfit)
            .setContentTitle(title)
            .setContentText(messageText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching { notificationManager.notify(2002, notification) }
    }

    private fun resetDailyCountIfNeeded(prefs: SharedPreferences) {
        val todayStr = Calendar.getInstance().run {
            "${get(Calendar.YEAR)}-${get(Calendar.DAY_OF_YEAR)}"
        }
        val lastDate = prefs.getString(KEY_LAST_CHEER_DATE, "")
        if (lastDate != todayStr) {
            prefs.edit()
                .putString(KEY_LAST_CHEER_DATE, todayStr)
                .putInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
                .putInt(KEY_CHEER_RECEIVED_COUNT_TODAY, 0)
                .putInt(KEY_DAILY_SEND_GROWTH, 0)
                .putInt(KEY_DAILY_REPLY_GROWTH, 0)
                .remove(KEY_SENT_TODAY_JSON)
                .apply()
            sentRecipientIdsToday.clear()
            _sentCheersCount.value = 0
            _dailySendGrowthUsed.value = 0
            _dailyReplyGrowthUsed.value = 0
        }
    }

    fun resetSentCountForTesting(context: Context) {
        getPrefs(context).edit()
            .putInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
            .putInt(KEY_DAILY_SEND_GROWTH, 0)
            .putInt(KEY_DAILY_REPLY_GROWTH, 0)
            .putInt(KEY_SNOWMAN_STAGE, 0)
            .remove(KEY_SENT_TODAY_JSON)
            .apply()
        sentRecipientIdsToday.clear()
        _sentCheersCount.value = 0
        _dailySendGrowthUsed.value = 0
        _dailyReplyGrowthUsed.value = 0
        _snowmanStage.value = 0
    }

    @Synchronized
    fun resetCooldownAtomic(context: Context) {
        getPrefs(context).edit().putLong(KEY_LAST_SENT_TIMESTAMP, 0L).apply()
        cooldownJob?.cancel()
        _cooldownSeconds.value = 0L
    }

    fun getPendingQueueSize(): Int = pendingQueue.size

    fun clearPendingQueueAndInbox(context: Context) {
        pendingQueue.clear()
        sentRecipientIdsToday.clear()
        _receivedCheersList.value = emptyList()
        _receivedCheersCount.value = 0
        getPrefs(context).edit()
            .remove(KEY_INBOX_JSON)
            .remove(KEY_SENT_TODAY_JSON)
            .apply()
    }

    fun clearAllLocalCheerData(context: Context) {
        cooldownJob?.cancel()
        pendingQueue.clear()
        sentRecipientIdsToday.clear()
        dynamicAppUsersPool.clear()
        _receivedCheersList.value = emptyList()
        _receivedCheersCount.value = 0
        _recentCheerFriends.value = emptyList()
        _snowmanStage.value = 0
        _sentCheersCount.value = 0
        _dailySendGrowthUsed.value = 0
        _dailyReplyGrowthUsed.value = 0
        _cooldownSeconds.value = 0L
        _myNicknameState.value = ""
        _myTagCodeState.value = ""
        getPrefs(context).edit().clear().apply()
        FirebaseCheerRepository.clearCachedProfileSync()
    }
}
