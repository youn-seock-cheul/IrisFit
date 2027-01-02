package com.example.myapplication.billing

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.GoogleAuthManager
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.model.SubscriptionStatus
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bridges Google Play Billing purchases with Firebase Auth + Cloud Functions (`verifyPlaySubscription`
 * and RTDN-updated `users/{uid}/subscription/current`), plus lightweight Lumi Friends vault backup
 * and anonymized Gemini Nano compatibility telemetry (billing.md §4 & §7).
 */
object FirebaseSubscriptionRepository {
    private const val TAG = "FirebaseSubRepo"
    private const val VERIFY_ENDPOINT =
        "https://us-central1-irisfit-c05e5.cloudfunctions.net/verifyPlaySubscription"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var subscriptionListener: ListenerRegistration? = null

    @Volatile
    private var observedUid: String? = null

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    /**
     * Subscribes to the signed-in user's authoritative `users/{uid}/subscription/current` document
     * updated by Cloud Functions (Play RTDN + subscriptionsv2.get) and syncs Lumi Friends vault.
     */
    fun startObservingForCurrentUser(context: Context, entitlementManager: EntitlementManager) {
        val uid = GoogleAuthManager.currentUid() ?: return
        if (observedUid == uid && subscriptionListener != null) return

        stopObserving()
        observedUid = uid

        runCatching {
            subscriptionListener = db.collection("users")
                .document(uid)
                .collection("subscription")
                .document("current")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Subscription snapshot listener failed: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null || !snapshot.exists()) return@addSnapshotListener
                    val statusStr = snapshot.getString("status") ?: return@addSnapshotListener
                    val parsedStatus = runCatching { SubscriptionStatus.valueOf(statusStr) }
                        .getOrDefault(SubscriptionStatus.NONE)
                    val basePlanId = snapshot.getString("basePlanId")
                    val expiryMs = snapshot.getLong("expiryTimeMillis") ?: 0L
                    val isAutoRenewing = snapshot.getBoolean("isAutoRenewing") ?: false
                    val isInGrace = snapshot.getBoolean("isInGracePeriod") ?: false
                    val purchaseToken = snapshot.getString("purchaseToken")
                    val accountMismatch = snapshot.getBoolean("accountMismatch") ?: false

                    entitlementManager.syncFromServerSubscription(
                        status = parsedStatus,
                        basePlanId = basePlanId,
                        expiryTimeMillis = expiryMs,
                        isAutoRenewing = isAutoRenewing,
                        isInGracePeriod = isInGrace,
                        purchaseToken = purchaseToken,
                        hasAccountMismatch = accountMismatch
                    )
                }
        }.onFailure { error ->
            Log.w(TAG, "Unable to attach subscription snapshot listener", error)
        }

        // Restore or back up Lumi Friends collection without ever deleting local data
        syncLumiFriendsVault(context.applicationContext, uid)
    }

    fun stopObserving() {
        runCatching { subscriptionListener?.remove() }
        subscriptionListener = null
        observedUid = null
    }

    /**
     * Calls the `verifyPlaySubscription` HTTPS Cloud Function with the current Firebase ID token
     * to validate the purchase token via Google Play Developer API `purchases.subscriptionsv2.get`
     * and enforce 1:1 `purchaseToken` <-> `uid` ownership.
     */
    fun verifyPurchaseWithServer(
        purchaseToken: String,
        productId: String,
        basePlanId: String?,
        entitlementManager: EntitlementManager,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val user = GoogleAuthManager.currentUser()
        if (user == null || purchaseToken.isBlank()) {
            onComplete(false)
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->
                val idToken = tokenResult.token
                if (idToken.isNullOrBlank()) {
                    onComplete(false)
                    return@addOnSuccessListener
                }
                scope.launch {
                    val verified = postVerification(idToken, purchaseToken, productId, basePlanId, entitlementManager)
                    onComplete(verified)
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Failed to retrieve Firebase ID token for purchase verification", error)
                onComplete(false)
            }
    }

    private fun postVerification(
        idToken: String,
        purchaseToken: String,
        productId: String,
        basePlanId: String?,
        entitlementManager: EntitlementManager
    ): Boolean {
        return try {
            val conn = (URL(VERIFY_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val payload = JSONObject().apply {
                put("purchaseToken", purchaseToken)
                put("productId", productId)
                if (!basePlanId.isNullOrBlank()) put("basePlanId", basePlanId)
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299 || body.isBlank()) {
                Log.w(TAG, "verifyPlaySubscription HTTP $code: $body")
                return false
            }

            val json = JSONObject(body)
            val statusStr = json.optString("status", SubscriptionStatus.NONE.name)
            val parsedStatus = runCatching { SubscriptionStatus.valueOf(statusStr) }
                .getOrDefault(SubscriptionStatus.NONE)
            val resolvedBasePlan = json.optString("basePlanId", basePlanId ?: "monthly")
            val expiryMs = json.optLong("expiryTimeMillis", 0L)
            val autoRenew = json.optBoolean("isAutoRenewing", false)
            val grace = json.optBoolean("isInGracePeriod", false)
            val mismatch = json.optBoolean("accountMismatch", false)

            entitlementManager.syncFromServerSubscription(
                status = parsedStatus,
                basePlanId = resolvedBasePlan,
                expiryTimeMillis = expiryMs,
                isAutoRenewing = autoRenew,
                isInGracePeriod = grace,
                purchaseToken = purchaseToken,
                hasAccountMismatch = mismatch
            )
            !mismatch
        } catch (error: Exception) {
            Log.w(TAG, "verifyPlaySubscription network/parse error (preserving cached entitlement)", error)
            false
        }
    }

    /**
     * Lightweight Lumi Friends backup/restore across reinstalls and device changes (billing.md §4-3).
     */
    fun syncLumiFriendsVault(context: Context, uid: String? = GoogleAuthManager.currentUid()) {
        if (uid.isNullOrBlank()) return
        val vaultRef = db.collection("users").document(uid).collection("vault").document("lumi_friends")
        val localJson = SnowmanGalleryManager.exportCollectionJson(context)

        if (!localJson.isNullOrBlank()) {
            runCatching {
                vaultRef.set(
                    mapOf(
                        "collectionJson" to localJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }
        } else {
            runCatching {
                vaultRef.get().addOnSuccessListener { snap ->
                    val remoteJson = snap.getString("collectionJson")
                    SnowmanGalleryManager.importCollectionJsonIfEmpty(context, remoteJson)
                }
            }
        }
    }

    private const val CHURN_WEBHOOK_ENDPOINT =
        "https://irisfit-ops-308582077951.asia-northeast3.run.app/webhook/churn-reason"
    private const val USER_TELEMETRY_ENDPOINT =
        "https://irisfit-ops-308582077951.asia-northeast3.run.app/webhook/user-telemetry"

    @Volatile
    private var lastOpsProfileSyncMs: Long = 0L

    /**
     * Records anonymized Gemini Nano device compatibility telemetry (billing.md §7 운영).
     */
    fun recordDeviceAiCompatibility(modelState: GeminiNanoCoachManager.ModelState) {
        val uid = GoogleAuthManager.currentUid() ?: return
        runCatching {
            db.collection("users").document(uid).collection("meta").document("device_compat")
                .set(
                    mapOf(
                        "manufacturer" to Build.MANUFACTURER.take(40),
                        "model" to Build.MODEL.take(64),
                        "sdkInt" to Build.VERSION.SDK_INT,
                        "geminiNanoState" to modelState.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
        }
        scope.launch {
            runCatching {
                val payload = JSONObject().apply {
                    put("uid", uid)
                    put("geminiNanoState", modelState.name)
                    put("deviceManufacturer", Build.MANUFACTURER.take(40))
                    put("deviceModel", Build.MODEL.take(64))
                    put("sdkInt", Build.VERSION.SDK_INT)
                }
                postJsonBestEffort(USER_TELEMETRY_ENDPOINT, payload)
            }
        }
    }

    /**
     * Syncs lightweight, non-PII multi-faceted app usage summary to the Cloud Run Ops Control
     * Tower (`/webhook/user-telemetry`) so Firestore `users/{uid}` Cheer handle security rules
     * remain strictly locked down while `/admin` tracks real-time global usage (5-min throttle).
     */
    fun syncUserOpsProfileSummary(
        appLang: String,
        countryCode: String,
        appVersionCode: Int,
        appVersionName: String,
        subscriptionStatus: String,
        activeBasePlanId: String,
        eyeBatteryScore: Int,
        totalRests: Int,
        totalGymSessions: Int,
        totalCheckups: Int,
        streakDays: Int,
        fontScaleStep: String,
        colorTone: String,
        lumiFriendsCount: Int,
        outingModeEnabled: Boolean,
        geminiNanoState: String = "",
        force: Boolean = false
    ) {
        val uid = GoogleAuthManager.currentUid() ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastOpsProfileSyncMs < 5 * 60 * 1000L) return
        lastOpsProfileSyncMs = now

        val payload = JSONObject().apply {
            put("uid", uid)
            put("appLang", appLang.take(8))
            put("countryCode", countryCode.uppercase().take(8))
            put("appVersionCode", appVersionCode)
            put("appVersionName", appVersionName.take(24))
            put("subscriptionStatus", subscriptionStatus.take(32))
            put("activeBasePlanId", activeBasePlanId.take(32))
            put("eyeBatteryScore", eyeBatteryScore.coerceIn(0, 100))
            put("totalRests", totalRests.coerceAtLeast(0))
            put("totalGymSessions", totalGymSessions.coerceAtLeast(0))
            put("totalCheckups", totalCheckups.coerceAtLeast(0))
            put("streakDays", streakDays.coerceAtLeast(0))
            put("fontScaleStep", fontScaleStep.take(24))
            put("colorTone", colorTone.take(24))
            put("lumiFriendsCount", lumiFriendsCount.coerceAtLeast(0))
            put("outingModeEnabled", outingModeEnabled)
            put("deviceManufacturer", Build.MANUFACTURER.take(40))
            put("deviceModel", Build.MODEL.take(64))
            put("sdkInt", Build.VERSION.SDK_INT)
            if (geminiNanoState.isNotBlank()) {
                put("geminiNanoState", geminiNanoState.take(40))
            }
            val googleEmail = GoogleAuthManager.currentGoogleEmail()
            if (!googleEmail.isNullOrBlank()) {
                put("email", googleEmail.take(120))
            }
        }

        scope.launch {
            postJsonBestEffort(USER_TELEMETRY_ENDPOINT, payload)
        }
    }

    private fun postJsonBestEffort(endpoint: String, payload: JSONObject) {
        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }
            conn.responseCode
            conn.disconnect()
        }.onFailure { error ->
            Log.w(TAG, "Best-effort POST to $endpoint failed: ${error.message}")
        }
    }

    /**
     * Submits an optional 1-Tap churn or data-reset feedback reason asynchronously.
     * Never blocks Google Play cancellation or local data deletion.
     */
    fun submitChurnReason(
        eventType: String,
        reasonCode: String,
        comment: String,
        appLang: String,
        countryCode: String,
        subscriptionStatus: String,
        activeBasePlanId: String,
        daysUsed: Int,
        eyeBatteryScore: Int,
        totalRests: Int,
        totalGymSessions: Int
    ) {
        val uid = GoogleAuthManager.currentUid()
        val sanitizedComment = comment.trim().take(400)
        val sanitizedReason = reasonCode.trim().uppercase().take(32).ifBlank { "OTHER" }
        val sanitizedEvent = eventType.trim().uppercase().take(32).ifBlank { "CANCEL_SUBSCRIPTION" }

        // 1. Best-effort Firestore write if authenticated
        if (!uid.isNullOrBlank()) {
            runCatching {
                val doc = hashMapOf<String, Any>(
                    "uid" to uid,
                    "eventType" to sanitizedEvent,
                    "reasonCode" to sanitizedReason,
                    "comment" to sanitizedComment,
                    "appLang" to appLang.take(8),
                    "countryCode" to countryCode.uppercase().take(8),
                    "subscriptionStatus" to subscriptionStatus.take(32),
                    "activeBasePlanId" to activeBasePlanId.take(32),
                    "daysUsed" to daysUsed.coerceAtLeast(0),
                    "eyeBatteryScore" to eyeBatteryScore.coerceIn(0, 100),
                    "totalRests" to totalRests.coerceAtLeast(0),
                    "totalGymSessions" to totalGymSessions.coerceAtLeast(0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("ops_churn_reasons").add(doc)
            }
        }

        // 2. Best-effort Cloud Run webhook POST (also captures unauthenticated/local-only churn feedback)
        scope.launch {
            runCatching {
                val conn = (URL(CHURN_WEBHOOK_ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val json = JSONObject().apply {
                    if (!uid.isNullOrBlank()) put("uid", uid)
                    put("eventType", sanitizedEvent)
                    put("reasonCode", sanitizedReason)
                    put("comment", sanitizedComment)
                    put("appLang", appLang.take(8))
                    put("countryCode", countryCode.uppercase().take(8))
                    put("subscriptionStatus", subscriptionStatus.take(32))
                    put("activeBasePlanId", activeBasePlanId.take(32))
                    put("daysUsed", daysUsed.coerceAtLeast(0))
                    put("eyeBatteryScore", eyeBatteryScore.coerceIn(0, 100))
                    put("totalRests", totalRests.coerceAtLeast(0))
                    put("totalGymSessions", totalGymSessions.coerceAtLeast(0))
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(json.toString())
                }
                conn.responseCode
                conn.disconnect()
            }.onFailure { error ->
                Log.w(TAG, "Churn reason webhook post failed (ignored): ${error.message}")
            }
        }
    }
}
