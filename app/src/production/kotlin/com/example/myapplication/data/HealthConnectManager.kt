package com.example.myapplication.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.myapplication.session.HealthBatterySignals
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object HealthConnectManager {
    private const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

    private val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)

    val requiredPermissions = setOf(
        sleepPermission,
        stepsPermission
    )

    fun sdkStatus(context: Context): Int {
        val systemStatus = try {
            HealthConnectClient.getSdkStatus(context)
        } catch (_: Exception) {
            HealthConnectClient.SDK_UNAVAILABLE
        }
        return if (systemStatus == HealthConnectClient.SDK_AVAILABLE) {
            systemStatus
        } else {
            HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)
        }
    }

    fun isAvailable(context: Context): Boolean =
        sdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    fun permissionRequestContract() =
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()

    fun hasAnyPermission(granted: Set<String>): Boolean =
        granted.contains(sleepPermission) || granted.contains(stepsPermission)

    fun hasAllPermissions(granted: Set<String>): Boolean =
        hasAnyPermission(granted)

    fun hasSleepPermission(granted: Set<String>): Boolean =
        granted.contains(sleepPermission)

    fun hasStepsPermission(granted: Set<String>): Boolean =
        granted.contains(stepsPermission)

    suspend fun grantedPermissions(context: Context): Set<String> =
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()

    fun openHealthConnectSettings(context: Context) {
        try {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(appDetails)
            } catch (_: Exception) {}
        }
    }

    /**
     * Merges overlapping [startMs, endMs] intervals so multi-source sleep records
     * (e.g., Galaxy Watch + Samsung Health / Google Fit) are never double-counted.
     */
    internal fun mergeIntervalsMillis(intervals: List<Pair<Long, Long>>): Long {
        val valid = intervals
            .filter { it.second > it.first }
            .sortedBy { it.first }
        if (valid.isEmpty()) return 0L

        var total = 0L
        var curStart = valid[0].first
        var curEnd = valid[0].second
        for (i in 1 until valid.size) {
            val (s, e) = valid[i]
            if (s <= curEnd) {
                curEnd = maxOf(curEnd, e)
            } else {
                total += (curEnd - curStart)
                curStart = s
                curEnd = e
            }
        }
        total += (curEnd - curStart)
        return total
    }

    suspend fun readDailySignals(context: Context): HealthBatterySignals {
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()

        var anyReadAttempted = false
        var lastError: Exception? = null

        val sleepRecords = if (hasSleepPermission(granted)) {
            anyReadAttempted = true
            try {
                val allRecent = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(48)), now)
                    )
                ).records.filter { it.endTime <= now }

                val todayWakeRecords = allRecent.filter {
                    it.endTime >= todayStart.minus(Duration.ofHours(6))
                }
                if (todayWakeRecords.isNotEmpty()) {
                    todayWakeRecords
                } else {
                    val lastNightCutoff = now.minus(Duration.ofHours(36))
                    val latestEnd = allRecent
                        .filter { it.endTime >= lastNightCutoff }
                        .maxOfOrNull { it.endTime }
                    if (latestEnd != null) {
                        val clusterStart = latestEnd.minus(Duration.ofHours(8))
                        allRecent.filter { it.endTime in clusterStart..latestEnd }
                    } else {
                        emptyList()
                    }
                }
            } catch (e: Exception) {
                lastError = e
                emptyList()
            }
        } else {
            emptyList()
        }

        // Merge overlapping intervals across all sleep records to prevent multi-source double-counting
        val sleepMinutes = if (sleepRecords.isNotEmpty()) {
            val sleepIntervals = mutableListOf<Pair<Long, Long>>()
            sleepRecords.forEach { record ->
                val nonAwakeStages = record.stages.filter { it.stage != SleepSessionRecord.STAGE_TYPE_AWAKE }
                if (nonAwakeStages.isNotEmpty()) {
                    nonAwakeStages.forEach { stage ->
                        sleepIntervals.add(stage.startTime.toEpochMilli() to stage.endTime.toEpochMilli())
                    }
                } else {
                    sleepIntervals.add(record.startTime.toEpochMilli() to record.endTime.toEpochMilli())
                }
            }
            val mergedMins = (mergeIntervalsMillis(sleepIntervals) / 60_000L).toInt().coerceIn(0, 1440)
            if (mergedMins > 0) mergedMins else null
        } else null

        val deepRatio = if (sleepRecords.isNotEmpty()) {
            val nonAwakeIntervals = mutableListOf<Pair<Long, Long>>()
            val deepIntervals = mutableListOf<Pair<Long, Long>>()
            sleepRecords.forEach { record ->
                record.stages.forEach { st ->
                    if (st.stage != SleepSessionRecord.STAGE_TYPE_AWAKE) {
                        nonAwakeIntervals.add(st.startTime.toEpochMilli() to st.endTime.toEpochMilli())
                    }
                    if (st.stage == SleepSessionRecord.STAGE_TYPE_DEEP) {
                        deepIntervals.add(st.startTime.toEpochMilli() to st.endTime.toEpochMilli())
                    }
                }
            }
            val totalStageMs = mergeIntervalsMillis(nonAwakeIntervals)
            val deepStageMs = mergeIntervalsMillis(deepIntervals)
            if (totalStageMs > 0L) (deepStageMs.toFloat() / totalStageMs).coerceIn(0f, 1f) else null
        } else null

        val steps = if (hasStepsPermission(granted)) {
            anyReadAttempted = true
            try {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(todayStart, now)
                    )
                )[StepsRecord.COUNT_TOTAL] ?: 0L
            } catch (e: Exception) {
                lastError = e
                0L
            }
        } else {
            0L
        }

        // Propagate failure cleanly if all permitted Health Connect reads threw exceptions
        if (anyReadAttempted && sleepMinutes == null && steps == 0L && lastError != null) {
            throw lastError
        }

        return HealthBatterySignals(
            sleepMinutes = sleepMinutes,
            deepSleepRatio = deepRatio,
            steps = steps,
            outdoorActivityMinutes = 0,
            heartRateBpm = null
        )
    }
}
