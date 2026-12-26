package com.example.myapplication.data

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.myapplication.BuildConfig
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/**
 * Reports runtime/flow errors to Firestore `error_reports/{autoId}` using the 6하 원칙 (5W1H):
 * - 누가 (who): Google email, UID, profile name, device model, OS, app version
 * - 언제 (when): ISO-8601 + KST timestamp
 * - 어디서 (where): Screen/component name
 * - 무엇을 (what): Error title/code/exception
 * - 어떻게 (how): User action / reproduction flow
 * - 왜 (why): Root cause message / stack trace
 *
 * The server-side Cloud Function `sendAdminErrorReportEmail` listens to new documents in
 * `error_reports` and sends a server SMTP email (non-personal mail) to the 3 admin accounts.
 */
object ErrorReportManager {
    private const val TAG = "ErrorReportManager"
    private const val COLLECTION_ERROR_REPORTS = "error_reports"
    private const val DEDUP_WINDOW_MS = 15_000L

    private val recentSignatures = ConcurrentHashMap<String, Long>()
    private val kstFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'KST'")
        .withZone(ZoneId.of("Asia/Seoul"))

    fun reportError(
        context: Context,
        where: String,
        what: String,
        how: String,
        why: String,
        throwable: Throwable? = null
    ) {
        val signature = "$where|$what|${why.take(80)}"
        val nowMs = System.currentTimeMillis()
        val lastMs = recentSignatures[signature] ?: 0L
        if (nowMs - lastMs < DEDUP_WINDOW_MS) return
        recentSignatures[signature] = nowMs

        runCatching {
            val prefs = PreferencesManager(context.applicationContext)
            val email = GoogleAuthManager.currentGoogleEmail().orEmpty().ifBlank { "anonymous" }
            val uid = GoogleAuthManager.currentUid().orEmpty().ifBlank { "unknown_uid" }
            val profileName = prefs.userNickname.trim().ifBlank { "unnamed" }
            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            val androidOs = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            val appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            val nowInstant = Instant.ofEpochMilli(nowMs)

            val stackSummary = throwable?.stackTraceToString()?.take(1500).orEmpty()
            val resolvedWhy = if (stackSummary.isNotBlank()) {
                "$why\n\n[StackTrace]\n$stackSummary".take(2000)
            } else {
                why.take(2000)
            }

            val whoSummary = "이메일: $email / 프로필: $profileName / UID: $uid / 기기: $deviceModel ($androidOs) / 앱: v$appVersion"
            val payload = mapOf(
                "who" to whoSummary.take(500),
                "whenIso" to nowInstant.toString(),
                "whenKst" to kstFormatter.format(nowInstant),
                "where" to where.take(200),
                "what" to what.take(300),
                "how" to how.take(500),
                "why" to resolvedWhy,
                "userEmail" to email.take(160),
                "uid" to uid.take(128),
                "profileName" to profileName.take(32),
                "deviceModel" to deviceModel.take(120),
                "androidSdk" to Build.VERSION.SDK_INT,
                "appVersion" to appVersion.take(64),
                "emailStatus" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )

            FirebaseFirestore.getInstance()
                .collection(COLLECTION_ERROR_REPORTS)
                .add(payload)
                .addOnFailureListener { err ->
                    Log.w(TAG, "Failed to write error_reports document", err)
                }
        }.onFailure { err ->
            Log.w(TAG, "ErrorReportManager failed safely", err)
        }
    }
}
