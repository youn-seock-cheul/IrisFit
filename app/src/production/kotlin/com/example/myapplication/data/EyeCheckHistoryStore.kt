package com.example.myapplication.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class EyeCheckRecord(
    val timestampMs: Long,
    val dateLabel: String,
    val type: String, // "clarity_40cm" or "self_exam"
    val score: Int,
    val maxScore: Int,
    val note: String = ""
)

/**
 * Local-only persistence for non-medical visual clarity self-checks (40cm clarity check & EyeExamScreen).
 */
object EyeCheckHistoryStore {
    private const val PREF_NAME = "iris_eye_check_history_v1"
    private const val KEY_RECORDS_JSON = "records_json"
    private const val MAX_RECORDS = 30

    private val _records = MutableStateFlow<List<EyeCheckRecord>>(emptyList())
    val records: StateFlow<List<EyeCheckRecord>> = _records.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECORDS_JSON, null)
        if (raw.isNullOrBlank()) {
            _records.value = emptyList()
            return
        }
        runCatching {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<EyeCheckRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                parsed.add(
                    EyeCheckRecord(
                        timestampMs = obj.optLong("timestampMs", 0L),
                        dateLabel = obj.optString("dateLabel", ""),
                        type = obj.optString("type", "clarity_40cm"),
                        score = obj.optInt("score", 0),
                        maxScore = obj.optInt("maxScore", 7),
                        note = obj.optString("note", "")
                    )
                )
            }
            _records.value = parsed
        }
    }

    fun recordClarityCheck(context: Context, score: Int, maxScore: Int, type: String = "clarity_40cm", note: String = "") {
        init(context)
        val now = System.currentTimeMillis()
        val label = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(now))
        val entry = EyeCheckRecord(
            timestampMs = now,
            dateLabel = label,
            type = type,
            score = score.coerceIn(0, maxScore),
            maxScore = maxScore.coerceAtLeast(1),
            note = note
        )
        val updated = (listOf(entry) + _records.value).take(MAX_RECORDS)
        _records.value = updated
        persist(context, updated)
    }

    fun clearAll(context: Context) {
        _records.value = emptyList()
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    private fun persist(context: Context, items: List<EyeCheckRecord>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("timestampMs", item.timestampMs)
                    put("dateLabel", item.dateLabel)
                    put("type", item.type)
                    put("score", item.score)
                    put("maxScore", item.maxScore)
                    put("note", item.note)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS_JSON, arr.toString())
            .apply()
    }
}
