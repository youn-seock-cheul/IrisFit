package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.session.AppLocalization
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class CareTrend {
    FIRST,
    IMPROVED,
    STEADY,
    NEEDS_REST
}

data class EyeCareSnapshot(
    val rightClarity: String = "",
    val leftClarity: String = "",
    val clarityDetail: String = "",
    val lineStatus: String = "good", // "good" or "care"
    val lineDetail: String = "",
    val gridStatus: String = "good", // "good" or "care"
    val gridDetail: String = "",
    val contrastStatus: String = "good", // "good" or "care"
    val contrastDetail: String = "",
    val colorStatus: String = "good", // "good" or "care"
    val colorDetail: String = "",
    val blinkStatus: String = "skipped", // "good", "care", or "skipped"
    val blinkDetail: String = ""
)

data class EyeCheckRecord(
    val timestampMs: Long,
    val dateLabel: String,
    val type: String, // "clarity_40cm", "comprehensive_6step", or legacy types
    val score: Int,
    val maxScore: Int,
    val note: String = "",
    val snapshot: EyeCareSnapshot? = null
)

/**
 * Local-only persistence for non-medical visual clarity & 6-step eye care self-checks.
 * Powers Lumi Care Memory (pre-checkup briefings, speech-bubble history hints, trend badges, and coach context).
 */
object EyeCheckHistoryStore {
    private const val PREF_NAME = "iris_eye_check_history_v1"
    private const val KEY_RECORDS_JSON = "records_json"
    private const val MAX_RECORDS = 30
    private val ACUITY_REGEX = Regex("""(2\.0|1\.5|1\.0|0\.7|0\.4|0\.2)""")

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
                val snapObj = obj.optJSONObject("snapshot")
                val snapshot = snapObj?.let { s ->
                    EyeCareSnapshot(
                        rightClarity = s.optString("rightClarity", ""),
                        leftClarity = s.optString("leftClarity", ""),
                        clarityDetail = s.optString("clarityDetail", ""),
                        lineStatus = s.optString("lineStatus", "good"),
                        lineDetail = s.optString("lineDetail", ""),
                        gridStatus = s.optString("gridStatus", "good"),
                        gridDetail = s.optString("gridDetail", ""),
                        contrastStatus = s.optString("contrastStatus", "good"),
                        contrastDetail = s.optString("contrastDetail", ""),
                        colorStatus = s.optString("colorStatus", "good"),
                        colorDetail = s.optString("colorDetail", ""),
                        blinkStatus = s.optString("blinkStatus", "skipped"),
                        blinkDetail = s.optString("blinkDetail", "")
                    )
                }
                parsed.add(
                    EyeCheckRecord(
                        timestampMs = obj.optLong("timestampMs", 0L),
                        dateLabel = obj.optString("dateLabel", ""),
                        type = obj.optString("type", "clarity_40cm"),
                        score = obj.optInt("score", 0),
                        maxScore = obj.optInt("maxScore", 7),
                        note = obj.optString("note", ""),
                        snapshot = snapshot
                    )
                )
            }
            _records.value = parsed
        }
    }

    fun recordClarityCheck(
        context: Context,
        score: Int,
        maxScore: Int,
        type: String = "clarity_40cm",
        note: String = ""
    ) {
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

    fun recordComprehensiveCareCheck(
        context: Context,
        snapshot: EyeCareSnapshot,
        note: String = ""
    ): EyeCheckRecord {
        init(context)
        val now = System.currentTimeMillis()
        val label = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(now))
        val rightVal = parseLeadingAcuityValue(snapshot.rightClarity) ?: 0f
        val leftVal = parseLeadingAcuityValue(snapshot.leftClarity) ?: 0f
        var goodCount = 0
        if (rightVal >= 0.7f && leftVal >= 0.7f) goodCount++
        if (snapshot.lineStatus == "good") goodCount++
        if (snapshot.gridStatus == "good") goodCount++
        if (snapshot.contrastStatus == "good") goodCount++
        if (snapshot.colorStatus == "good") goodCount++
        val totalScored = if (snapshot.blinkStatus == "skipped") 5 else 6
        if (snapshot.blinkStatus == "good") goodCount++

        val entry = EyeCheckRecord(
            timestampMs = now,
            dateLabel = label,
            type = "comprehensive_6step",
            score = goodCount.coerceIn(0, totalScored),
            maxScore = totalScored,
            note = note,
            snapshot = snapshot
        )
        val updated = (listOf(entry) + _records.value).take(MAX_RECORDS)
        _records.value = updated
        persist(context, updated)
        return entry
    }

    fun latestComprehensiveRecord(context: Context): EyeCheckRecord? {
        init(context)
        return _records.value.firstOrNull { it.snapshot != null }
    }

    fun previousComprehensiveRecord(context: Context, skipLatest: Boolean): EyeCheckRecord? {
        init(context)
        val snaps = _records.value.filter { it.snapshot != null }
        return if (skipLatest) snaps.getOrNull(1) else snaps.firstOrNull()
    }

    fun parseLeadingAcuityValue(raw: String): Float? {
        return ACUITY_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    }

    fun compareClarityTrend(currRight: String, currLeft: String, prev: EyeCareSnapshot?): CareTrend {
        if (prev == null || prev.rightClarity.isBlank()) return CareTrend.FIRST
        val currR = parseLeadingAcuityValue(currRight) ?: return CareTrend.FIRST
        val currL = parseLeadingAcuityValue(currLeft) ?: currR
        val prevR = parseLeadingAcuityValue(prev.rightClarity) ?: return CareTrend.FIRST
        val prevL = parseLeadingAcuityValue(prev.leftClarity) ?: prevR
        val currAvg = (currR + currL) / 2f
        val prevAvg = (prevR + prevL) / 2f
        val delta = currAvg - prevAvg
        return when {
            delta >= 0.15f -> CareTrend.IMPROVED
            delta <= -0.15f -> CareTrend.NEEDS_REST
            currAvg < 0.7f -> CareTrend.NEEDS_REST
            else -> CareTrend.STEADY
        }
    }

    fun compareStatusTrend(currStatus: String, prevStatus: String?): CareTrend {
        if (currStatus == "skipped" || currStatus.isBlank()) return CareTrend.STEADY
        if (prevStatus.isNullOrBlank() || prevStatus == "skipped") return CareTrend.FIRST
        return when {
            prevStatus == "care" && currStatus == "good" -> CareTrend.IMPROVED
            prevStatus == "good" && currStatus == "care" -> CareTrend.NEEDS_REST
            currStatus == "care" -> CareTrend.NEEDS_REST
            else -> CareTrend.STEADY
        }
    }

    fun stepPreviousHint(stepIndex: Int, prevRecord: EyeCheckRecord?, tr: (String) -> String): String {
        val snap = prevRecord?.snapshot ?: return tr("care_prev_none")
        val detail = when (stepIndex) {
            0 -> snap.clarityDetail.ifBlank { "${snap.rightClarity} / ${snap.leftClarity}" }
            1 -> snap.lineDetail.ifBlank { statusShort(snap.lineStatus, tr) }
            2 -> snap.gridDetail.ifBlank { statusShort(snap.gridStatus, tr) }
            3 -> snap.contrastDetail.ifBlank { statusShort(snap.contrastStatus, tr) }
            4 -> snap.colorDetail.ifBlank { statusShort(snap.colorStatus, tr) }
            else -> snap.blinkDetail.ifBlank { statusShort(snap.blinkStatus, tr) }
        }
        return tr("care_prev_fmt").format(prevRecord.dateLabel, detail)
    }

    private fun statusShort(status: String, tr: (String) -> String): String = when (status) {
        "care" -> tr("care_status_care_short")
        "skipped" -> tr("care_trend_skipped")
        else -> tr("care_status_good_short")
    }

    fun buildPreExamLumiBriefing(latestRecord: EyeCheckRecord?, tr: (String) -> String): String {
        val snap = latestRecord?.snapshot ?: return tr("care_lumi_intro_first")
        val r = parseLeadingAcuityValue(snap.rightClarity) ?: 1.0f
        val l = parseLeadingAcuityValue(snap.leftClarity) ?: 1.0f
        val focusLabels = mutableListOf<String>()
        if (r < 1.0f || l < 1.0f) focusLabels.add(tr("care_step1_short"))
        if (snap.lineStatus == "care") focusLabels.add(tr("care_step2_short"))
        if (snap.gridStatus == "care") focusLabels.add(tr("care_step3_short"))
        if (snap.contrastStatus == "care") focusLabels.add(tr("care_step4_short"))
        if (snap.colorStatus == "care") focusLabels.add(tr("care_step5_short"))
        if (snap.blinkStatus == "care") focusLabels.add(tr("care_step6_short"))

        return if (focusLabels.isNotEmpty()) {
            tr("care_lumi_intro_care_fmt").format(latestRecord.dateLabel, focusLabels.take(2).joinToString(" · "))
        } else {
            val pair = "${snap.rightClarity.ifBlank { "1.0" }}/${snap.leftClarity.ifBlank { "1.0" }}"
            tr("care_lumi_intro_good_fmt").format(latestRecord.dateLabel, pair)
        }
    }

    fun buildLumiCoachContextLine(context: Context, lang: String): String {
        init(context)
        val rec = _records.value.firstOrNull { it.snapshot != null } ?: return ""
        val s = rec.snapshot ?: return ""
        val careCount = listOf(s.lineStatus, s.gridStatus, s.contrastStatus, s.colorStatus, s.blinkStatus)
            .count { it == "care" }
        val clarityPair = "${s.rightClarity.ifBlank { "-" }}/${s.leftClarity.ifBlank { "-" }}"
        return AppLocalization.get(lang, "care_coach_memory_fmt")
            .format(rec.dateLabel, clarityPair, careCount)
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
                    item.snapshot?.let { s ->
                        put(
                            "snapshot",
                            JSONObject().apply {
                                put("rightClarity", s.rightClarity)
                                put("leftClarity", s.leftClarity)
                                put("clarityDetail", s.clarityDetail)
                                put("lineStatus", s.lineStatus)
                                put("lineDetail", s.lineDetail)
                                put("gridStatus", s.gridStatus)
                                put("gridDetail", s.gridDetail)
                                put("contrastStatus", s.contrastStatus)
                                put("contrastDetail", s.contrastDetail)
                                put("colorStatus", s.colorStatus)
                                put("colorDetail", s.colorDetail)
                                put("blinkStatus", s.blinkStatus)
                                put("blinkDetail", s.blinkDetail)
                            }
                        )
                    }
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS_JSON, arr.toString())
            .apply()
    }
}
