package com.example.myapplication.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

data class RemoteAnnouncement(
    val id: String,
    val style: String, // "BANNER" | "MODAL"
    val title: String,
    val body: String,
    val ctaUrl: String = "",
    val ctaLabel: String = ""
)

data class RemoteAppConfig(
    val version: Int = 1,
    val minVersionCode: Int = 0,
    val recommendedVersionCode: Int = 0,
    val playStoreUrl: String = "https://play.google.com/store/apps/details?id=com.example.myapplication",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val enableLumiCloudChat: Boolean = true,
    val enableGlobalCheer: Boolean = true,
    val enableOutingMode: Boolean = true,
    val enableChurnSurvey: Boolean = true,
    val dailyCloudAiLimit: Int = 30,
    val announcements: List<RemoteAnnouncement> = emptyList(),
    val compPassActive: Boolean = false,
    val compPassExpiresAtMillis: Long = 0L,
    val compPassReason: String = ""
)

/**
 * Fail-Open remote app control & configuration client.
 * - Loads cached JSON from SharedPreferences immediately so offline launches never block.
 * - Refreshes asynchronously from Cloud Run `/api/app/config` (throttled to every 3 minutes).
 * - Tracks per-device daily Cloud AI quota locally to protect Gemini API budget.
 */
object RemoteAppConfigManager {
    private const val TAG = "RemoteAppConfig"
    private const val PREF_NAME = "iris_remote_app_config_v1"
    private const val KEY_CACHED_JSON = "cached_json"
    private const val KEY_DISMISSED_IDS = "dismissed_announcement_ids"
    private const val KEY_AI_QUOTA_DATE = "cloud_ai_quota_date"
    private const val KEY_AI_QUOTA_COUNT = "cloud_ai_quota_count"
    private const val CONFIG_ENDPOINT = "https://irisfit-ops-308582077951.asia-northeast3.run.app/api/app/config"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var lastFetchMs: Long = 0L

    private val _config = MutableStateFlow(RemoteAppConfig())
    val config: StateFlow<RemoteAppConfig> = _config.asStateFlow()

    private val _dismissedIds = MutableStateFlow<Set<String>>(emptySet())
    val dismissedIds: StateFlow<Set<String>> = _dismissedIds.asStateFlow()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_CACHED_JSON, null)
        if (!cached.isNullOrBlank()) {
            runCatching { parseConfig(cached) }.getOrNull()?.let { _config.value = it }
        }
        val dismissed = prefs.getStringSet(KEY_DISMISSED_IDS, emptySet()).orEmpty()
        _dismissedIds.value = dismissed.toSet()
    }

    fun refreshAsync(
        context: Context,
        lang: String,
        versionCode: Int,
        planStatus: String,
        uid: String? = null,
        email: String? = null,
        force: Boolean = false,
        onApplied: ((RemoteAppConfig) -> Unit)? = null
    ) {
        if (appContext == null) init(context)
        val now = System.currentTimeMillis()
        if (!force && now - lastFetchMs < 3 * 60 * 1000L) {
            onApplied?.invoke(_config.value)
            return
        }
        lastFetchMs = now

        scope.launch {
            runCatching {
                val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
                val sb = StringBuilder(CONFIG_ENDPOINT)
                    .append("?lang=").append(enc(lang.take(8)))
                    .append("&versionCode=").append(versionCode)
                    .append("&planStatus=").append(enc(planStatus.take(32)))
                if (!uid.isNullOrBlank()) sb.append("&uid=").append(enc(uid.take(80)))
                if (!email.isNullOrBlank()) sb.append("&email=").append(enc(email.trim().lowercase().take(120)))

                val conn = (URL(sb.toString()).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4_500
                    readTimeout = 6_000
                }
                val code = conn.responseCode
                val body = if (code in 200..299) {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else ""
                conn.disconnect()

                if (body.isNotBlank()) {
                    val parsed = parseConfig(body)
                    _config.value = parsed
                    appContext?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                        ?.edit()
                        ?.putString(KEY_CACHED_JSON, body)
                        ?.apply()
                    onApplied?.invoke(parsed)
                }
            }.onFailure { err ->
                Log.w(TAG, "Remote config fetch skipped (fail-open): ${err.message}")
            }
        }
    }

    /**
     * Checks both the remote Cloud AI kill switch and daily per-device quota.
     * Returns true and increments today's counter if allowed; otherwise returns false
     * so GeminiNanoCoachManager falls back seamlessly to on-device/smart local coach.
     */
    fun canUseCloudAiAndRecord(): Boolean {
        val cfg = _config.value
        if (!cfg.enableLumiCloudChat) return false
        val limit = cfg.dailyCloudAiLimit
        if (limit <= 0) return true

        val ctx = appContext ?: return true
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_AI_QUOTA_DATE, "")
        val currentCount = if (savedDate == today) prefs.getInt(KEY_AI_QUOTA_COUNT, 0) else 0
        if (currentCount >= limit) return false

        prefs.edit()
            .putString(KEY_AI_QUOTA_DATE, today)
            .putInt(KEY_AI_QUOTA_COUNT, currentCount + 1)
            .apply()
        return true
    }

    fun dismissAnnouncement(context: Context, announcementId: String) {
        val ctx = context.applicationContext
        val next = _dismissedIds.value + announcementId
        _dismissedIds.value = next
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_DISMISSED_IDS, next)
            .apply()
    }

    private fun parseConfig(rawJson: String): RemoteAppConfig {
        val root = JSONObject(rawJson)
        val ks = root.optJSONObject("killSwitches")
        val comp = root.optJSONObject("compPass")
        val annArr = root.optJSONArray("announcements") ?: JSONArray()
        val anns = mutableListOf<RemoteAnnouncement>()
        for (i in 0 until annArr.length()) {
            val a = annArr.optJSONObject(i) ?: continue
            val id = a.optString("id", "").trim()
            if (id.isBlank()) continue
            anns.add(
                RemoteAnnouncement(
                    id = id,
                    style = a.optString("style", "BANNER").uppercase(),
                    title = a.optString("title", ""),
                    body = a.optString("body", ""),
                    ctaUrl = a.optString("ctaUrl", ""),
                    ctaLabel = a.optString("ctaLabel", "")
                )
            )
        }
        return RemoteAppConfig(
            version = root.optInt("version", 1),
            minVersionCode = root.optInt("minVersionCode", 0),
            recommendedVersionCode = root.optInt("recommendedVersionCode", 0),
            playStoreUrl = root.optString("playStoreUrl", "https://play.google.com/store/apps/details?id=com.example.myapplication"),
            maintenanceMode = root.optBoolean("maintenanceMode", false),
            maintenanceMessage = root.optString("maintenanceMessage", ""),
            enableLumiCloudChat = ks?.optBoolean("enableLumiCloudChat", true) ?: true,
            enableGlobalCheer = ks?.optBoolean("enableGlobalCheer", true) ?: true,
            enableOutingMode = ks?.optBoolean("enableOutingMode", true) ?: true,
            enableChurnSurvey = ks?.optBoolean("enableChurnSurvey", true) ?: true,
            dailyCloudAiLimit = root.optInt("dailyCloudAiLimit", 30),
            announcements = anns,
            compPassActive = comp?.optBoolean("active", false) ?: false,
            compPassExpiresAtMillis = comp?.optLong("expiresAtMillis", 0L) ?: 0L,
            compPassReason = comp?.optString("reason", "") ?: ""
        )
    }
}
