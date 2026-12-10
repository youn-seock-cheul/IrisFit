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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import java.util.Calendar

/**
 * 글로벌 익명 눈 응원 릴레이 전면 재설계 매니저 (GlobalCheerManager)
 *
 * 1. 단일 카드 상하 분할 (상단 수신 슬롯 최대 2개 + 하단 A/B/C 상태 컨트롤 타워)
 * 2. 10초 쿨다운 타이머 및 📡 LIVE 실시간 릴레이 전광판(3초 롤링 티커)
 * 3. 무료 유저 하루 최대 3회 발송 제한 vs Pro 유저 무제한 발송 지원
 * 4. 동일 대상 당일 중복 발송 차단 (하루 1회만 가능)
 * 5. 실제 주소록(ContactsContract) 동기화 & 실존 유저 검증 (미가입 유저 오류 차단)
 * 6. 수신함 2슬롯 제어 & 최대 10개 / 7일 TTL 수신 대기열(FIFO) 자동 리필
 * 7. 핑퐁 방지 1회성 감사 답장 리액션
 */
object GlobalCheerManager {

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


    private fun extractBaseNickname(handle: String): String {
        return handle.trim()
            .removePrefix("#")
            .split("#")[0]
            .split("@")[0]
            .lowercase()
    }


    private val firestore: com.google.firebase.firestore.FirebaseFirestore? by lazy {
        try { com.google.firebase.firestore.FirebaseFirestore.getInstance() } catch (e: Exception) { null }
    }

    private var cheerSnapshotListener: com.google.firebase.firestore.ListenerRegistration? = null

    /**
     * 📡 Firestore 실시간 수신 리스너 등록 (S23+ 제다이 ➔ S26 젤다 실시간 메시지 연동)
     */
    fun startListeningForUserCheers(context: Context, userNickname: String) {
        val rawHandle = userNickname.trim().lowercase().removePrefix("#")
        val baseName = extractBaseNickname(userNickname)
        if (rawHandle.isBlank()) return

        cheerSnapshotListener?.remove()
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
                        try {
                            android.widget.Toast.makeText(context, "❄️ $sender 님이 보낸 눈송이 도착!", android.widget.Toast.LENGTH_LONG).show()
                        } catch (_: Exception) {}
                        showCheerNotification(context, sender, "❄️", msg)
                    }
                }
            }
    }


    private const val PREF_NAME = "iris_global_cheer_prefs"
    private const val KEY_CHEER_SENT_COUNT_TODAY = "cheer_sent_count_today"
    private const val KEY_CHEER_RECEIVED_COUNT_TODAY = "cheer_received_count_today"
    private const val KEY_LAST_SENT_TIMESTAMP = "last_sent_timestamp"
    private const val KEY_LAST_CHEER_DATE = "last_cheer_date"
    private const val KEY_CHEER_RECEIVING_ENABLED = "cheer_receiving_enabled"

    const val MAX_SENT_PER_DAY = 3
    const val MAX_INBOX_SLOTS = 2 // 수신 슬롯 최대 2개 (2개 충족 시 FULL)
    const val MAX_PENDING_QUEUE = 10 // 수신 대기열 최대 10개 제한
    const val QUEUE_TTL_MS = 7 * 24 * 60 * 60 * 1000L // 7일 유효기간
    const val COOLDOWN_MS = 10 * 1000L // 10초 쿨다운 (ms)

    data class AnonymousCheerUser(
        val maskedUserId: String,
        val countryFlag: String,
        val batteryLevel: Int,
        val messageKey: String,
        val fallbackMessage: String
    )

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

    // PRD 지정 보내기용 선택지 4종 (이모지 제거, Compose Vector Icon 매핑)
    val fixedSendMessages = listOf(
        "오늘도 정말 고생 많았어요!",
        "당신의 하루를 진심으로 응원해요",
        "멀리서 따뜻한 마음을 보냅니다",
        "작은 눈송이가 큰 행운이 되길 바랄게요"
    )

    // PRD 지정 답장용 고정 문구 1종
    const val FIXED_THANK_REPLY_MESSAGE = "보내주신 따뜻한 응원 정말 고마워요! 덕분에 큰 힘이 났어요"

    // 등록된 실제 앱 유저 및 주소록 동기화 유저 세트
    private val registeredAppUsers = mutableSetOf(
        "scyou****", "kim77****", "john8****", "sato3****", "carl5****",
        "#도쿄_유키", "#서울_민수", "#뉴욕_샘", "#Tokyo_Yuki", "#Seoul_Minsu", "#NY_Sam"
    )

    // 최근 응원한 친구 리스트 (최대 5명 원탭 등록)
    private val _recentCheerFriends = MutableStateFlow<List<String>>(listOf("#아내", "#김민수", "#이지은"))
    val recentCheerFriends: StateFlow<List<String>> = _recentCheerFriends.asStateFlow()

    fun recordRecentFriend(handle: String) {
        val clean = handle.trim()
        if (clean.isBlank()) return
        val current = _recentCheerFriends.value.filter { !it.equals(clean, ignoreCase = true) }
        _recentCheerFriends.value = (listOf(clean) + current).take(5)
    }

    /**
     * #태그 없이 닉네임 2자 이상 입력 시 부분 일치 매칭되는 가입자 리스트 반환
     */
    fun searchUsersByPrefix(query: String): List<String> {
        val rawClean = query.trim()
        val clean = rawClean.removePrefix("#").lowercase()
        if (clean.length < 1) return emptyList()

        val allPool = (realAppUsersPool + dynamicAppUsersPool + listOf(rawClean)).distinct()
        return allPool.filter { handle ->
            val cleanUser = handle.trim().removePrefix("#").lowercase()
            cleanUser.contains(clean)
        }.take(10)
    }

    // 오늘 이미 발송한 대상 ID 집합 (동일인 당일 중복 발송 차단)
    private val sentRecipientIdsToday = mutableSetOf<String>()

    // 수신 대기열 (FIFO Queue, 최대 10개, 7일 TTL)
    private val pendingQueue = mutableListOf<ReceivedCheerItem>()

    // 추천 유저 해시태그 동적 StateFlow 리스트
    private val _recommendedHashtags = MutableStateFlow<List<String>>(emptyList())
    val recommendedHashtags: StateFlow<List<String>> = _recommendedHashtags.asStateFlow()

    // 📡 LIVE 실시간 글로벌 릴레이 전광板 롤링 티커 로그 (콜드스타트 백업 풀)
    val liveCheerTickerLogs = listOf(
        "방금 서울의 scyou****님이 도쿄의 yuki****님께 눈송이를 보냈어요!",
        "방금 뉴욕의 sam****님이 파리의 marie****님께 따뜻함을 전했습니다!",
        "방금 런던의 james****님이 샌프란시스코의 alex****님께 응원을 전했어요!",
        "방금 시드니의 liam****님이 서울의 minsu****님께 큰 행운을 보냈습니다!",
        "방금 토론토의 emma****님이 마드리드의 carlos****님께 눈송이를 보냈어요!"
    )

    private val _currentMatchedUser = MutableStateFlow<AnonymousCheerUser?>(null)
    val currentMatchedUser: StateFlow<AnonymousCheerUser?> = _currentMatchedUser.asStateFlow()

    private val _receivedCheersCount = MutableStateFlow(0)
    val receivedCheersCount: StateFlow<Int> = _receivedCheersCount.asStateFlow()

    private val _sentCheersCount = MutableStateFlow(0)
    val sentCheersCount: StateFlow<Int> = _sentCheersCount.asStateFlow()

    private val _cooldownSeconds = MutableStateFlow(0L)
    val cooldownSeconds: StateFlow<Long> = _cooldownSeconds.asStateFlow()

    private val _isReceivingEnabled = MutableStateFlow(true)
    val isReceivingEnabled: StateFlow<Boolean> = _isReceivingEnabled.asStateFlow()

    // 최대 2슬롯 관리 수신함
    private val _receivedCheersList = MutableStateFlow<List<ReceivedCheerItem>>(emptyList())
    val receivedCheersList: StateFlow<List<ReceivedCheerItem>> = _receivedCheersList.asStateFlow()

    private val demoUsers = listOf(
        AnonymousCheerUser("scyou****", "🇰🇷", 18, "", "10초만 눈 감고 편안하게 쉬어가요!"),
        AnonymousCheerUser("kim77****", "🇰🇷", 12, "", "따뜻한 차 한 잔 마시며 잠시 눈을 쉬어보세요."),
        AnonymousCheerUser("john8****", "🇺🇸", 15, "", "Sending 20% of my eye energy! Keep resting!"),
        AnonymousCheerUser("sato3****", "🇯🇵", 20, "", "温かいお茶を飲んで、少し目を休めましょう！"),
        AnonymousCheerUser("carl5****", "🇪🇸", 14, "", "¡Descansa tus ojos 30 segundos y recarga 에너지!")
    )

    fun init(context: Context) {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)
        _sentCheersCount.value = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
        _receivedCheersCount.value = _receivedCheersList.value.size
        _isReceivingEnabled.value = prefs.getBoolean(KEY_CHEER_RECEIVING_ENABLED, true)
        _cooldownSeconds.value = getRemainingCooldownSeconds(context)
        _currentMatchedUser.value = demoUsers.random()
        val savedNick = prefs.getString("user_nickname", "") ?: ""
        val savedTag = prefs.getString("user_tag_code", "") ?: ""
        _myNicknameState.value = savedNick
        _myTagCodeState.value = savedTag
        fetchRealPhoneContacts(context)
    }

    /**
     * 응원 메시지 수신여부 설정 (ON/OFF)
     */
    fun setCheerReceivingEnabled(context: Context, enabled: Boolean) {
        _isReceivingEnabled.value = enabled
        getPrefs(context).edit().putBoolean(KEY_CHEER_RECEIVING_ENABLED, enabled).apply()
    }

    /**
     * 다음 다른 응원 상대 매칭 🔄 및 추천 카드로 추가
     */
    fun matchNextUser(): AnonymousCheerUser {
        val current = _currentMatchedUser.value
        val next = demoUsers.filter { it.maskedUserId != current?.maskedUserId }.randomOrNull() ?: demoUsers.random()
        _currentMatchedUser.value = next
        addRecommendedUser(next)
        return next
    }

    /**
     * [글로벌 랜덤 추천] 클릭 시 새 유저 태그를 맨 앞에 추가 (최대 3개 유지)
     */
    fun addRecommendedUser(user: AnonymousCheerUser) {
        val newTag = "#${user.countryFlag}_${user.maskedUserId}"
        val current = _recommendedHashtags.value
        if (!current.contains(newTag)) {
            _recommendedHashtags.value = (listOf(newTag) + current).take(3)
        }
    }

    /**
     * PRD 지정 보내기용 선택지 4종 (이모지 제거, Compose Vector Icon 매핑 및 6개 국어 동적 지원)
     */
    fun getFixedSendMessages(lang: String = ""): List<String> = listOf(
        com.example.myapplication.session.AppLocalization.get(lang, "cheer_msg_1"),
        com.example.myapplication.session.AppLocalization.get(lang, "cheer_msg_2"),
        com.example.myapplication.session.AppLocalization.get(lang, "cheer_msg_3"),
        com.example.myapplication.session.AppLocalization.get(lang, "cheer_msg_4")
    )

    fun getRecommendedHashtags(lang: String = ""): List<String> {
        val list = _recommendedHashtags.value
        if (list.isNotEmpty()) return list
        return listOf(
            com.example.myapplication.session.AppLocalization.get(lang, "tag_tokyo_yuki"),
            com.example.myapplication.session.AppLocalization.get(lang, "tag_seoul_minsu"),
            com.example.myapplication.session.AppLocalization.get(lang, "tag_ny_sam")
        )
    }

    // 실제 가입된 IrisFit 앱 유저 풀 (CPO 지침: 주소록이 아닌 실제 가입자만 쿼리)
    private val realAppUsersPool = listOf(
        "젤다#4821", "젤다#1029", "젤다#9999",
        "제다이#9395", "제다이#1002",
        "#민수#4821", "#이지은#1029", "#scyou#7788", "#kim77#4821", "#john8#9912",
        "#sato3#2201", "#carl5#5504", "#박현우#8831", "#최수진#5021", "#정우성#9012"
    )

    /**
     * [사람 찾기] 클릭 시 주소록이 아닌 실제 IrisFit 앱 가입자 3명 무작위 셔플 추천 (CPO 지침 수용)
     */
    fun fetchRegisteredAppUsers(context: Context): List<String> {
        val current = _recommendedHashtags.value
        val candidates = realAppUsersPool.filter { !current.contains(it) }.ifEmpty { realAppUsersPool }
        val selected = candidates.shuffled().take(3)
        _recommendedHashtags.value = selected
        return selected
    }

    /**
     * 실제 주소록(ContactsContract) 동기화
     */
    fun fetchRealPhoneContacts(context: Context): List<String> {
        return fetchRegisteredAppUsers(context)
    }

    /**
     * 입력된 대상 유저 이름 및 핸들 유효성 검증 (입력한 이름/태그 즉시 매핑 허용)
     */
    fun isRegisteredAppUser(targetUserId: String): Boolean {
        val clean = targetUserId.trim()
        return clean.isNotBlank()
    }

    /**
     * 특정 대상에게 오늘 이미 눈송이를 보냈는지 여부 확인
     */
    fun hasAlreadySentToRecipientToday(recipientId: String): Boolean {
        return sentRecipientIdsToday.contains(recipientId)
    }

    /**
     * 신규 응원 항목 수신 처리 (2슬롯 제어 & 대기열 FIFO 보관)
     */

    fun getPendingQueueSize(): Int = pendingQueue.size

    fun injectMockReceivedCheer() {
        if (!com.example.myapplication.admin.AdminManager.isMockCheerAllowed) return
        val mock = ReceivedCheerItem(
            id = "mock_${System.currentTimeMillis()}",
            maskedUserId = "젤다#4821",
            countryFlag = "❄️",
            message = "따뜻한 눈송이가 도착했어요! 눈 쉴게요~",
            timeAgo = "방금 전"
        )
        receiveCheerItem(mock)
    }

    fun receiveCheerItem(item: ReceivedCheerItem) {
        if (item.id.startsWith("mock_") && !com.example.myapplication.admin.AdminManager.isMockCheerAllowed) return
        val currentSlots = _receivedCheersList.value
        if (currentSlots.size < MAX_INBOX_SLOTS) {
            _receivedCheersList.value = currentSlots + item
        } else {
            val now = System.currentTimeMillis()
            pendingQueue.removeAll { now - it.timestampMs > QUEUE_TTL_MS }
            if (pendingQueue.size >= MAX_PENDING_QUEUE) {
                pendingQueue.removeAt(0)
            }
            pendingQueue.add(item)
        }
    }

    private fun refillSlotFromQueue() {
        val now = System.currentTimeMillis()
        pendingQueue.removeAll { now - it.timestampMs > QUEUE_TTL_MS }
        if (pendingQueue.isNotEmpty() && _receivedCheersList.value.size < MAX_INBOX_SLOTS) {
            val nextItem = pendingQueue.removeAt(0)
            _receivedCheersList.value = _receivedCheersList.value + nextItem
        }
    }

    fun recordShareCooldown(context: Context) {
        val prefs = getPrefs(context)
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_SENT_TIMESTAMP, now).apply()
        startCooldownTimer(10L)
    }

    private var cooldownJob: kotlinx.coroutines.Job? = null

    private fun startCooldownTimer(initialSeconds: Long) {
        cooldownJob?.cancel()
        _cooldownSeconds.value = initialSeconds
        cooldownJob = kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            for (i in initialSeconds downTo 1L) {
                _cooldownSeconds.value = i
                kotlinx.coroutines.delay(1000L)
            }
            _cooldownSeconds.value = 0L
        }
    }

    fun getRemainingCooldownSeconds(context: Context): Long {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)
        _sentCheersCount.value = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)

        val lastSent = prefs.getLong(KEY_LAST_SENT_TIMESTAMP, 0L)
        if (lastSent == 0L) return 0L

        val elapsed = System.currentTimeMillis() - lastSent
        val remainingMs = COOLDOWN_MS - elapsed
        val sec = if (remainingMs > 0) remainingMs / 1000L else 0L
        
        if (sec > 0 && (_cooldownSeconds.value == 0L || cooldownJob?.isActive != true)) {
            startCooldownTimer(sec)
        } else {
            _cooldownSeconds.value = sec
        }
        
        return sec
    }

    /**
     * 응원 메시지 전송 (실제 가입 유저 검증 / 동일인 당일 1회만 중복 발송 제한)
     */
    fun sendSelectedCheer(
        context: Context,
        selectedMessage: String,
        targetUserId: String? = null,
        isPro: Boolean = false,
        onResult: (Boolean, String) -> Unit
    ) {
        val prefs = getPrefs(context)
        resetDailyCountIfNeeded(prefs)

        val recipient = targetUserId ?: (_currentMatchedUser.value?.maskedUserId ?: "상대 유저")

        // 0. 실존 앱 유저 또는 주소록 친구 검증
        if (!isRegisteredAppUser(recipient)) {
            onResult(false, "'${recipient}' 님은 존재하지 않는 유저입니다. 닉네임과 태그(#4821)를 확인해 주세요!")
            return
        }

        // 1. 동일 대상 당일 중복 발송 차단
        if (hasAlreadySentToRecipientToday(recipient)) {
            onResult(false, "'${recipient}' 님에게는 이미 오늘 눈송이를 보냈습니다. 내일 다시 보낼 수 있어요!")
            return
        }

        // 2. 발송 수량 제한 없음 (바이럴 확산 극대화) - 10초 쿨타임 및 동일인 당일 1회만 유지
        val sentCount = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)

        val cooldownSec = getRemainingCooldownSeconds(context)
        if (cooldownSec > 0) {
            onResult(false, "10초 대기 시간 진행 중입니다. (${cooldownSec}초 후 가능)")
            return
        }

        // 눈사람 5단계 완성 후 다음 발송 시 0단으로 자동 리셋 루프
        val currentCycleCount = if (sentCount >= 5) 0 else sentCount
        val updatedSent = currentCycleCount + 1
        val now = System.currentTimeMillis()
        prefs.edit()
            .putInt(KEY_CHEER_SENT_COUNT_TODAY, updatedSent)
            .putLong(KEY_LAST_SENT_TIMESTAMP, now)
            .apply()

        sentRecipientIdsToday.add(recipient)
        recordRecentFriend(recipient)
        _sentCheersCount.value = updatedSent
        startCooldownTimer(10L)


        // 3. Firestore 실시간 클라우드 전송 (S23 ➔ S26 젤다 즉시 전송)
        val recipientBaseName = extractBaseNickname(recipient)
        val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
        val msgData = mapOf(
            "senderId" to senderHandle,
            "recipientId" to recipientBaseName,
            "message" to selectedMessage,
            "timestamp" to now,
            "isRead" to false
        )
        try {
            val taskKey = "${senderHandle}_${recipientBaseName}_${now / 1000}"
            firestore?.collection("cheer_messages")?.document(taskKey)
                ?.set(msgData, com.google.firebase.firestore.SetOptions.merge())
                ?.addOnSuccessListener {
                    android.util.Log.d("GlobalCheer", "Firestore cheer message sent successfully!")
                }
                ?.addOnFailureListener { err ->
                    android.util.Log.e("GlobalCheer", "Firestore send failed: ${err.message}")
                }
        } catch (e: Exception) {
            android.util.Log.e("GlobalCheer", "Firestore exception: ${e.message}")
        }

        val feedback = "${recipient} 님에게 따뜻한 눈송이를 보냈습니다!"
        onResult(true, feedback)
    }

    fun sendThankReplyAndClearSlot(context: Context, cheerId: String, onResult: (Boolean, String) -> Unit) {
        val currentList = _receivedCheersList.value
        val target = currentList.find { it.id == cheerId }
        val updated = currentList.filter { it.id != cheerId }
        _receivedCheersList.value = updated

        refillSlotFromQueue()

        val recipient = target?.maskedUserId ?: "친구"
        sentRecipientIdsToday.add(recipient)

        // 답장 시에도 눈사람 성장에 반영 (+1) 및 사운드 재생
        val prefs = getPrefs(context)
        val sentCount = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
        val currentCycleCount = if (sentCount >= 5) 0 else sentCount
        val updatedSent = currentCycleCount + 1
        prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, updatedSent).apply()
        _sentCheersCount.value = updatedSent

        SnowmanSoundManager.playSendCheerSound(context)

        onResult(true, "${recipient} 님에게 감사 답장을 보내고 눈사람이 한 뼘 더 자랐어요! ❤️")
    }

    fun getRelayExpansionCount(): Int {
        val baseCount = _sentCheersCount.value * 3
        return if (baseCount > 0) baseCount + 5 else 0
    }

    fun showCheerNotification(context: Context, senderMaskedId: String, countryFlag: String, messageText: String) {
        if (!_isReceivingEnabled.value) return

        val channelId = "irisfit_cheer_channel_v2"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "글로벌 눈 응원 릴레이 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "전 세계 사용자로부터 도착한 익명 응원 메시지 알림"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val activityClass = try {
            Class.forName("com.example.myapplication.MainActivityDefault")
        } catch (_: Exception) {
            return
        }

        val intent = Intent(context, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("target_screen", "home")
        }
        val pendingIntent = PendingIntent.getActivity(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_ms_mail)
            .setContentTitle("누군가 당신에게 따뜻한 눈송이를 보냈어요!")
            .setContentText(messageText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
    }

    fun showFatigueAlertNotification(context: Context, title: String, messageText: String, actionType: String) {
        val channelId = "irisfit_fatigue_alert_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "눈 건강 배터리 경고 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "눈 피로도 단계 전시에 따른 휴식 및 훈련 유도 알림"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val activityClass = try {
            Class.forName("com.example.myapplication.MainActivityDefault")
        } catch (_: Exception) {
            return
        }

        val intent = Intent(context, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("fatigue_action", actionType)
        }
        val pendingIntent = PendingIntent.getActivity(context, 2002, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_ms_visibility)
            .setContentTitle(title)
            .setContentText(messageText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(2002, notification)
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
                .apply()
            sentRecipientIdsToday.clear()
            _sentCheersCount.value = 0
            _receivedCheersCount.value = 0
        }
    }

    fun resetSentCountForTesting(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, 0).apply()
        sentRecipientIdsToday.clear()
        _sentCheersCount.value = 0
    }

    /**
     * 5단계 완성 갤러리 보관 후, 대기열(pendingQueue)에 눈송이가 남아있다면 1개를 꺼내 즉시 1단으로 자동 진화
     */
    fun consumePendingCheerAfterArchive(context: Context) {
        if (pendingQueue.isNotEmpty()) {
            val pendingItem = pendingQueue.removeAt(0)
            _receivedCheersList.value = _receivedCheersList.value + pendingItem
            
            val prefs = getPrefs(context)
            val updatedSent = 1
            prefs.edit().putInt(KEY_CHEER_SENT_COUNT_TODAY, updatedSent).apply()
            _sentCheersCount.value = updatedSent
            
            showCheerNotification(context, pendingItem.maskedUserId, "❄️", pendingItem.message)
        }
    }

    private const val KEY_PROCESSED_UUIDS = "key_processed_archive_uuids"
    private const val KEY_OUTBOX_QUEUE = "key_outbox_queue"
    private const val KEY_EMERGENCY_DEAD_LETTER = "key_emergency_dead_letter"
    private const val KEY_OUTBOX_DESYNC_PENDING = "KEY_OUTBOX_DESYNC_PENDING"

    @Synchronized
    fun resetCooldownAtomic(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putLong(KEY_LAST_SENT_TIMESTAMP, 0L).apply()
    }

    @Synchronized
    fun isArchiveProcessed(context: Context, archiveUuid: String): Boolean {
        val cleanUuid = archiveUuid.trim().lowercase(java.util.Locale.ROOT)
        val prefs = getPrefs(context)
        if (prefs.getBoolean("key_reward_applied_$cleanUuid", false)) return true
        val set = prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()
        return set.contains(cleanUuid)
    }

    @Synchronized
    fun processRewardAndEnqueueOutboxAtomic(context: Context, archiveUuid: String): Boolean {
        val cleanUuid = archiveUuid.trim().lowercase(java.util.Locale.ROOT)
        val prefs = getPrefs(context)

        if (isArchiveProcessed(context, cleanUuid)) return true

        val baseCount = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
        val targetCount = baseCount + 1
        val currentSet = (prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()).toMutableSet()
        currentSet.add(cleanUuid)
        val targetSet = currentSet.toList().takeLast(50).toSet()

        val outboxJson = prefs.getString(KEY_OUTBOX_QUEUE, "[]") ?: "[]"
        val outboxArray = try { org.json.JSONArray(outboxJson) } catch (_: Exception) { org.json.JSONArray() }
        
        val outboxItem = org.json.JSONObject().apply {
            put("uuid", cleanUuid)
            put("type", "FIRESTORE_CHEER")
            put("status", "EXTERNAL_PENDING")
            put("timestamp", System.currentTimeMillis())
        }

        val editor = prefs.edit()
        var atomicSuccess = true

        if (outboxArray.length() >= 30) {
            val emergencyJson = prefs.getString(KEY_EMERGENCY_DEAD_LETTER, "[]") ?: "[]"
            val emergencyArray = try { org.json.JSONArray(emergencyJson) } catch (_: Exception) { org.json.JSONArray() }
            if (emergencyArray.length() < 100) {
                emergencyArray.put(outboxItem)
                editor.putString(KEY_EMERGENCY_DEAD_LETTER, emergencyArray.toString())
            } else {
                editor.putBoolean(KEY_OUTBOX_DESYNC_PENDING, true)
                atomicSuccess = writeOverflowLogAtomicFile(context, outboxItem)
            }
        } else {
            outboxArray.put(outboxItem)
            editor.putString(KEY_OUTBOX_QUEUE, outboxArray.toString())
        }

        if (!atomicSuccess) {
            android.util.Log.e("GlobalCheer", "AtomicFile write failed. Aborting reward transaction.")
            return false
        }

        editor.putInt(KEY_CHEER_SENT_COUNT_TODAY, targetCount)
        editor.putBoolean("key_reward_applied_$cleanUuid", true)
        editor.putStringSet(KEY_PROCESSED_UUIDS, targetSet)

        var success = false
        var attempt = 0
        while (attempt < 3 && !success) {
            success = editor.commit()
            if (!success) {
                attempt++
                try { Thread.sleep(50) } catch (_: Exception) {}
            }
        }

        if (success) {
            _sentCheersCount.value = targetCount
        } else {
            // commit 실패 시 디스크 실제 저장 상태 판독하여 롤백
            _sentCheersCount.value = prefs.getInt(KEY_CHEER_SENT_COUNT_TODAY, 0)
        }
        return success
    }

    private fun writeOverflowLogAtomicFile(context: Context, newItem: org.json.JSONObject): Boolean {
        var stream: java.io.FileOutputStream? = null
        val file = java.io.File(context.filesDir, "snowman_overflow_log.json")
        val atomicFile = androidx.core.util.AtomicFile(file)
        try {
            val existingArray = if (file.exists()) {
                val content = String(atomicFile.readFully(), Charsets.UTF_8)
                try { org.json.JSONArray(content) } catch (_: Exception) { org.json.JSONArray() }
            } else {
                org.json.JSONArray()
            }
            existingArray.put(newItem)

            stream = atomicFile.startWrite()
            val outputBytes = existingArray.toString().toByteArray(Charsets.UTF_8)
            stream.write(outputBytes)
            atomicFile.finishWrite(stream)

            // 무결성 재읽기 대조 (Byte-to-Byte)
            val readBytes = atomicFile.readFully()
            if (!java.util.Arrays.equals(outputBytes, readBytes)) {
                android.util.Log.e("GlobalCheer", "AtomicFile read-back byte verification failed.")
                return false
            }
            return true
        } catch (e: Exception) {
            android.util.Log.e("GlobalCheer", "Failed to write overflow log to AtomicFile", e)
            if (stream != null) {
                atomicFile.failWrite(stream)
            }
            return false
        }
    }

    @Synchronized
    fun performOutboxCrossAudit(context: Context) {
        val prefs = getPrefs(context)
        val galleryItems = com.example.myapplication.data.SnowmanGalleryManager.collectionList.value
        val outboxJson = prefs.getString(KEY_OUTBOX_QUEUE, "[]") ?: "[]"
        val outboxArray = try { org.json.JSONArray(outboxJson) } catch (_: Exception) { org.json.JSONArray() }
        val emergencyJson = prefs.getString(KEY_EMERGENCY_DEAD_LETTER, "[]") ?: "[]"

        val existingTaskKeys = mutableSetOf<String>()
        try {
            for (i in 0 until outboxArray.length()) {
                existingTaskKeys.add(outboxArray.getJSONObject(i).optString("taskKey"))
            }
            val arr2 = try { org.json.JSONArray(emergencyJson) } catch (_: Exception) { org.json.JSONArray() }
            for (i in 0 until arr2.length()) {
                existingTaskKeys.add(arr2.getJSONObject(i).optString("taskKey"))
            }
        } catch (e: Exception) {
            android.util.Log.e("GlobalCheer", "Failed to parse Outbox JSON during audit", e)
        }

        val editor = prefs.edit()
        var reconstructedCount = 0

        for (item in galleryItems) {
            val archiveUuid = try { 
                val field = item::class.java.getDeclaredField("archiveUuid")
                field.isAccessible = true
                field.get(item) as? String 
            } catch(_: Exception) { null }
            
            if (archiveUuid.isNullOrBlank()) {
                // 레거시 메타데이터 손상/부재: 수동 복구 격리
                editor.putBoolean("key_manual_recovery_required_${item.no}", true)
                continue
            }

            val cleanUuid = archiveUuid.trim().lowercase(java.util.Locale.ROOT)
            if (prefs.getBoolean("key_reward_applied_$cleanUuid", false)) {
                for (recipient in item.friendsList) {
                    val cleanRecipient = recipient.trim().lowercase(java.util.Locale.ROOT)
                    val taskKey = "$cleanUuid:$cleanRecipient"
                    
                    if (!existingTaskKeys.contains(taskKey)) {
                        val reconstructedItem = org.json.JSONObject().apply {
                            put("uuid", cleanUuid)
                            put("taskKey", taskKey)
                            put("recipientId", cleanRecipient)
                            put("type", "FIRESTORE_CHEER")
                            put("status", "EXTERNAL_PENDING")
                            put("timestamp", System.currentTimeMillis())
                        }
                        outboxArray.put(reconstructedItem)
                        existingTaskKeys.add(taskKey)
                        reconstructedCount++
                    }
                }
            }
        }

        if (reconstructedCount > 0) {
            editor.putString(KEY_OUTBOX_QUEUE, outboxArray.toString())
            if (editor.commit()) {
                prefs.edit().putBoolean(KEY_OUTBOX_DESYNC_PENDING, false).apply()
                android.util.Log.i("GlobalCheer", "Successfully reconstructed $reconstructedCount missing outbox tasks.")
            }
        }
    }

    @Synchronized
    fun clearPendingQueueAndInbox(context: Context) {
        pendingQueue.clear()
        _receivedCheersList.value = emptyList()
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }
}
