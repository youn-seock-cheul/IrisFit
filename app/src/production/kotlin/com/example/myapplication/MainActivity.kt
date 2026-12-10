package com.example.myapplication

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.EndSignalPlayer
import com.example.myapplication.reminder.ProcessStartReminderRecovery
import com.example.myapplication.ui.MainScreen
import com.example.myapplication.ui.PursuitOrbitSelectScreen
import com.example.myapplication.ui.EyeExamScreen
import com.example.myapplication.ui.EyeGymGameScreen
import com.example.myapplication.ui.SmoothPursuitGameScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private val sessionModel by lazy { ViewModelProvider(this)[GuidedSessionViewModel::class.java] }

    private val signalPlayer by lazy { EndSignalPlayer(this) }

    override fun attachBaseContext(newBase: android.content.Context) {
        val wrapped = com.example.myapplication.data.LanguageManager.wrapContext(newBase)
        super.attachBaseContext(wrapped)
    }

    override fun onResume() {
        super.onResume()
        sessionModel.activityResumed()
        sessionModel.onEndSignal = { mode ->
            if (!signalPlayer.play(mode)) Toast.makeText(this,
                sessionModel.tr("signal_limited"), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        sessionModel.onEndSignal = null
        signalPlayer.stop()
        sessionModel.activityPaused()
        super.onPause()
    }

    override fun onStop() {
        sessionModel.activityStopped(isChangingConfigurations)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProcessStartReminderRecovery.observe(this)

        // Android 13+ 상단 알림 권한 자동 요청 (앱 종료 시에도 휴대폰 상단 푸시 알림 수신 필수)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        // 앱 구동 즉시 Firestore 실시간 응원 수신 리스너 등록 (홈/설정 등 어떤 탭에 있든 상시 수신)
        val prefs = com.example.myapplication.data.PreferencesManager(this)
        val myNickname = prefs.userNickname.ifBlank { "눈동자" }
        com.example.myapplication.data.GlobalCheerManager.startListeningForUserCheers(this, myNickname)

        val initialScreen = intent?.getStringExtra("target_screen") ?: "home"
        
        try {
            if (sessionModel.todayRestCount > 0) {
                com.example.myapplication.data.DynamicIconManager.switchAppIcon(this, 1)
            }
        } catch (_: Exception) {}

        setContent {
            LaunchedEffect(sessionModel.colorToneError) {
                sessionModel.colorToneError?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show() }
            }
            MyApplicationTheme(colorTone = sessionModel.colorTone) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var currentScreen by rememberSaveable { mutableStateOf(initialScreen) }
                    var pursuitModeIdx by rememberSaveable { mutableStateOf(0) }
                    var eyeGymModeIdx by rememberSaveable { mutableStateOf(-1) }

                    when (currentScreen) {
                        "exam" -> EyeExamScreen(sessionModel, onBack = { currentScreen = "home" })
                        "gym" -> EyeGymGameScreen(
                            sessionModel = sessionModel,
                            initialMode = eyeGymModeIdx,
                            onBack = { currentScreen = "home" },
                            onGameCompleted = { id ->
                                sessionModel.completeWorkout(id, "eye_gym") {
                                    Toast.makeText(this, sessionModel.tr("workout_saved"), Toast.LENGTH_SHORT).show()
                                    try { com.example.myapplication.data.DynamicIconManager.switchAppIcon(this@MainActivity, 1) } catch (_: Exception) {}
                                }
                            }
                        )
                        "pursuit" -> SmoothPursuitGameScreen(
                            sessionModel = sessionModel,
                            initialMode = pursuitModeIdx,
                            onBack = { currentScreen = "pursuit_orbit_select" },
                            onGameCompleted = { id ->
                                sessionModel.completeWorkout(id, "smooth_pursuit") {
                                    Toast.makeText(this, sessionModel.tr("workout_saved"), Toast.LENGTH_SHORT).show()
                                    try { com.example.myapplication.data.DynamicIconManager.switchAppIcon(this@MainActivity, 1) } catch (_: Exception) {}
                                }
                            }
                        )
                        "pursuit_orbit_select" -> PursuitOrbitSelectScreen(
                            sessionModel = sessionModel,
                            onSelectMode = { modeIdx ->
                                pursuitModeIdx = modeIdx
                                currentScreen = "pursuit"
                            },
                            onBack = { currentScreen = "home" }
                        )
                        else -> MainScreen(
                            sessionModel = sessionModel,
                            onStartCameraSession = { startCameraResearch() },
                            onStopCameraSession = {
                                stopService(Intent().setClassName(this, "com.example.myapplication.service.EyeExerciseOverlayService"))
                            },
                            onNavigateToGym = {
                                eyeGymModeIdx = -1
                                currentScreen = "gym"
                            },
                            onNavigateToGymMode = { modeIdx ->
                                eyeGymModeIdx = modeIdx
                                currentScreen = "gym"
                            },
                            onNavigateToWorkoutRandom = {
                                if ((0..1).random() == 0) {
                                    currentScreen = "gym"
                                } else {
                                    pursuitModeIdx = (0..3).random()
                                    currentScreen = "pursuit"
                                }
                            },
                            onNavigateToPursuit = {
                                pursuitModeIdx = (0..3).random()
                                currentScreen = "pursuit"
                            },
                            onNavigateToPursuitSelect = {
                                if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) {
                                    currentScreen = "pursuit_orbit_select"
                                } else {
                                    currentScreen = "home"
                                }
                            },
                            onNavigateToPursuitMode = { modeIdx ->
                                pursuitModeIdx = modeIdx
                                currentScreen = "pursuit"
                            },
                            onNavigateToExam = { currentScreen = "exam" }
                        )
                    }
                }
            }
        }
    }

    private fun startCameraResearch() {
        if (!BuildConfig.DEBUG) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
            !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, sessionModel.tr("camera_prepare"), Toast.LENGTH_LONG).show()
            return
        }
        try {
            startForegroundService(Intent().setClassName(this, "com.example.myapplication.service.EyeExerciseOverlayService"))
        } catch (_: RuntimeException) {
            Toast.makeText(this, sessionModel.tr("camera_start_failed"), Toast.LENGTH_LONG).show()
        }
    }
}
