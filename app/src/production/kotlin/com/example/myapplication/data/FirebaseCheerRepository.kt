package com.example.myapplication.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class RemoteCheerMessage(
    val id: String,
    val senderHandle: String,
    val message: String,
    val createdAtMillis: Long
)

data class CheerDeliveryResult(
    val stored: Boolean,
    val delivered: Boolean,
    val status: String,
    val failureCode: String? = null
)

/**
 * Firebase boundary for anonymous identity, private profiles/devices, exact registered-handle
 * lookup, durable cheers, recipient acknowledgement, and the bounded inbox feed.
 *
 * Firestore remains the source of truth for cross-install messages. The local manager keeps the
 * existing two visible inbox slots and ten-item FIFO queue while this repository supplies the
 * oldest twelve unacknowledged remote messages.
 */
object FirebaseCheerRepository {
    private const val TAG = "FirebaseCheer"
    private const val USERS = "users"
    private const val HANDLES = "handles"
    private const val USER_DEVICES = "user_devices"
    private const val CHEER_MESSAGES = "cheer_messages"
    private const val CHEER_REACTIONS = "cheer_reactions"
    private const val MAX_INBOX_DOCUMENTS = 12
    private const val DELIVERY_STATUS_TIMEOUT_MS = 2_500L
    private const val LOOKUP_TIMEOUT_MS = 8_000L

    private val authLock = Any()

    @Volatile
    private var lastSyncedProfileKey: String? = null

    @Volatile
    private var authenticationTask: Task<AuthResult>? = null

    @Volatile
    private var inboxListenerUid: String? = null

    @Volatile
    private var inboxListener: ListenerRegistration? = null

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    /**
     * Drops the cached profile sync key so the next cheer re-registers the local profile.
     * Called when local cheer data is cleared so a stale sync cache cannot skip re-upload.
     */
    fun clearCachedProfileSync() {
        lastSyncedProfileKey = null
    }

    /** Starts anonymous sign-in, FID registration, and syncs an already saved local profile. */
    fun initialize(context: Context) {
        val appContext = context.applicationContext
        ensureAuthenticated(
            onSuccess = { uid ->
                runCatching {
                    FirebaseMessaging.getInstance().token
                        .addOnSuccessListener { token ->
                            if (!token.isNullOrBlank()) {
                                saveInstallationId(appContext, token)
                            }
                        }
                        .addOnFailureListener { error ->
                            Log.w(TAG, "FCM token retrieval failed", error)
                        }
                }.onFailure { error ->
                    Log.w(TAG, "FCM initialization failed", error)
                }

                val preferences = runCatching { PreferencesManager(appContext) }.getOrNull()
                val nickname = preferences?.userNickname.orEmpty().trim()
                val avatarId = ProfileAvatarManager.sanitizeAvatarId(preferences?.selectedProfileZodiacId ?: 0)
                if (nickname.isNotBlank()) {
                    registerProfileForUid(uid, nickname, avatarId = avatarId) { success, errorCode ->
                        if (!success) Log.w(TAG, "Profile sync failed: $errorCode")
                    }
                }
            },
            onFailure = { error ->
                Log.w(TAG, "Anonymous Firebase sign-in failed", error)
            }
        )
    }

    /** Dynamically verifies anonymous auth and Firestore connectivity. */
    fun checkConnectionStatus(
        onResult: (Boolean, String?) -> Unit
    ) {
        ensureAuthenticated(
            onSuccess = { uid ->
                db.collection(USERS).document(uid).get()
                    .addOnSuccessListener {
                        onResult(true, null)
                    }
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Firestore ping check failed", error)
                        onResult(false, error.message ?: "firestore_error")
                    }
            },
            onFailure = { error ->
                onResult(false, error.message ?: "authentication_failed")
            }
        )
    }

    fun registerProfile(
        context: Context,
        nickname: String,
        tagCode: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        ensureAuthenticated(
            onSuccess = { uid ->
                registerProfileForUid(uid, nickname, tagCode) { success, err ->
                    if (!success && !err.isNullOrBlank()) {
                        ErrorReportManager.reportError(
                            context = context,
                            where = "FirebaseCheerRepository / registerProfile",
                            what = "Firestore 프로필 저장 실패 ($err)",
                            how = "프로필 이름('$nickname') 저장 및 동기화 실행",
                            why = err
                        )
                    }
                    onResult(success, err)
                }
            },
            onFailure = {
                ErrorReportManager.reportError(
                    context = context,
                    where = "FirebaseCheerRepository / registerProfile",
                    what = "Firebase 인증 실패 (authentication_failed)",
                    how = "프로필 이름('$nickname') 저장 전 인증 확인",
                    why = "FirebaseAuth ensureAuthenticated returned failure"
                )
                onResult(false, "authentication_failed")
            }
        )
    }

    fun registerProfileForUid(
        uid: String,
        nickname: String,
        tagCode: String = "",
        avatarId: Int = 0,
        onResult: (Boolean, String?) -> Unit
    ) {
        val cleanNickname = nickname.trim().take(16)
        if (cleanNickname.isBlank()) {
            onResult(false, "invalid_profile")
            return
        }

        // Store clean profile name only (no #0000 tag suffix)
        val handle = cleanNickname
        val normalizedHandle = normalizeHandle(handle)
        val key = handleKey(normalizedHandle)
        val safeAvatarId = ProfileAvatarManager.sanitizeAvatarId(avatarId)
        val userRef = db.collection(USERS).document(uid)
        val newHandleRef = db.collection(HANDLES).document(key)

        db.runTransaction { transaction ->
            val currentProfile = transaction.get(userRef)
            val oldKey = currentProfile.getString("handleKey").orEmpty()
            val oldHandleRef = oldKey.takeIf { it.isNotBlank() && it != key }
                ?.let { db.collection(HANDLES).document(it) }
            val oldHandle = oldHandleRef?.let { transaction.get(it) }

            val createdAt = currentProfile.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()

            if (oldHandleRef != null && oldHandle?.getString("uid") == uid) {
                transaction.delete(oldHandleRef)
            }

            transaction.set(
                newHandleRef,
                mapOf(
                    "uid" to uid,
                    "handle" to handle,
                    "normalizedHandle" to normalizedHandle,
                    "avatarId" to safeAvatarId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.set(
                userRef,
                mapOf(
                    "uid" to uid,
                    "nickname" to cleanNickname,
                    "handle" to handle,
                    "handleKey" to key,
                    "normalizedHandle" to normalizedHandle,
                    "createdAt" to createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Profile registration failed", error)
            onResult(false, "firestore_error")
        }
    }

    /** Keeps the FID private to its owning Firebase UID. */
    fun saveInstallationId(context: Context, installationId: String) {
        if (installationId.isBlank()) return
        ensureAuthenticated(
            onSuccess = { uid ->
                db.collection(USER_DEVICES).document(uid)
                    .set(
                        mapOf(
                            "uid" to uid,
                            "installationId" to installationId.take(512),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Installation ID sync failed", error)
                    }
            },
            onFailure = { error ->
                Log.w(TAG, "Could not authenticate before installation sync", error)
            }
        )
    }

    /** Checks one exact normalized handle; directory listing is never used by the client. */
    fun resolveRegisteredHandle(
        context: Context,
        rawHandle: String,
        onResult: (String?) -> Unit
    ) {
        resolveRegisteredHandleWithAvatar(context, rawHandle) { handle, _ ->
            onResult(handle)
        }
    }

    fun resolveRegisteredHandleWithAvatar(
        context: Context,
        rawHandle: String,
        onResult: (String?, Int) -> Unit
    ) {
        val normalizedHandle = normalizeHandle(rawHandle)
        if (normalizedHandle.isBlank()) {
            onResult(null, 0)
            return
        }

        val completed = AtomicBoolean(false)
        val handler = Handler(Looper.getMainLooper())
        var timeoutRunnable: Runnable? = null
        val finish: (String?, Int) -> Unit = { resolved, avatarId ->
            if (completed.compareAndSet(false, true)) {
                timeoutRunnable?.let(handler::removeCallbacks)
                onResult(resolved, ProfileAvatarManager.sanitizeAvatarId(avatarId))
            }
        }
        timeoutRunnable = Runnable {
            Log.w(TAG, "Handle lookup timed out for $normalizedHandle")
            finish(null, 0)
        }
        handler.postDelayed(timeoutRunnable!!, LOOKUP_TIMEOUT_MS)

        ensureAuthenticated(
            onSuccess = {
                if (completed.get()) return@ensureAuthenticated
                val key = handleKey(normalizedHandle)
                db.collection(HANDLES).document(key).get()
                    .addOnSuccessListener { snapshot ->
                        val resolvedHandle = normalizedHandle.takeIf {
                            snapshot.exists() &&
                                snapshot.getString("normalizedHandle") == normalizedHandle
                        }?.let { snapshot.getString("handle") }
                        val avatarId = ProfileAvatarManager.sanitizeAvatarId(snapshot.getLong("avatarId")?.toInt() ?: 0)
                        finish(resolvedHandle, avatarId)
                    }
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Handle lookup failed", error)
                        finish(null, 0)
                    }
            },
            onFailure = {
                finish(null, 0)
            }
        )
    }

    /**
     * Persists first, then waits for the server-owned delivery status. A timeout reports a stored
     * pending message rather than claiming that a push was sent.
     */
    fun sendCheer(
        context: Context,
        senderHandle: String,
        recipientHandle: String,
        message: String,
        onResult: (CheerDeliveryResult) -> Unit
    ) {
        if (!RemoteAppConfigManager.config.value.enableGlobalCheer) {
            onResult(CheerDeliveryResult(false, false, "failed", "remote_paused"))
            return
        }
        val cleanMessage = message.trim().take(120)
        if (cleanMessage.isBlank()) {
            onResult(CheerDeliveryResult(false, false, "failed", "invalid_message"))
            return
        }

        val appContext = context.applicationContext
        val completed = AtomicBoolean(false)
        val stored = AtomicBoolean(false)
        val handler = Handler(Looper.getMainLooper())
        var listener: ListenerRegistration? = null
        var timeout: Runnable? = null
        val finish: (CheerDeliveryResult) -> Unit = { result ->
            if (completed.compareAndSet(false, true)) {
                timeout?.let(handler::removeCallbacks)
                listener?.remove()
                onResult(result)
            }
        }
        timeout = Runnable {
            finish(CheerDeliveryResult(stored.get(), false, "pending", "delivery_pending"))
        }
        handler.postDelayed(timeout!!, DELIVERY_STATUS_TIMEOUT_MS)

        ensureAuthenticated(
            onSuccess = { uid ->
                if (completed.get()) return@ensureAuthenticated

                val preferences = runCatching { PreferencesManager(appContext) }.getOrNull()
                val nickname = preferences?.userNickname.orEmpty().trim().take(16)
                if (nickname.isBlank()) {
                    finish(CheerDeliveryResult(false, false, "failed", "profile_missing"))
                    return@ensureAuthenticated
                }

                val avatarId = ProfileAvatarManager.sanitizeAvatarId(preferences?.selectedProfileZodiacId ?: 0)
                val ensureProfileReady: ((Boolean, String?) -> Unit) -> Unit = { cb ->
                    val cacheKey = "$uid:$nickname:$avatarId"
                    if (lastSyncedProfileKey == cacheKey) {
                        cb(true, null)
                    } else {
                        registerProfileForUid(uid, nickname, avatarId = avatarId) { profileSaved, profileError ->
                            if (profileSaved) lastSyncedProfileKey = cacheKey
                            cb(profileSaved, profileError)
                        }
                    }
                }

                ensureProfileReady { profileSaved, profileError ->
                    if (completed.get()) return@ensureProfileReady
                    if (!profileSaved) {
                        finish(CheerDeliveryResult(false, false, "failed", profileError ?: "profile_error"))
                        return@ensureProfileReady
                    }

                    resolveRecipientForUid(recipientHandle) { recipient ->
                        if (completed.get()) return@resolveRecipientForUid
                        if (recipient == null) {
                            finish(CheerDeliveryResult(false, false, "failed", "handle_not_found"))
                            return@resolveRecipientForUid
                        }
                        if (recipient.uid == uid) {
                            finish(CheerDeliveryResult(false, false, "failed", "self_send"))
                            return@resolveRecipientForUid
                        }

                        val canonicalSenderHandle = nickname
                        val messageRef = db.collection(CHEER_MESSAGES).document()
                        val payload = mapOf(
                            "senderUid" to uid,
                            "senderHandle" to canonicalSenderHandle,
                            "recipientUid" to recipient.uid,
                            "recipientHandle" to recipient.handle,
                            "recipientHandleKey" to recipient.handleKey,
                            "message" to cleanMessage,
                            "status" to "pending",
                            "recipientAcknowledged" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        messageRef.set(payload)
                            .addOnSuccessListener {
                                stored.set(true)
                                Log.i(TAG, "Cheer message stored in Firestore: ${messageRef.id}")
                                listener = messageRef.addSnapshotListener { snap, _ ->
                                    if (snap == null || !snap.exists()) return@addSnapshotListener
                                    when (snap.getString("status")) {
                                        "sent" -> finish(CheerDeliveryResult(stored = true, delivered = true, status = "sent"))
                                        "failed" -> finish(
                                            CheerDeliveryResult(
                                                stored = true,
                                                delivered = false,
                                                status = "failed",
                                                failureCode = snap.getString("deliveryError") ?: "delivery_failed"
                                            )
                                        )
                                    }
                                }
                            }
                            .addOnFailureListener { error ->
                                Log.w(TAG, "Cheer write failed", error)
                                finish(CheerDeliveryResult(false, false, "failed", "firestore_write_failed"))
                            }
                    }
                }
            },
            onFailure = { error ->
                Log.w(TAG, "Anonymous Firebase sign-in failed before send", error)
                finish(CheerDeliveryResult(false, false, "failed", "authentication_failed"))
            }
        )
    }

    /**
     * Acknowledges a remote cheer and creates a single reaction in one transaction. The reaction
     * trigger sends the one-shot push without creating another inbox slot.
     */
    fun acknowledgeCheer(
        context: Context,
        messageId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        ensureAuthenticated(
            onSuccess = { uid ->
                val messageRef = db.collection(CHEER_MESSAGES).document(messageId)
                val reactionRef = db.collection(CHEER_REACTIONS).document(messageId)
                db.runTransaction { transaction: com.google.firebase.firestore.Transaction ->
                    val cheerSnapshot = transaction.get(messageRef)
                    if (!cheerSnapshot.exists() || cheerSnapshot.getString("recipientUid") != uid) {
                        throw InvalidCheerRecipientException()
                    }

                    // Acknowledge in-place per firestore.rules (cheer_messages delete is forbidden)
                    transaction.update(
                        messageRef,
                        mapOf(
                            "recipientAcknowledged" to true,
                            "acknowledgedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val senderUid = cheerSnapshot.getString("senderUid").orEmpty()
                    if (senderUid.isNotBlank()) {
                        transaction.set(
                            reactionRef,
                            mapOf(
                                "messageId" to messageId,
                                "fromUid" to uid,
                                "toUid" to senderUid,
                                "reactionCode" to "thanks",
                                "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    true
                }.addOnSuccessListener {
                    onResult(true, null)
                }.addOnFailureListener { error ->
                    Log.w(TAG, "Cheer acknowledgement failed", error)
                    val code = if (error is InvalidCheerRecipientException) {
                        "invalid_recipient"
                    } else {
                        "firestore_write_failed"
                    }
                    onResult(false, code)
                }
            },
            onFailure = { onResult(false, "authentication_failed") }
        )
    }

    fun deleteCheerMessage(context: Context, rawMessageId: String) {
        val cleanId = rawMessageId.removePrefix("firestore_")
        if (cleanId.isBlank()) return
        expireQueuedCheer(context, cleanId, "overflow")
    }

    /** Marks only an expired queued remote cheer as seen; active inbox slots remain untouched. */
    fun expireQueuedCheer(
        context: Context,
        messageId: String,
        disposition: String = "expired",
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val safeDisposition = disposition.takeIf { it == "expired" || it == "overflow" } ?: "expired"
        ensureAuthenticated(
            onSuccess = { uid ->
                db.collection(CHEER_MESSAGES).document(messageId)
                    .update(
                        mapOf(
                            "recipientAcknowledged" to true,
                            "recipientDisposition" to safeDisposition,
                            "acknowledgedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Queued cheer expiry failed for $uid", error)
                        onResult(false, "firestore_write_failed")
                    }
            },
            onFailure = { onResult(false, "authentication_failed") }
        )
    }

    /** Delivers the oldest two-plus-ten remote items so the manager can preserve its existing UX. */
    fun startInboxListener(
        context: Context,
        onMessages: (List<RemoteCheerMessage>) -> Unit
    ) {
        val appContext = context.applicationContext
        ensureAuthenticated(
            onSuccess = { uid ->
                synchronized(this) {
                    if (inboxListenerUid == uid && inboxListener != null) return@synchronized
                    inboxListener?.remove()
                    inboxListenerUid = uid
                    inboxListener = db.collection(CHEER_MESSAGES)
                        .whereEqualTo("recipientUid", uid)
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                Log.w(TAG, "Inbox listener failed", error)
                                return@addSnapshotListener
                            }
                            val messages = snapshot?.documents.orEmpty()
                                .mapNotNull { document ->
                                    val ack = document.getBoolean("recipientAcknowledged") ?: false
                                    if (ack) return@mapNotNull null
                                    val senderHandle = document.getString("senderHandle") ?: return@mapNotNull null
                                    val message = document.getString("message") ?: return@mapNotNull null
                                    RemoteCheerMessage(
                                        id = document.id,
                                        senderHandle = senderHandle,
                                        message = message,
                                        createdAtMillis = document.getTimestamp("createdAt")?.toDate()?.time
                                            ?: System.currentTimeMillis()
                                    )
                                }
                                .sortedBy { it.createdAtMillis }
                                .take(MAX_INBOX_DOCUMENTS)
                            onMessages(messages)
                        }
                }
                startReactionListener(appContext)
            },
            onFailure = { error ->
                Log.w(TAG, "Could not authenticate before inbox listen", error)
            }
        )
    }

    private var reactionListener: ListenerRegistration? = null
    private var reactionListenerUid: String? = null

    fun startReactionListener(context: Context) {
        val appContext = context.applicationContext
        ensureAuthenticated(
            onSuccess = { uid ->
                synchronized(this) {
                    if (reactionListenerUid == uid && reactionListener != null) return@synchronized
                    reactionListener?.remove()
                    reactionListenerUid = uid
                    val seenPrefs = appContext.getSharedPreferences("iris_cheer_reactions_seen", Context.MODE_PRIVATE)
                    reactionListener = db.collection(CHEER_REACTIONS)
                        .whereEqualTo("toUid", uid)
                        .addSnapshotListener { snapshot, error ->
                            if (error != null || snapshot == null) return@addSnapshotListener
                            for (doc in snapshot.documents) {
                                val docId = doc.id
                                if (seenPrefs.getBoolean(docId, false)) continue
                                seenPrefs.edit().putBoolean(docId, true).apply()

                                val fromHandle = doc.getString("fromHandle")?.ifBlank { null }
                                    ?: doc.getString("senderHandle")?.ifBlank { null }
                                    ?: "IrisUser"

                                GlobalCheerManager.init(appContext)
                                val replyText = doc.getString("message")?.ifBlank { null }
                                    ?: GlobalCheerManager.tr(appContext, "cheer_reply_thanks_msg")
                                GlobalCheerManager.showCheerNotification(
                                    context = appContext,
                                    senderMaskedId = fromHandle,
                                    countryFlag = "",
                                    messageText = "\"$replyText\""
                                )
                            }
                        }
                }
            },
            onFailure = { error ->
                Log.w(TAG, "Could not authenticate before reaction listen", error)
            }
        )
    }

    private fun resolveRecipientForUid(
        rawHandle: String,
        onResult: (RegisteredCheerRecipient?) -> Unit
    ) {
        val normalizedHandle = normalizeHandle(rawHandle)
        if (normalizedHandle.isBlank()) {
            onResult(null)
            return
        }

        val key = handleKey(normalizedHandle)
        db.collection(HANDLES).document(key).get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.exists() || snapshot.getString("normalizedHandle") != normalizedHandle) {
                    onResult(null)
                    return@addOnSuccessListener
                }
                val uid = snapshot.getString("uid")
                val handle = snapshot.getString("handle")
                if (uid.isNullOrBlank() || handle.isNullOrBlank()) {
                    onResult(null)
                } else {
                    onResult(RegisteredCheerRecipient(uid, handle, key))
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Recipient lookup failed", error)
                onResult(null)
            }
    }

    private fun ensureAuthenticated(
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val firebaseAuth = runCatching { auth }.getOrElse {
            onFailure(it as? Exception ?: IllegalStateException(it))
            return
        }

        firebaseAuth.currentUser?.uid?.let {
            onSuccess(it)
            return
        }

        val task = synchronized(authLock) {
            firebaseAuth.currentUser?.uid?.let { currentUid ->
                onSuccess(currentUid)
                return
            }
            authenticationTask ?: firebaseAuth.signInAnonymously().also {
                authenticationTask = it
            }
        }

        task.addOnSuccessListener { result ->
            synchronized(authLock) {
                if (authenticationTask === task) authenticationTask = null
            }
            val uid = result.user?.uid
            if (uid.isNullOrBlank()) {
                onFailure(IllegalStateException("Anonymous sign-in returned no UID"))
            } else {
                onSuccess(uid)
            }
        }.addOnFailureListener { error ->
            synchronized(authLock) {
                if (authenticationTask === task) authenticationTask = null
            }
            onFailure(error)
        }
    }

    private fun normalizeHandle(handle: String): String =
        handle.trim().lowercase(Locale.ROOT)

    private fun handleKey(normalizedHandle: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizedHandle.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
    }

    private data class RegisteredCheerRecipient(
        val uid: String,
        val handle: String,
        val handleKey: String
    )

    private fun isHandleAlreadyTaken(error: Throwable): Boolean =
        generateSequence(error) { it.cause }
            .any { it is HandleAlreadyTakenException || it.message?.contains("handle_taken", ignoreCase = true) == true }

    private class HandleAlreadyTakenException : Exception("handle_taken")
    private class InvalidCheerRecipientException : Exception("invalid_recipient")
}
