package com.example.myapplication.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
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

    val requiredPermissions = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class)
    )

    fun sdkStatus(context: Context): Int =
        HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)

    fun isAvailable(context: Context): Boolean =
        sdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    fun permissionRequestContract() =
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()

    fun hasAllPermissions(granted: Set<String>): Boolean =
        granted.containsAll(requiredPermissions)

    suspend fun grantedPermissions(context: Context): Set<String> =
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()

    suspend fun readDailySignals(context: Context): HealthBatterySignals {
        val client = HealthConnectClient.getOrCreate(context)
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val sleepStart = todayStart.minus(Duration.ofHours(24))

        // [수면] 어제 자정 이후 시작하여 오늘 종료된 모든 수면 세션 합산
        val sleepRecords = try {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepStart, now)
                )
            ).records.filter { it.endTime >= todayStart.minus(Duration.ofHours(12)) && it.endTime <= now }
        } catch (_: Exception) {
            emptyList()
        }

        val sleepMinutes = if (sleepRecords.isNotEmpty()) {
            val totalMins = sleepRecords.sumOf { record ->
                val stagedSleepMs = record.stages
                    .filter { stage -> stage.stage != SleepSessionRecord.STAGE_TYPE_AWAKE }
                    .sumOf { stage -> Duration.between(stage.startTime, stage.endTime).toMillis().coerceAtLeast(0L) }
                val totalSleepMs = stagedSleepMs.takeIf { duration -> duration > 0L }
                    ?: Duration.between(record.startTime, record.endTime).toMillis()
                (totalSleepMs / 60_000L).toInt().coerceAtLeast(0)
            }
            if (totalMins > 0) totalMins else null
        } else null

        val deepRatio = if (sleepRecords.isNotEmpty()) {
            var totalStageMs = 0L
            var deepStageMs = 0L
            sleepRecords.forEach { record ->
                totalStageMs += record.stages
                    .filter { it.stage != SleepSessionRecord.STAGE_TYPE_AWAKE }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMillis().coerceAtLeast(0L) }
                deepStageMs += record.stages
                    .filter { it.stage == SleepSessionRecord.STAGE_TYPE_DEEP }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMillis().coerceAtLeast(0L) }
            }
            if (totalStageMs > 0L) (deepStageMs.toFloat() / totalStageMs).coerceIn(0f, 1f) else null
        } else null

        val steps = try {
            client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(todayStart, now)
                )
            )[StepsRecord.COUNT_TOTAL] ?: 0L
        } catch (_: Exception) {
            0L
        }

        val outdoorMinutes = try {
            val outdoorSessions = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(todayStart, now)
                )
            ).records.filter { it.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_HIKING }
            outdoorSessions.sumOf {
                Duration.between(it.startTime, it.endTime).toMinutes().toInt().coerceAtLeast(0)
            }
        } catch (_: Exception) {
            0
        }

        // [심박수(Heart Rate)] 오늘 평균 심박수
        val heartRateBpm = try {
            val hrRecords = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(todayStart, now)
                )
            ).records
            val allSamples = hrRecords.flatMap { it.samples }
            if (allSamples.isNotEmpty()) {
                (allSamples.sumOf { it.beatsPerMinute } / allSamples.size).toInt()
            } else null
        } catch (_: Exception) {
            null
        }

        return HealthBatterySignals(
            sleepMinutes = sleepMinutes,
            deepSleepRatio = deepRatio,
            steps = steps,
            outdoorActivityMinutes = outdoorMinutes,
            heartRateBpm = heartRateBpm
        )
    }
}
