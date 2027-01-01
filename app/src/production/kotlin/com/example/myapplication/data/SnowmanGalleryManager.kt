package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class SnowmanCollectionItem(
    val no: Int,
    val themeId: Int,
    val themeTitleKey: String,
    val completedAtStr: String,
    val friendsList: List<String>,
    val starLevel: Int = 1
)

data class SnowmanArchiveResult(
    val item: SnowmanCollectionItem,
    val isStarUpgrade: Boolean
)

object SnowmanGalleryManager {

    const val TOTAL_ZODIAC_THEMES = 12
    const val MAX_STAR_LEVEL = 3
    const val GRACE_FREEZE_DAYS = 7
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private const val PREF_NAME = "iris_snowman_gallery_prefs"
    private const val KEY_COLLECTION = "snowman_collection_json"
    private const val KEY_CYCLE_COUNT = "snowman_cycle_count"
    private const val KEY_PENDING_THEME_ID = "snowman_pending_blindbox_theme_id"
    private const val KEY_FROZEN_SINCE_MS = "snowman_pro_frozen_since_ms"

    private val _collectionList = MutableStateFlow<List<SnowmanCollectionItem>>(emptyList())
    val collectionList: StateFlow<List<SnowmanCollectionItem>> = _collectionList.asStateFlow()

    private val _isCollectionFrozen = MutableStateFlow(false)
    val isCollectionFrozen: StateFlow<Boolean> = _isCollectionFrozen.asStateFlow()

    private val _freezeDaysRemaining = MutableStateFlow(0)
    val freezeDaysRemaining: StateFlow<Int> = _freezeDaysRemaining.asStateFlow()

    private var _isDataCorrupted = false

    fun normalizeThemeId(themeId: Int): Int {
        val zeroBased = ((themeId - 1) % TOTAL_ZODIAC_THEMES + TOTAL_ZODIAC_THEMES) % TOTAL_ZODIAC_THEMES
        return zeroBased + 1
    }

    fun themeTitleKeyFor(themeId: Int): String {
        val normalized = normalizeThemeId(themeId)
        return String.format(Locale.US, "snowman_theme_%02d_title", normalized)
    }

    fun init(context: Context) {
        val prefs = getPrefs(context)
        val jsonStr = prefs.getString(KEY_COLLECTION, null)
        if (!jsonStr.isNullOrBlank()) {
            try {
                val array = JSONArray(jsonStr)
                val list = mutableListOf<SnowmanCollectionItem>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val friendsArray = obj.optJSONArray("friendsList")
                    val friends = mutableListOf<String>()
                    if (friendsArray != null) {
                        for (j in 0 until friendsArray.length()) {
                            friends.add(friendsArray.getString(j))
                        }
                    }
                    val safeThemeId = normalizeThemeId(obj.getInt("themeId"))
                    list.add(
                        SnowmanCollectionItem(
                            no = obj.getInt("no"),
                            themeId = safeThemeId,
                            themeTitleKey = themeTitleKeyFor(safeThemeId),
                            completedAtStr = obj.getString("completedAtStr"),
                            friendsList = friends,
                            starLevel = obj.optInt("starLevel", 1).coerceIn(1, MAX_STAR_LEVEL)
                        )
                    )
                }
                _collectionList.value = list
            } catch (e: Exception) {
                android.util.Log.e("SnowmanGallery", "Failed to parse snowman collection. Preserving raw data.", e)
                prefs.edit().putString(KEY_COLLECTION + "_raw_corrupted", jsonStr).apply()
                _isDataCorrupted = true
            }
        }
        refreshFreezeState(prefs)
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    private fun refreshFreezeState(prefs: SharedPreferences) {
        val frozenSince = prefs.getLong(KEY_FROZEN_SINCE_MS, 0L)
        if (frozenSince <= 0L || _collectionList.value.isEmpty()) {
            _isCollectionFrozen.value = false
            _freezeDaysRemaining.value = 0
            return
        }
        val elapsedDays = ((System.currentTimeMillis() - frozenSince).coerceAtLeast(0L) / DAY_MS).toInt()
        val remaining = (GRACE_FREEZE_DAYS - elapsedDays).coerceAtLeast(0)
        _isCollectionFrozen.value = remaining > 0
        _freezeDaysRemaining.value = remaining
    }

    fun getCompletedCycleCount(context: Context): Int {
        return getPrefs(context).getInt(KEY_CYCLE_COUNT, 0)
    }

    /**
     * Blind-Box Random Draw (No-Duplicate Priority for first 12 Zodiacs):
     * - While any of the 12 Zodiacs are uncollected, randomly picks from uncollected themes.
     * - Once all 12 are collected, randomly picks an existing Zodiac (preferring starLevel < 3) for ★ upgrade.
     * - Persisted per cycle so restarting the app preserves the mystery seed until unboxed at Stage 5.
     */
    fun getOrRollPendingThemeId(context: Context): Int {
        val prefs = getPrefs(context)
        val existing = prefs.getInt(KEY_PENDING_THEME_ID, 0)
        if (existing in 1..TOTAL_ZODIAC_THEMES) {
            return existing
        }
        val ownedMap = _collectionList.value.associateBy { normalizeThemeId(it.themeId) }
        val uncollected = (1..TOTAL_ZODIAC_THEMES).filter { it !in ownedMap.keys }
        val rolled = when {
            uncollected.isNotEmpty() -> uncollected[Random.nextInt(uncollected.size)]
            else -> {
                val upgradable = (1..TOTAL_ZODIAC_THEMES).filter {
                    (ownedMap[it]?.starLevel ?: 1) < MAX_STAR_LEVEL
                }
                val pool = upgradable.ifEmpty { (1..TOTAL_ZODIAC_THEMES).toList() }
                pool[Random.nextInt(pool.size)]
            }
        }
        prefs.edit().putInt(KEY_PENDING_THEME_ID, rolled).apply()
        return rolled
    }

    fun archiveCurrentSnowman(context: Context, recentFriends: List<String>): SnowmanCollectionItem? {
        return archiveBlindBoxSnowman(context, recentFriends)?.item
    }

    fun archiveBlindBoxSnowman(context: Context, recentFriends: List<String>): SnowmanArchiveResult? {
        if (_isDataCorrupted) {
            android.util.Log.e("SnowmanGallery", "Data is corrupted. Halting archive to prevent data loss.")
            return null
        }
        val prefs = getPrefs(context)
        val currentCycle = prefs.getInt(KEY_CYCLE_COUNT, 0) + 1
        val themeIdx = getOrRollPendingThemeId(context)

        val dateFmt = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
        val friends = recentFriends.take(5)
        val themeKey = themeTitleKeyFor(themeIdx)

        val currentList = _collectionList.value
        val existingIdx = currentList.indexOfFirst { normalizeThemeId(it.themeId) == themeIdx }

        val resultItem: SnowmanCollectionItem
        val isUpgrade: Boolean
        val updatedList: List<SnowmanCollectionItem>

        if (existingIdx >= 0) {
            val prev = currentList[existingIdx]
            resultItem = prev.copy(
                completedAtStr = dateFmt,
                friendsList = friends.ifEmpty { prev.friendsList },
                starLevel = (prev.starLevel + 1).coerceAtMost(MAX_STAR_LEVEL)
            )
            isUpgrade = true
            updatedList = currentList.toMutableList().apply { set(existingIdx, resultItem) }
        } else {
            resultItem = SnowmanCollectionItem(
                no = currentCycle,
                themeId = themeIdx,
                themeTitleKey = themeKey,
                completedAtStr = dateFmt,
                friendsList = friends,
                starLevel = 1
            )
            isUpgrade = false
            updatedList = currentList + resultItem
        }

        _collectionList.value = updatedList
        persistCollection(prefs, currentCycle, updatedList)
        // Clear pending blind-box seed so the next cycle rolls a fresh mystery Zodiac
        prefs.edit().remove(KEY_PENDING_THEME_ID).apply()

        return SnowmanArchiveResult(item = resultItem, isStarUpgrade = isUpgrade)
    }

    private fun persistCollection(
        prefs: SharedPreferences,
        cycleCount: Int,
        list: List<SnowmanCollectionItem>
    ) {
        val array = JSONArray()
        for (itm in list) {
            val obj = JSONObject().apply {
                put("no", itm.no)
                put("themeId", itm.themeId)
                put("themeTitleKey", itm.themeTitleKey)
                put("completedAtStr", itm.completedAtStr)
                put("friendsList", JSONArray(itm.friendsList))
                put("starLevel", itm.starLevel)
            }
            array.put(obj)
        }
        prefs.edit()
            .putInt(KEY_CYCLE_COUNT, cycleCount)
            .putString(KEY_COLLECTION, array.toString())
            .apply()
    }

    /**
     * Clears the saved 3D collection and resets grace-freeze / blind-box state.
     */
    fun clearCollection(context: Context) {
        _collectionList.value = emptyList()
        _isCollectionFrozen.value = false
        _freezeDaysRemaining.value = 0
        getPrefs(context).edit()
            .remove(KEY_COLLECTION)
            .remove(KEY_FROZEN_SINCE_MS)
            .remove(KEY_PENDING_THEME_ID)
            .apply()
    }

    /**
     * Lumi Friends collection preservation policy (billing.md §2-3 & §4):
     * - Subscription cancellation or expiration NEVER deletes locally stored Lumi Friends.
     * - Expired users keep all collected data intact in local storage and regain immediate access
     *   upon resubscribing.
     * - The optional Firestore cloud vault (`users/{uid}/vault/lumi_friends`) is retained for
     *   1 year (365 days) after entitlement ends via the server-written `vaultExpireAt` field
     *   (Firestore TTL policy). Resubscribing clears `vaultExpireAt`; local data is never touched.
     */
    fun enforceProCollectionPolicy(context: Context, isPro: Boolean) {
        val prefs = getPrefs(context)
        if (prefs.getLong(KEY_FROZEN_SINCE_MS, 0L) != 0L) {
            prefs.edit().remove(KEY_FROZEN_SINCE_MS).apply()
        }
        _isCollectionFrozen.value = !isPro && _collectionList.value.isNotEmpty()
        _freezeDaysRemaining.value = 0
    }

    /** Exports saved Lumi Friends JSON for lightweight cross-device Firestore vault backup. */
    fun exportCollectionJson(context: Context): String? {
        return getPrefs(context).getString(KEY_COLLECTION, null)?.takeIf { it.isNotBlank() && it != "[]" }
    }

    /** Restores Lumi Friends JSON from Firestore vault when local storage is empty (e.g., reinstall). */
    fun importCollectionJsonIfEmpty(context: Context, rawJson: String?) {
        if (rawJson.isNullOrBlank() || rawJson == "[]") return
        if (_collectionList.value.isNotEmpty()) return
        runCatching {
            val arr = JSONArray(rawJson)
            if (arr.length() > 0) {
                getPrefs(context).edit().putString(KEY_COLLECTION, rawJson).apply()
                init(context)
            }
        }
    }
}
