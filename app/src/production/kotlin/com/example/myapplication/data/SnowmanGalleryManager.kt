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

data class SnowmanCollectionItem(
    val no: Int,
    val themeId: Int,
    val themeTitleKey: String,
    val completedAtStr: String,
    val friendsList: List<String>
)

object SnowmanGalleryManager {

    private const val PREF_NAME = "iris_snowman_gallery_prefs"
    private const val KEY_COLLECTION = "snowman_collection_json"
    private const val KEY_CYCLE_COUNT = "snowman_cycle_count"

    private val _collectionList = MutableStateFlow<List<SnowmanCollectionItem>>(emptyList())
    val collectionList: StateFlow<List<SnowmanCollectionItem>> = _collectionList.asStateFlow()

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
                    list.add(
                        SnowmanCollectionItem(
                            no = obj.getInt("no"),
                            themeId = obj.getInt("themeId"),
                            themeTitleKey = obj.getString("themeTitleKey"),
                            completedAtStr = obj.getString("completedAtStr"),
                            friendsList = friends
                        )
                    )
                }
                _collectionList.value = list
            } catch (e: Exception) {
                // [HOTFIX] JSON 파싱 실패 시 원본 문자열 백업 후 빈 리스트 덮어쓰기 등 동작을 중단(Halt)합니다.
                android.util.Log.e("SnowmanGallery", "Failed to parse snowman collection. Preserving raw data.", e)
                prefs.edit().putString(KEY_COLLECTION + "_raw_corrupted", jsonStr).apply()
                _isDataCorrupted = true
            }
        }
    }

    private var _isDataCorrupted = false

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun getCompletedCycleCount(context: Context): Int {
        return getPrefs(context).getInt(KEY_CYCLE_COUNT, 0)
    }

    fun archiveCurrentSnowman(context: Context, recentFriends: List<String>): SnowmanCollectionItem? {
        if (_isDataCorrupted) {
            android.util.Log.e("SnowmanGallery", "Data is corrupted. Halting archive to prevent data loss.")
            return null
        }
        val prefs = getPrefs(context)
        val currentCycle = prefs.getInt(KEY_CYCLE_COUNT, 0) + 1
        val themeIdx = ((currentCycle - 1) % 6) + 1

        val dateFmt = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
        val friends = recentFriends.take(5).ifEmpty { listOf("제다이#9395", "체리공주#1029", "벚꽃요정#4821") }

        val themeKey = "snowman_theme_0${themeIdx}_title"

        val item = SnowmanCollectionItem(
            no = currentCycle,
            themeId = themeIdx,
            themeTitleKey = themeKey,
            completedAtStr = dateFmt,
            friendsList = friends
        )

        val updatedList = _collectionList.value + item
        _collectionList.value = updatedList

        // Serialize to JSONArray
        val array = JSONArray()
        for (itm in updatedList) {
            val obj = JSONObject().apply {
                put("no", itm.no)
                put("themeId", itm.themeId)
                put("themeTitleKey", itm.themeTitleKey)
                put("completedAtStr", itm.completedAtStr)
                put("friendsList", JSONArray(itm.friendsList))
            }
            array.put(obj)
        }

        prefs.edit()
            .putInt(KEY_CYCLE_COUNT, currentCycle)
            .putString(KEY_COLLECTION, array.toString())
            .apply()

        return item
    }
}
