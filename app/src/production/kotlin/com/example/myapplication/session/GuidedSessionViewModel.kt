package com.example.myapplication.session

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.billing.CompanionGroupManager
import com.example.myapplication.billing.EntitlementManager
import com.example.myapplication.ui.theme.AppColorTone
import com.example.myapplication.data.HealthConnectManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.data.ScreenTimeQueryResult
import com.example.myapplication.data.GlobalCheerManager
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Checkbox selection for [GuidedSessionViewModel.clearSelected].
 * Defaults match the Settings dialog: only eye records start checked.
 */
data class LocalDataDeleteSelection(
    val eyeRecords: Boolean = true,
    val settings: Boolean = false,
    val cheerHistory: Boolean = false,
    val snowmanCollection: Boolean = false
) {
    val hasSelection: Boolean
        get() = eyeRecords || settings || cheerHistory || snowmanCollection

    companion object {
        val ALL = LocalDataDeleteSelection(
            eyeRecords = true,
            settings = true,
            cheerHistory = true,
            snowmanCollection = true
        )
    }
}

private enum class HealthReadState(val messageKey: String? = null, val connected: Boolean = false) {
    UNCHECKED, READY(connected = true), EMPTY(connected = true),
    PERMISSION_MISSING("health_permission_denied"), FAILED("health_data_read_failed")
}

class GuidedSessionViewModel(application: Application) : AndroidViewModel(application) {
    val entitlementManager = EntitlementManager(application)
    val billingManager = BillingManager(application, entitlementManager)
    val companionGroupManager = CompanionGroupManager(entitlementManager)

    fun refreshRemoteConfig(force: Boolean = false) {
        val app = getApplication<Application>()
        val subState = entitlementManager.subscriptionState.value
        com.example.myapplication.data.RemoteAppConfigManager.refreshAsync(
            context = app,
            lang = resolveCurrentLang(),
            versionCode = com.example.myapplication.BuildConfig.VERSION_CODE,
            planStatus = subState.status.name,
            uid = com.example.myapplication.data.GoogleAuthManager.currentUid(),
            email = com.example.myapplication.data.GoogleAuthManager.currentGoogleEmail(),
            force = force,
            onApplied = { cfg ->
                if (cfg.compPassActive && cfg.compPassExpiresAtMillis > System.currentTimeMillis()) {
                    entitlementManager.syncRemoteCompPass(true, cfg.compPassExpiresAtMillis)
                }
            }
        )
    }

    private val session = GuidedSession(SystemClock::elapsedRealtime) { UUID.randomUUID().toString() }
    private val repository = FileCompletionStorage.repository(application)
    private val markerPreferences = MarkerPreferences(FileCompletionStorage(application, "marker_preferences_v1.txt"))
    private val colorTonePreferences = ColorTonePreferences(FileCompletionStorage(application, "appearance_v1.txt"))
    private val measurementPreferences = application.getSharedPreferences("eye_battery_measurement_v1", Context.MODE_PRIVATE)
    private var batteryRefreshJob: Job? = null
    private var healthReadState by mutableStateOf(HealthReadState.UNCHECKED)
    private var healthSignals by mutableStateOf(HealthBatterySignals())
    var screenTimeResult by mutableStateOf<ScreenTimeQueryResult?>(null)
        private set
    var healthConnectEnabled by mutableStateOf(
        measurementPreferences.getBoolean("health_connect_enabled", false)
    )
        private set
    var manualSleepMinutes by mutableStateOf<Int?>(
        measurementPreferences.getInt("manual_sleep_minutes", -1).takeIf { it > 0 }
    )
        private set
    // 1-tap manual pause (driving / mounted): freezes eye battery drain until toggled off.
    var drainPaused by mutableStateOf(
        measurementPreferences.getBoolean("drain_pause_${LocalDate.now()}_active", false)
    )
        private set
    val healthDataStatusKey: String? get() = healthReadState.messageKey
    val healthConnectLinked: Boolean get() = healthConnectEnabled && healthReadState.connected
    val hasSleepDataFromHealthConnect: Boolean get() = healthConnectEnabled && healthSignals.sleepMinutes != null

    val effectiveHealthSignals: HealthBatterySignals
        get() {
            val baseSignals = if (healthConnectEnabled && healthReadState.connected) {
                healthSignals
            } else {
                HealthBatterySignals()
            }
            return if (baseSignals.sleepMinutes == null && manualSleepMinutes != null) {
                baseSignals.copy(sleepMinutes = manualSleepMinutes)
            } else {
                baseSignals
            }
        }

    val healthBatterySummary: List<String>
        get() = if ((!healthConnectEnabled || !healthReadState.connected) && manualSleepMinutes == null) {
            emptyList()
        } else {
            HealthBatterySummaryFormatter.format(effectiveHealthSignals, currentLang)
        }
    private var preferencesLoaded = false
    var colorTone by mutableStateOf(AppColorTone.WHITE)
        private set
    var colorToneBusy by mutableStateOf(true)
        private set
    var colorToneError by mutableStateOf<String?>(null)
        private set

    fun selectColorTone(tone: AppColorTone) {
        if (colorToneBusy) return
        val previous = colorTone
        colorTone = tone
        colorToneBusy = true
        colorToneError = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { colorTonePreferences.save(tone) }
            } catch (failure: IOException) {
                colorTone = previous
                reportColorToneError("tone_save_failed", failure)
            } finally {
                colorToneBusy = false
            }
        }
    }

    private fun reportColorToneError(key: String, failure: Exception) {
        colorToneError = tr(key)
        android.util.Log.e("Appearance", key, failure)
    }

    private var languageVersion by mutableStateOf(0)

    /**
     * Resolves the effective language without touching the Compose-observed [languageVersion]
     * delegate, so it is safe to call from any point of ViewModel initialization.
     */
    private fun resolveCurrentLang(): String {
        val application = getApplication<Application>()
        return AppLocalization.resolveEffectiveLang(
            com.example.myapplication.data.LanguageManager.effectiveLanguage(application)
        )
    }

    val currentLang: String
        get() {
            // Observe languageVersion so Compose recomposes immediately when user switches language in Settings
            @Suppress("UNUSED_EXPRESSION")
            languageVersion
            return resolveCurrentLang()
        }

    fun setLanguage(lang: String) {
        val application = getApplication<Application>()
        com.example.myapplication.data.repository.UserPreferencesRepository.saveSelectedLanguage(application, lang)
        languageVersion++
    }

    fun tr(key: String): String {
        return AppLocalization.get(currentLang, key)
    }

    val poseDetector = com.example.myapplication.data.SmartDevicePoseDetector(application)

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(dateChangeReceiver) }
        poseDetector.stopListening()
        billingManager.endConnection()
        com.example.myapplication.billing.FirebaseSubscriptionRepository.stopObserving()
    }
    var savedMarker by mutableStateOf<MarkerPreference?>(null)
        private set
    var markerSettingsMessage by mutableStateOf<String?>(null)
        private set
    var state by mutableStateOf(session.state)
        private set
    var records by mutableStateOf<List<CompletionRecord>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var recordsReady by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var currentDate by mutableStateOf(LocalDate.now())
    val today: String
        get() = currentDate.toString()

    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshDate()
        }
    }

    fun refreshDate() {
        val newDate = LocalDate.now()
        if (currentDate != newDate) {
            currentDate = newDate
            // Clear yesterday's manual sleep calibration at midnight so it never silently penalizes the next day
            manualSleepMinutes = null
            measurementPreferences.edit().remove("manual_sleep_minutes").apply()
            drainPaused = measurementPreferences.getBoolean("drain_pause_${newDate}_active", false)
            refreshBattery(refreshHealthData = true)
        }
    }

    val pedometerStats: EyePedometerStats
        get() = EyePedometerCalculator.calculateStats(records, today)

    val eyeBatteryStats: EyeBatteryStats
        get() {
            val adminForced = if (com.example.myapplication.admin.AdminManager.isSessionAuthenticated || com.example.myapplication.BuildConfig.DEBUG) {
                com.example.myapplication.admin.AdminManager.forcedBatteryLevel
            } else null
            if (adminForced != null) {
                return EyeBatteryStats(
                    screenTimeMinutes = 180,
                    screenTimeMeasured = true,
                    restCount = 0,
                    miniGameCount = 0,
                    eyeHealthScore = adminForced,
                    fatigueStatus = EyeFatigueStatus.fromScore(adminForced)
                )
            }
            val rests = records.count { it.completedLocalDate == today && it.routineId == "screen_rest" }
            val miniGames = records.count { it.completedLocalDate == today && (it.routineId == "eye_gym" || it.routineId == "smooth_pursuit") }
            val result = screenTimeResult
            
            // 시간에 따른 이벤트 기반의 정밀 피로도 시뮬레이션용 이벤트 배열 생성
            val zone = java.time.ZoneId.systemDefault()
            val recoveryEvents = records.filter { it.completedLocalDate == today }.mapNotNull {
                val t = java.time.Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalTime()
                val minOfDay = t.hour * 60 + t.minute
                when (it.routineId) {
                    "screen_rest" -> Pair(minOfDay, EyeBatteryEngine.REST_RECOVERY_PERCENT)
                    "eye_gym", "smooth_pursuit" -> Pair(minOfDay, EyeBatteryEngine.TRAINING_RECOVERY_PERCENT)
                    else -> null
                }
            }
            val nowTime = java.time.LocalTime.now()
            val currentMins = maxOf(1, nowTime.hour * 60 + nowTime.minute)

            if (result !is ScreenTimeQueryResult.Success) {
                return EyeBatteryEngine.calculateBattery(
                    screenTimeMinutes = 0,
                    restCount = rests,
                    miniGameCount = miniGames,
                    screenTimeMeasured = false,
                    recoveryEvents = recoveryEvents,
                    currentTotalMinutes = currentMins,
                    isVideoOrGameForeground = false
                )
            }
            val batteryHealthSignals = if ((healthConnectEnabled && healthReadState.connected) || manualSleepMinutes != null) {
                effectiveHealthSignals
            } else {
                HealthBatterySignals()
            }

            val effectiveWeighted = effectiveWeightedScreenMinutes(result)
            val effectivePose: PoseMinutes
            val effectiveCurrentMins: Int
            val effectiveVideoOrGame: Boolean
            if (drainPaused) {
                // Freeze the battery exactly where it was when the manual pause started.
                effectivePose = drainPauseStartPose()
                effectiveCurrentMins = measurementPreferences
                    .getInt("drain_pause_${today}_start_minute", currentMins)
                    .coerceIn(1, currentMins)
                effectiveVideoOrGame = false
            } else {
                effectivePose = currentPoseMinutes
                effectiveCurrentMins = currentMins
                effectiveVideoOrGame = result.currentForegroundIsVideoOrGame
            }

            return EyeBatteryEngine.calculateBattery(
                screenTimeMinutes = result.minutes,
                weightedScreenTimeMinutes = effectiveWeighted,
                restCount = rests,
                miniGameCount = miniGames,
                healthSignals = batteryHealthSignals,
                recoveryEvents = recoveryEvents,
                poseMinutes = effectivePose,
                currentTotalMinutes = effectiveCurrentMins,
                isVideoOrGameForeground = effectiveVideoOrGame
            )
        }

    private val currentPoseMinutes: PoseMinutes
        get() {
            val day = today
            return PoseMinutes(
                faceDown = measurementPreferences.getInt("pose_${day}_facedown", 0).coerceAtLeast(0),
                flatOnDesk = measurementPreferences.getInt("pose_${day}_flat", 0).coerceAtLeast(0),
                lyingDown = measurementPreferences.getInt("pose_${day}_lying", 0).coerceAtLeast(0)
            )
        }

    private fun drainPauseStartPose(): PoseMinutes {
        val day = today
        return PoseMinutes(
            faceDown = measurementPreferences.getInt("drain_pause_${day}_start_facedown", 0).coerceAtLeast(0),
            flatOnDesk = measurementPreferences.getInt("drain_pause_${day}_start_flat", 0).coerceAtLeast(0),
            lyingDown = measurementPreferences.getInt("drain_pause_${day}_start_lying", 0).coerceAtLeast(0)
        )
    }

    private fun effectiveWeightedScreenMinutes(result: ScreenTimeQueryResult.Success): Int {
        val day = today
        val excluded = measurementPreferences.getInt("drain_pause_${day}_excluded_weighted", 0).coerceAtLeast(0)
        val startWeighted = measurementPreferences.getInt("drain_pause_${day}_start_weighted", -1)
        return EyeBatteryDrainPause.effectiveWeightedMinutes(
            currentWeightedMinutes = result.weightedMinutes,
            excludedWeightedMinutes = excluded,
            pauseStartWeightedMinutes = startWeighted,
            drainPaused = drainPaused
        )
    }

    fun toggleDrainPause() {
        val day = today
        val nowMinute = java.time.LocalTime.now().let { it.hour * 60 + it.minute }.coerceAtLeast(1)
        val result = screenTimeResult as? ScreenTimeQueryResult.Success
        if (!drainPaused) {
            val pose = currentPoseMinutes
            measurementPreferences.edit()
                .putBoolean("drain_pause_${day}_active", true)
                .putInt("drain_pause_${day}_start_minute", nowMinute)
                .putInt("drain_pause_${day}_start_weighted", result?.weightedMinutes ?: -1)
                .putInt("drain_pause_${day}_start_screen", result?.minutes ?: -1)
                .putInt("drain_pause_${day}_start_facedown", pose.faceDown)
                .putInt("drain_pause_${day}_start_flat", pose.flatOnDesk)
                .putInt("drain_pause_${day}_start_lying", pose.lyingDown)
                .apply()
            drainPaused = true
        } else {
            val startWeighted = measurementPreferences.getInt("drain_pause_${day}_start_weighted", -1)
            val startScreen = measurementPreferences.getInt("drain_pause_${day}_start_screen", -1)
            val excludedWeighted = measurementPreferences.getInt("drain_pause_${day}_excluded_weighted", 0).coerceAtLeast(0)
            val excludedScreen = measurementPreferences.getInt("drain_pause_${day}_excluded_screen", 0).coerceAtLeast(0)
            val addedWeighted = if (startWeighted >= 0 && result != null) {
                (result.weightedMinutes - startWeighted).coerceAtLeast(0)
            } else 0
            val addedScreen = if (startScreen >= 0 && result != null) {
                (result.minutes - startScreen).coerceAtLeast(0)
            } else 0
            measurementPreferences.edit()
                .putBoolean("drain_pause_${day}_active", false)
                .putInt("drain_pause_${day}_excluded_weighted", excludedWeighted + addedWeighted)
                .putInt("drain_pause_${day}_excluded_screen", excludedScreen + addedScreen)
                .apply()
            drainPaused = false
        }
        val application = getApplication<Application>()
        viewModelScope.launch {
            val updated = eyeBatteryStats
            withContext(Dispatchers.IO) {
                com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(application.applicationContext, updated)
            }
            com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(application)
        }
    }

    fun recordPoseMinuteIfFresh() {
        if (drainPaused) return
        if (!poseDetector.isFresh) return
        val day = today
        val key = when (poseDetector.currentPose) {
            com.example.myapplication.data.DevicePose.DEVICE_FACE_DOWN -> "pose_${day}_facedown"
            com.example.myapplication.data.DevicePose.DEVICE_FLAT -> "pose_${day}_flat"
            com.example.myapplication.data.DevicePose.DEVICE_TILTED -> "pose_${day}_lying"
            else -> return
        }
        val current = measurementPreferences.getInt(key, 0).coerceAtLeast(0)
        measurementPreferences.edit().putInt(key, current + 1).apply()
    }

    fun updateManualSleepMinutes(minutes: Int?) {
        manualSleepMinutes = minutes?.takeIf { it > 0 }
        if (manualSleepMinutes == null) {
            measurementPreferences.edit().remove("manual_sleep_minutes").apply()
        } else {
            measurementPreferences.edit().putInt("manual_sleep_minutes", manualSleepMinutes!!).apply()
        }
        val application = getApplication<Application>()
        viewModelScope.launch {
            val updated = eyeBatteryStats
            withContext(Dispatchers.IO) {
                com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(application, updated)
            }
            com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(application)
        }
    }

    fun updateHealthConnectEnabled(enabled: Boolean) {
        saveHealthConnectEnabled(enabled)
        healthSignals = HealthBatterySignals()
        healthReadState = HealthReadState.UNCHECKED
        refreshBattery(refreshHealthData = true)
    }

    private fun saveHealthConnectEnabled(enabled: Boolean) {
        healthConnectEnabled = enabled
        measurementPreferences.edit().putBoolean("health_connect_enabled", enabled).apply()
    }

    fun refreshBattery(refreshHealthData: Boolean = false) {
        batteryRefreshJob?.cancel()
        if (refreshHealthData && healthConnectEnabled) healthReadState = HealthReadState.UNCHECKED
        val application = getApplication<Application>()
        batteryRefreshJob = viewModelScope.launch {
            val usageResult = withContext(Dispatchers.IO) {
                ScreenTimeManager.queryTodayScreenTime(application)
            }
            if (usageResult is ScreenTimeQueryResult.QueryError) {
                android.util.Log.e("EyeBattery", "Screen-use query failed: ${usageResult.reason}")
            }
            screenTimeResult = usageResult

            // Auto-detect newly granted Health Connect permissions even if previously denied in Settings
            if (!healthConnectEnabled && healthReadState == HealthReadState.UNCHECKED) {
                try {
                    val granted = withContext(Dispatchers.IO) {
                        HealthConnectManager.grantedPermissions(application)
                    }
                    if (HealthConnectManager.hasAnyPermission(granted)) {
                        saveHealthConnectEnabled(true)
                    }
                } catch (_: Exception) {
                    // Keep disabled silently when Health Connect is unavailable
                }
            }

            if (healthConnectEnabled && healthReadState == HealthReadState.UNCHECKED) {
                healthSignals = HealthBatterySignals()
                try {
                    val granted = withContext(Dispatchers.IO) {
                        HealthConnectManager.grantedPermissions(application)
                    }
                    if (!HealthConnectManager.hasAnyPermission(granted)) {
                        saveHealthConnectEnabled(false)
                        healthReadState = HealthReadState.PERMISSION_MISSING
                    } else {
                        healthSignals = withContext(Dispatchers.IO) {
                            HealthConnectManager.readDailySignals(application)
                        }
                        healthReadState = if (
                            healthSignals.sleepMinutes == null &&
                            healthSignals.steps == 0L &&
                            healthSignals.outdoorActivityMinutes == 0
                        ) HealthReadState.EMPTY else HealthReadState.READY
                    }
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    android.util.Log.w("EyeBattery", "Health Connect read failed; using screen-use estimate only.", failure)
                    healthReadState = HealthReadState.FAILED
                }
            }
            val stats = eyeBatteryStats
            val currentStatus = stats.fatigueStatus
            val lastStatusName = measurementPreferences.getString("last_fatigue_status", "") ?: ""
            if (lastStatusName != currentStatus.name && lastStatusName.isNotEmpty()) {
                val degradedToWarn = currentStatus == EyeFatigueStatus.WARNING &&
                    (lastStatusName == EyeFatigueStatus.OPTIMAL.name || lastStatusName == EyeFatigueStatus.CAUTION.name)
                val degradedToDanger = currentStatus == EyeFatigueStatus.DANGER &&
                    (lastStatusName == EyeFatigueStatus.OPTIMAL.name || lastStatusName == EyeFatigueStatus.CAUTION.name || lastStatusName == EyeFatigueStatus.WARNING.name)

                if (degradedToWarn) {
                    GlobalCheerManager.showFatigueAlertNotification(
                        application,
                        tr("fatigue_notif_warn_title"),
                        tr("fatigue_notif_warn_body"),
                        "rest"
                    )
                } else if (degradedToDanger) {
                    GlobalCheerManager.showFatigueAlertNotification(
                        application,
                        tr("fatigue_notif_danger_title"),
                        tr("fatigue_notif_danger_body"),
                        "gym"
                    )
                }
            }
            measurementPreferences.edit().putString("last_fatigue_status", currentStatus.name).apply()
            val applicationContext = application.applicationContext
            withContext(Dispatchers.IO) {
                com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(applicationContext, stats)
            }
            com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(application)
        }
    }

    /**
     * Unified 48-slot (30-min) battery breakdown used identically by Home RestHistoryCard and ProLoungeTab.
     */
    fun computeTodaySlotBreakdown(): List<EyeFatigueStatus> {
        val stats = eyeBatteryStats
        val nowTime = java.time.LocalTime.now()
        val currentMinutesToday = (nowTime.hour * 60 + nowTime.minute).coerceAtLeast(1)
        val currentSlotIndex = (currentMinutesToday / 30).coerceIn(0, 47)
        val recordsToday = records.filter { it.completedLocalDate == today }
        val zone = java.time.ZoneId.systemDefault()
        val result = screenTimeResult
        val isMeasured = stats.screenTimeMeasured && result is ScreenTimeQueryResult.Success
        val totalScreenMins = if (result is ScreenTimeQueryResult.Success) result.minutes else 0
        val totalWeightedMins = if (result is ScreenTimeQueryResult.Success) effectiveWeightedScreenMinutes(result) else 0
        val health = effectiveHealthSignals

        return (0..currentSlotIndex).map { slot ->
            if (!isMeasured) {
                EyeFatigueStatus.UNMEASURED
            } else {
                val slotEndMins = ((slot + 1) * 30).coerceAtMost(currentMinutesToday)
                val ratio = slotEndMins.toFloat() / currentMinutesToday.toFloat()
                val cumulativeScreen = (totalScreenMins * ratio).toInt().coerceIn(0, totalScreenMins)
                val cumulativeWeighted = (totalWeightedMins * ratio).toInt().coerceIn(0, totalWeightedMins)
                val events = recordsToday.mapNotNull { rec ->
                    val t = java.time.Instant.ofEpochMilli(rec.completedAtEpochMillis).atZone(zone).toLocalTime()
                    val minOfDay = t.hour * 60 + t.minute
                    if (minOfDay <= slotEndMins) {
                        when (rec.routineId) {
                            "screen_rest" -> minOfDay to EyeBatteryEngine.REST_RECOVERY_PERCENT
                            "eye_gym", "smooth_pursuit" -> minOfDay to EyeBatteryEngine.TRAINING_RECOVERY_PERCENT
                            else -> null
                        }
                    } else null
                }
                val scaledPose = currentPoseMinutes.copy(
                    faceDown = (currentPoseMinutes.faceDown * ratio).toInt(),
                    flatOnDesk = (currentPoseMinutes.flatOnDesk * ratio).toInt(),
                    handheld = (currentPoseMinutes.handheld * ratio).toInt(),
                    lyingDown = (currentPoseMinutes.lyingDown * ratio).toInt()
                )
                EyeBatteryEngine.calculateBattery(
                    screenTimeMinutes = cumulativeScreen,
                    weightedScreenTimeMinutes = cumulativeWeighted,
                    restCount = recordsToday.count { it.routineId == "screen_rest" },
                    miniGameCount = recordsToday.count { it.routineId != "screen_rest" },
                    healthSignals = health,
                    recoveryEvents = events,
                    poseMinutes = scaledPose,
                    currentTotalMinutes = slotEndMins
                ).fatigueStatus
            }
        }
    }

    val todayRestCount: Int
        get() = records.count { it.completedLocalDate == today && it.routineId == "screen_rest" }

    val todayRestSeconds: Int
        get() = records.filter { it.completedLocalDate == today && it.routineId == "screen_rest" }.sumOf { it.plannedDurationSeconds }

    val todayFocusCount: Int
        get() = records.count { it.completedLocalDate == today && it.routineId == "eye_gym" }

    val todayFocusSeconds: Int
        get() = records.filter { it.completedLocalDate == today && it.routineId == "eye_gym" }.sumOf { it.plannedDurationSeconds }

    val todayPursuitCount: Int
        get() = records.count { it.completedLocalDate == today && it.routineId == "smooth_pursuit" }

    val todayWorkoutCount: Int
        get() = todayFocusCount + todayPursuitCount

    val currentBatteryPercent: Int
        get() = eyeBatteryStats.eyeHealthScore

    val currentScreenTimeText: String
        get() = (screenTimeResult as? ScreenTimeQueryResult.Success)?.let {
            "${it.minutes / 60}시간 ${it.minutes % 60}분"
        } ?: "0분"

    val todayPursuitSeconds: Int
        get() = records.filter { it.completedLocalDate == today && it.routineId == "smooth_pursuit" }.sumOf { it.plannedDurationSeconds }

    val todayPoints: Int
        get() = pedometerStats.totalPoints

    val todayEyeSteps: Int
        get() = pedometerStats.totalEyeSteps

    val dailyGoalCount: Int = 5

    val dailyGoalProgress: Float
        get() = minOf(1.0f, todayRestCount.toFloat() / dailyGoalCount.toFloat())
    private var pausedByLifecycle = false
    private var resumeAfterConfiguration = false
    private var pendingRecord: CompletionRecord? = null
    var signalMode by mutableStateOf(EndSignalMode.VIBRATION)
        private set
    var onEndSignal: ((EndSignalMode) -> Unit)? = null
    var markerSpeedStep by mutableStateOf(4)
        private set
    var markerRangeStep by mutableStateOf(4)
        private set
    var isMarker by mutableStateOf(false)
        private set
    private val workoutCompletion = WorkoutCompletion(repository)
    var workoutSaved by mutableStateOf(false)
        private set
    var activityVisible by mutableStateOf(false)
        private set
    var activeWorkoutRoutineId by mutableStateOf<String?>(null)
        private set
    private var activeWorkoutPlannedSeconds: Int = 20

    fun selectSignal(mode: EndSignalMode) {
        if (state.phase == SessionPhase.READY) signalMode = mode
    }
    fun previewSignal() {
        if (state.phase == SessionPhase.READY) onEndSignal?.invoke(signalMode)
    }

    // Single consolidated init block: declared strictly after ALL backing fields and Compose
    // `by mutableStateOf(...)` delegates so initialization order can never trigger a startup NPE.
    init {
        val app = getApplication<Application>()
        com.example.myapplication.data.RemoteAppConfigManager.init(app)
        billingManager.startBillingConnection()
        com.example.myapplication.billing.FirebaseSubscriptionRepository.startObservingForCurrentUser(
            app,
            entitlementManager
        )
        app.registerReceiver(
            dateChangeReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            Context.RECEIVER_NOT_EXPORTED
        )
        reloadRecords()
        refreshBattery(refreshHealthData = true)
        refreshRemoteConfig(force = false)
        viewModelScope.launch {
            try {
                colorTone = withContext(Dispatchers.IO) { colorTonePreferences.read() }
            } catch (failure: IOException) {
                reportColorToneError("tone_load_failed", failure)
            } catch (failure: IllegalArgumentException) {
                reportColorToneError("tone_load_failed", failure)
            } finally {
                colorToneBusy = false
            }
        }
    }

    fun reloadRecords() {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { repository.records() to markerPreferences.read() }
                records = loaded.first
                savedMarker = loaded.second
                if (!preferencesLoaded) {
                    loaded.second?.let {
                        markerSpeedStep = it.speedStep
                        markerRangeStep = it.rangeStep
                    }
                    preferencesLoaded = true
                }
                recordsReady = true
                error = null
                syncOpsProfileSummary()
            } catch (_: Exception) {
                error = tr("records_load_failed")
            } finally { busy = false }
        }
    }

    /**
     * Computes non-PII multi-faceted app usage metrics and syncs a lightweight summary
     * to Firestore (`users/{uid}`) for the Global Ops Dashboard (throttled in repository).
     */
    fun syncOpsProfileSummary(force: Boolean = false) {
        runCatching {
            val subState = entitlementManager.subscriptionState.value
            val totalRests = records.count { it.routineId == "screen_rest" }
            val totalGym = records.count { it.routineId == "eye_gym" || it.routineId == "smooth_pursuit" }
            val totalCheckups = com.example.myapplication.data.EyeCheckHistoryStore.records.value.size
            val distinctDates = records.mapNotNull { runCatching { LocalDate.parse(it.completedLocalDate) }.getOrNull() }
                .distinct()
                .sortedDescending()
            var streak = 0
            var cursor = currentDate
            if (distinctDates.firstOrNull() == cursor.minusDays(1)) {
                cursor = cursor.minusDays(1)
            }
            for (d in distinctDates) {
                if (d == cursor) {
                    streak++
                    cursor = cursor.minusDays(1)
                } else if (d.isBefore(cursor)) {
                    break
                }
            }
            val country = java.util.Locale.getDefault().country.ifBlank { "ZZ" }
            val lumiFriendsCount = com.example.myapplication.data.SnowmanGalleryManager.collectionList.value.size
            val fontScaleStep = com.example.myapplication.data.AppFontScaleManager.currentStep.value.name
            val outingEnabled = com.example.myapplication.service.IrisBuddyOverlayService.isRunning.value

            com.example.myapplication.billing.FirebaseSubscriptionRepository.syncUserOpsProfileSummary(
                appLang = currentLang,
                countryCode = country,
                appVersionCode = com.example.myapplication.BuildConfig.VERSION_CODE,
                appVersionName = com.example.myapplication.BuildConfig.VERSION_NAME,
                subscriptionStatus = subState.status.name,
                activeBasePlanId = subState.activeBasePlanId ?: "none",
                eyeBatteryScore = eyeBatteryStats.eyeHealthScore,
                totalRests = totalRests,
                totalGymSessions = totalGym,
                totalCheckups = totalCheckups,
                streakDays = streak,
                fontScaleStep = fontScaleStep,
                colorTone = colorTone.name,
                lumiFriendsCount = lumiFriendsCount,
                outingModeEnabled = outingEnabled,
                force = force
            )
        }
    }

    fun setMarkerComfort(speedStep: Int, rangeStep: Int) {
        if (!busy && isMarker && state.phase == SessionPhase.READY) {
            markerSpeedStep = speedStep.coerceIn(0, 4)
            markerRangeStep = rangeStep.coerceIn(0, 4)
            markerSettingsMessage = null
        }
    }
    fun resetMarkerComfort() { setMarkerComfort(4, 4) }
    fun loadSavedMarker() {
        savedMarker?.let { setMarkerComfort(it.speedStep, it.rangeStep) }
    }
    fun saveMarkerComfort() {
        if (busy || !isMarker || state.phase != SessionPhase.READY) return
        val value = MarkerPreference(markerSpeedStep, markerRangeStep)
        busy = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { markerPreferences.save(value) }
                savedMarker = value
                markerSettingsMessage = tr("marker_saved")
            } catch (_: Exception) {
                markerSettingsMessage = tr("marker_save_failed")
            } finally { busy = false }
        }
    }
    fun prepareMarker() {
        if (busy || !recordsReady || activeWorkoutRoutineId != null) return
        pendingRecord = null
        error = null
        isMarker = true
        session.prepare(20_000L)
        publish()
    }

    fun prepare() {
        if (busy || !recordsReady || activeWorkoutRoutineId != null) return
        pendingRecord = null
        error = null
        isMarker = false
        session.prepare()
        session.start()
        publish()
    }
    fun start() { if (!busy) { session.start(); publish() } }
    fun tick() {
        val wasRunning = state.phase == SessionPhase.RUNNING
        session.tick()
        publish()
        if (wasRunning && state.phase == SessionPhase.CONFIRM) onEndSignal?.invoke(signalMode)
    }
    fun pause() { session.pause(); publish() }
    fun resume() {
        pausedByLifecycle = false
        resumeAfterConfiguration = false
        session.resume()
        publish()
    }
    fun end() {
        if (busy) return
        pendingRecord = null
        error = null
        session.end()
        publish()
    }
    fun home() {
        if (busy) return
        pendingRecord = null
        error = null
        session.home()
        publish()
    }
    fun back() {
        if (busy) return
        when (state.phase) {
            SessionPhase.RUNNING, SessionPhase.PAUSED, SessionPhase.CONFIRM -> end()
            else -> home()
        }
    }

    fun activityPaused() {
        activityVisible = false
        poseDetector.stopListening()
        pausedByLifecycle = state.phase == SessionPhase.RUNNING
        resumeAfterConfiguration = false
        session.pause()
        publish()
    }
    fun activityStopped(changingConfigurations: Boolean) {
        resumeAfterConfiguration = changingConfigurations && pausedByLifecycle &&
            state.phase == SessionPhase.PAUSED
    }
    fun activityResumed() {
        activityVisible = true
        poseDetector.startListening()
        refreshDate()
        refreshBattery(refreshHealthData = true)
        if (recordsReady) reloadRecords()
        if (resumeAfterConfiguration) session.resume()
        pausedByLifecycle = false
        resumeAfterConfiguration = false
        publish()
        com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(getApplication())
    }

    fun confirm() {
        if (busy || isMarker || state.phase != SessionPhase.CONFIRM) return
        val record = pendingRecord ?: CompletionRecord(state.sessionId,
            System.currentTimeMillis(), LocalDate.now().toString()).also { pendingRecord = it }
        busy = true
        viewModelScope.launch {
            try {
                val saveResult = withContext(Dispatchers.IO) { repository.save(record) }
                if (saveResult.isSuccess) {
                    records = saveResult.getOrThrow()
                    error = null
                    session.saved()
                    publish()
                    try {
                        val app = getApplication<Application>()
                        val updatedStats = eyeBatteryStats
                        withContext(Dispatchers.IO) {
                            com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(app, updatedStats)
                        }
                        com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(app)
                    } catch (e: Exception) {
                        android.util.Log.e("GuidedSessionViewModel", "Widget update failed after confirm() rest save", e)
                    }
                } else {
                    error = tr("workout_save_failed")
                }
            } catch (_: Exception) {
                error = tr("workout_save_failed")
            } finally { busy = false }
        }
    }

    fun prepareWorkoutSession(routineId: String, plannedDurationSeconds: Int = 20): String {
        check(!busy && recordsReady) { "Records are not ready." }
        if (state.phase != SessionPhase.HOME && state.phase != SessionPhase.READY) {
            session.home()
            publish()
        }
        workoutSaved = false
        error = null
        activeWorkoutRoutineId = routineId
        activeWorkoutPlannedSeconds = if (plannedDurationSeconds in setOf(20, 40, 60)) plannedDurationSeconds else 20
        return workoutCompletion.start(routineId)
    }

    fun prepareWorkoutSessionSafe(routineId: String, plannedDurationSeconds: Int = 20): String? {
        if (busy || !recordsReady) return null
        return runCatching { prepareWorkoutSession(routineId, plannedDurationSeconds) }.getOrNull()
    }

    fun cancelWorkoutSession() {
        activeWorkoutRoutineId = null
    }

    fun completeWorkout(sessionId: String, routineId: String, onSuccess: () -> Unit) {
        if (busy || workoutCompletion.isSaved(sessionId)) return
        busy = true
        val plannedSeconds = activeWorkoutPlannedSeconds
        viewModelScope.launch {
            try {
                val saveResult = withContext(Dispatchers.IO) {
                    workoutCompletion.save(
                        sessionId,
                        routineId,
                        System.currentTimeMillis(),
                        LocalDate.now().toString(),
                        plannedSeconds
                    )
                }
                if (saveResult.isSuccess) {
                    val result = saveResult.getOrThrow()
                    records = result.records
                    workoutSaved = true
                    activeWorkoutRoutineId = null
                    error = null
                    if (result.newlySaved) {
                        try {
                            onSuccess()
                        } catch (e: Exception) {
                            android.util.Log.e("GuidedSessionViewModel", "onSuccess callback failed", e)
                        }
                    }
                    try {
                        val app = getApplication<Application>()
                        val updatedStats = eyeBatteryStats
                        withContext(Dispatchers.IO) {
                            com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(app, updatedStats)
                        }
                        com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(app)
                    } catch (e: Exception) {
                        android.util.Log.e("GuidedSessionViewModel", "Widget update failed after workout save", e)
                    }
                } else {
                    error = tr("workout_save_failed")
                }
            } catch (_: Exception) {
                error = tr("workout_save_failed")
            } finally { busy = false }
        }
    }

    /** Credits a short screen_rest ledger entry (e.g., 6-step checkup completion or Outing Lumi 20s break). */
    fun recordCareRestCredit(plannedSeconds: Int = 20) {
        val safeSeconds = if (plannedSeconds in setOf(20, 30, 40, 60)) plannedSeconds else 20
        val record = CompletionRecord(
            sessionId = java.util.UUID.randomUUID().toString(),
            completedAtEpochMillis = System.currentTimeMillis(),
            completedLocalDate = LocalDate.now().toString(),
            routineId = "screen_rest",
            routineVersion = 1,
            plannedDurationSeconds = safeSeconds,
            confirmation = "user_confirmed"
        )
        viewModelScope.launch {
            try {
                val saveResult = withContext(Dispatchers.IO) {
                    repository.save(record)
                }
                if (saveResult.isSuccess) {
                    records = saveResult.getOrThrow()
                    val app = getApplication<Application>()
                    val updatedStats = eyeBatteryStats
                    withContext(Dispatchers.IO) {
                        com.example.myapplication.data.repository.EyeBatteryRepository.saveSnapshotAtomic(app, updatedStats)
                    }
                    com.example.myapplication.widget.BitmapWidgetProvider.updateWidget1(app)
                }
            } catch (e: Exception) {
                android.util.Log.e("GuidedSessionViewModel", "Failed to record care rest credit", e)
            }
        }
    }

    /**
     * Permanently deletes ALL locally stored user records, preferences, chat history,
     * 3D snowman collection, clarity check history, voice mappings, and scheduled reminders
     * in full compliance with PRIVACY_POLICY.md.
     */
    fun clearAll(onSuccess: () -> Unit) = clearSelected(LocalDataDeleteSelection.ALL, onSuccess)

    /**
     * Permanently deletes only the selected local data groups (Settings selective-delete dialog).
     * Each flag maps to one checkbox:
     * - eyeRecords: eye exercise/measurement/self-check records + marker and exercise prefs
     * - settings: care/break/renewal reminders, voice mappings, color tone, font scale, Lumi outing
     * - cheerHistory: local cheer inbox/friends/snowman stage + cached profile sync
     * - snowmanCollection: 3D snowman & 12-zodiac collection and its overflow log
     */
    fun clearSelected(selection: LocalDataDeleteSelection, onSuccess: () -> Unit) {
        if (busy || !selection.hasSelection) return
        if (selection.eyeRecords) {
            session.pause()
            publish()
        }
        busy = true
        val app = getApplication<Application>()
        viewModelScope.launch {
            try {
                val (markerResult, repoResult) = withContext(Dispatchers.IO) {
                    var repoRes: Result<Unit> = Result.success(Unit)
                    var markerRes = true
                    if (selection.eyeRecords) {
                        repoRes = repository.clear()
                        markerRes = try { markerPreferences.clear(); true } catch (_: Exception) { false }
                        runCatching { measurementPreferences.edit().clear().apply() }
                        runCatching { app.getSharedPreferences("eye_exercise_prefs", Context.MODE_PRIVATE).edit().clear().apply() }
                        runCatching { app.getSharedPreferences("eye_battery_snapshot_v1", Context.MODE_PRIVATE).edit().clear().apply() }
                        runCatching { com.example.myapplication.data.EyeCheckHistoryStore.clearAll(app) }
                    }
                    if (selection.settings) {
                        runCatching { app.getSharedPreferences("care_reminder", Context.MODE_PRIVATE).edit().clear().apply() }
                        runCatching { app.getSharedPreferences("break_reminder", Context.MODE_PRIVATE).edit().clear().apply() }
                        runCatching { com.example.myapplication.reminder.CareReminderScheduler.disable(app) }
                        runCatching { com.example.myapplication.reminder.SubscriptionRenewalReminderScheduler.cancel(app) }
                        runCatching { app.getSharedPreferences("iris_voice_mappings", Context.MODE_PRIVATE).edit().clear().apply() }
                        runCatching { colorTonePreferences.save(AppColorTone.WHITE) }
                        runCatching { com.example.myapplication.data.AppFontScaleManager.reset(app) }
                        runCatching { com.example.myapplication.service.IrisBuddyOverlayService.stop(app) }
                    }
                    if (selection.cheerHistory) {
                        runCatching { GlobalCheerManager.clearAllLocalCheerData(app) }
                    }
                    if (selection.snowmanCollection) {
                        runCatching { com.example.myapplication.data.SnowmanGalleryManager.clearCollection(app) }
                        runCatching { java.io.File(app.filesDir, "snowman_overflow_log.json").delete() }
                    }

                    Pair(markerRes, repoRes)
                }
                val eyeRecordsCleared = !selection.eyeRecords || (repoResult.isSuccess && markerResult)
                if (eyeRecordsCleared) {
                    if (selection.eyeRecords) {
                        savedMarker = null
                        preferencesLoaded = true
                        markerSettingsMessage = null
                        markerSpeedStep = 4
                        markerRangeStep = 4
                        records = emptyList()
                        recordsReady = true
                        pendingRecord = null
                        activeWorkoutRoutineId = null
                        healthConnectEnabled = false
                        healthReadState = HealthReadState.UNCHECKED
                        healthSignals = HealthBatterySignals()
                        manualSleepMinutes = null
                        drainPaused = false
                        session.home()
                        publish()
                    }
                    if (selection.settings) {
                        colorTone = AppColorTone.WHITE
                    }
                    error = null
                    try {
                        onSuccess()
                    } catch (e: Exception) {
                        android.util.Log.e("GuidedSessionViewModel", "onSuccess callback failed after clearSelected", e)
                    }
                } else {
                    // 삭제 부분/전체 실패 시 디스크 실제 판독 상태와 ViewModel UI 플래그(preferencesLoaded, recordsReady) 및 publish() 원자적 갱신
                    withContext(Dispatchers.IO) {
                        val repoRecordsResult = try { Result.success(repository.records()) } catch (e: Exception) { Result.failure(e) }
                        val markerReadResult = try { Result.success(markerPreferences.read()) } catch (e: Exception) { Result.failure(e) }
                        Pair(repoRecordsResult, markerReadResult)
                    }.let { (repoRes, markerRes) ->
                        if (repoRes.isSuccess) {
                            records = repoRes.getOrThrow()
                            recordsReady = true
                        } else {
                            recordsReady = false
                        }
                        if (markerRes.isSuccess) {
                            val mark = markerRes.getOrNull()
                            savedMarker = mark
                            preferencesLoaded = true
                            if (mark != null) {
                                markerSpeedStep = mark.speedStep
                                markerRangeStep = mark.rangeStep
                            } else {
                                markerSpeedStep = 4
                                markerRangeStep = 4
                            }
                        } else {
                            preferencesLoaded = false
                        }
                    }
                    error = tr("records_delete_failed")
                    publish()
                }
            } catch (_: Exception) {
                if (selection.eyeRecords) {
                    recordsReady = false
                    preferencesLoaded = false
                    error = tr("records_delete_failed")
                }
                publish()
            } finally {
                busy = false
                publish()
            }
        }
    }

    private fun publish() { state = session.state }
}
