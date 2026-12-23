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
    }
}
