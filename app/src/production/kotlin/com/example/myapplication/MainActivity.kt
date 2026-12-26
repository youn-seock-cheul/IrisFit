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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.AnalyticsManager
import com.example.myapplication.data.AppFontScaleManager
import com.example.myapplication.reminder.ProcessStartReminderRecovery
import com.example.myapplication.session.EndSignalPlayer
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.ui.EyeExamScreen
import com.example.myapplication.ui.EyeGymGameScreen
import com.example.myapplication.ui.InAppUpdateManager
import com.example.myapplication.ui.MainScreen
import com.example.myapplication.ui.PaywallScreen
import com.example.myapplication.ui.PursuitOrbitSelectScreen
import com.example.myapplication.ui.SmoothPursuitGameScreen
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val sessionModel by lazy { ViewModelProvider(this)[GuidedSessionViewModel::class.java] }
    private val signalPlayer by lazy { EndSignalPlayer(this) }

    private var pendingCheerTabRequest by mutableStateOf(false)
    private var pendingScreenRoute by mutableStateOf<String?>(null)
    private var pendingRestLaunch by mutableStateOf(false)

    override fun attachBaseContext(newBase: android.content.Context) {
        val wrapped = com.example.myapplication.data.LanguageManager.wrapContext(newBase)
        super.attachBaseContext(wrapped)
    }

    override fun onResume() {
        super.onResume()
        sessionModel.onEndSignal = { mode ->
            if (!signalPlayer.play(mode)) Toast.makeText(
                this,
                sessionModel.tr("signal_limited"),
                Toast.LENGTH_SHORT
            ).show()
        }
        // activityResumed() already refreshes battery & health data cleanly once
        sessionModel.activityResumed()
        sessionModel.billingManager.queryPurchases()
        InAppUpdateManager.getInstance(this).resumeUpdate(this)
    }

    override fun onDestroy() {
        InAppUpdateManager.getInstance(this).unregisterListener()
        super.onDestroy()
    }

    override fun onPause() {
        // Pause session BEFORE clearing onEndSignal so any boundary tick still plays the end signal
        sessionModel.activityPaused()
        sessionModel.onEndSignal = null
        signalPlayer.stop()
        super.onPause()
    }

    override fun onStop() {
        sessionModel.activityStopped(isChangingConfigurations)
        super.onStop()
    }

    private fun handleIncomingIntent(intent: Intent?): Boolean {
        if (intent == null) return false

        // 1. Handle cross-phone cheer deep link (and consume intent.data so rotation never replays it)
        val uri = intent.data
        if (uri != null) {
            val isCheerLink = (uri.scheme == "irisfit" && uri.host == "cheer") ||
                ((uri.scheme == "https" || uri.scheme == "http") &&
                 (uri.host == "irisfit.app" || uri.host == "irisfit-c05e5.web.app" || uri.host == "irisfit-c05e5.firebaseapp.com") &&
                 uri.path?.startsWith("/cheer") == true)
            if (isCheerLink) {
                val fromHandle = uri.getQueryParameter("from")?.trim().orEmpty().take(32)
                val msg = uri.getQueryParameter("msg")?.trim().orEmpty().take(120)
                intent.data = null
                if (fromHandle.isNotBlank()) {
                    val received = com.example.myapplication.data.GlobalCheerManager.receiveIncomingDeepLinkCheer(
                        context = this,
                        fromHandle = fromHandle,
                        message = msg
                    )
                    if (received) {
                        pendingCheerTabRequest = true
                        Toast.makeText(
                            this,
                            sessionModel.tr("cheer_deeplink_received_fmt").format(fromHandle),
                            Toast.LENGTH_LONG
                        ).show()
                        return true
                    }
                }
            }
        }

        // 2. Handle notification target_screen & fatigue_action routing safely (consuming extras after read)
        val fatigueAction = intent.getStringExtra("fatigue_action")
        if (!fatigueAction.isNullOrBlank()) {
            intent.removeExtra("fatigue_action")
            when (fatigueAction) {
                "rest" -> {
                    pendingScreenRoute = "home"
                    pendingRestLaunch = true
                }
                "gym" -> pendingScreenRoute = "gym"
                "pursuit" -> pendingScreenRoute = "pursuit"
            }
            return true
        }

        // Consume clear_message_id without pre-acknowledging so the user can read and send a thanks reaction in Cheer Inbox.
        if (intent.hasExtra("clear_message_id")) {
            intent.removeExtra("clear_message_id")
        }

        val targetScreen = intent.getStringExtra("target_screen")
        if (!targetScreen.isNullOrBlank() && targetScreen != "home") {
            intent.removeExtra("target_screen")
            pendingScreenRoute = targetScreen
            return true
        }
        return false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        ProcessStartReminderRecovery.observe(this)
        AppFontScaleManager.init(this)
        com.example.myapplication.data.FirebaseCheerRepository.initialize(this)
        AnalyticsManager.setCustomKey("app_version", BuildConfig.VERSION_NAME)
        InAppUpdateManager.getInstance(this).checkForUpdate(this) {
            InAppUpdateManager.getInstance(this).completeUpdate()
        }

        // Note: POST_NOTIFICATIONS is requested contextually when enabling reminders instead of cold start
        val openedFromDeepLink = if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        } else {
            false
        }

        setContent {
            LaunchedEffect(sessionModel.colorToneError) {
                sessionModel.colorToneError?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show() }
            }
            val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
            val isProUnlocked = subscriptionState.isUnlocked
            val fontScaleStep by AppFontScaleManager.currentStep.collectAsState()
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, fontScaleStep) {
                Density(
                    density = baseDensity.density,
                    fontScale = (baseDensity.fontScale * fontScaleStep.multiplier).coerceIn(0.85f, 1.85f)
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MyApplicationTheme(colorTone = sessionModel.colorTone) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var currentScreen by rememberSaveable { mutableStateOf("home") }
                    var selectedTab by rememberSaveable { mutableIntStateOf(if (openedFromDeepLink && pendingCheerTabRequest) 2 else 0) }
                    var pursuitModeIdx by rememberSaveable { mutableIntStateOf(-1) }
                    var eyeGymModeIdx by rememberSaveable { mutableIntStateOf(-1) }
                    var showRootPaywall by rememberSaveable { mutableStateOf(false) }
                    var showReturningIntroSplash by rememberSaveable {
                        mutableStateOf(
                            isProUnlocked &&
                                !openedFromDeepLink &&
                                pendingScreenRoute == null &&
                                !pendingCheerTabRequest &&
                                !pendingRestLaunch
                        )
                    }

                    LaunchedEffect(pendingCheerTabRequest) {
                        if (pendingCheerTabRequest) {
                            showReturningIntroSplash = false
                            currentScreen = "home"
                            selectedTab = 2
                            pendingCheerTabRequest = false
                        }
                    }

                    LaunchedEffect(pendingScreenRoute) {
                        val route = pendingScreenRoute ?: return@LaunchedEffect
                        showReturningIntroSplash = false
                        pendingScreenRoute = null
                        when (route) {
                            "cheer" -> {
                                currentScreen = "home"
                                selectedTab = 2
                            }
                            "gym" -> {
                                eyeGymModeIdx = 0
                                currentScreen = "gym"
                            }
                            "pursuit" -> {
                                pursuitModeIdx = 0
                                currentScreen = "pursuit"
                            }
                            "exam" -> currentScreen = "exam"
                            else -> {
                                currentScreen = "home"
                                selectedTab = 0
                            }
                        }
                    }

                    LaunchedEffect(pendingRestLaunch, sessionModel.recordsReady) {
                        if (pendingRestLaunch && sessionModel.recordsReady && !sessionModel.busy) {
                            showReturningIntroSplash = false
                            pendingRestLaunch = false
                            sessionModel.prepare()
                        }
                    }

                    if (!isProUnlocked) {
                        // Full-Access Subscription Hard Gate (billing.md §2-3):
                        // New installs start with 60-day Google Play Free Trial; expired/unsubscribed users
                        // see the gate while preserving all existing data and Play-mandatory controls.
                        PaywallScreen(
                            sessionModel = sessionModel,
                            subscriptionState = subscriptionState,
                            onSubscribeClicked = { planKey ->
                                sessionModel.billingManager.launchSubscriptionFlow(this@MainActivity, planKey)
                            },
                            onSwitchToAnnualClicked = {
                                sessionModel.billingManager.launchPlanChangeFlow(
                                    this@MainActivity,
                                    com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY
                                )
                            },
                            onClose = {},
                            isHardGate = true
                        )
                    } else if (showReturningIntroSplash) {
                        com.example.myapplication.ui.ReturningUserIntroScreen(
                            sessionModel = sessionModel,
                            subscriptionState = subscriptionState,
                            onSubscribeClicked = { planKey ->
                                sessionModel.billingManager.launchSubscriptionFlow(this@MainActivity, planKey)
                            },
                            onSwitchToAnnualClicked = {
                                sessionModel.billingManager.launchPlanChangeFlow(
                                    this@MainActivity,
                                    com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY
                                )
                            },
                            onEnterHome = {
                                showReturningIntroSplash = false
                                currentScreen = "home"
                                selectedTab = 0
                            }
                        )
                    } else {
                    when (currentScreen) {
                        "exam" -> EyeExamScreen(
                            sessionModel = sessionModel,
                            onNavigateToGym = {
                                eyeGymModeIdx = -1
                                currentScreen = "gym"
                            },
                            onNavigateToPursuit = {
                                pursuitModeIdx = -1
                                currentScreen = "pursuit"
                            },
                            onBack = { currentScreen = "home" }
                        )
                        "gym" -> EyeGymGameScreen(
                            sessionModel = sessionModel,
                            initialMode = eyeGymModeIdx,
                            onBack = { currentScreen = "home" },
                            onGoHome = {
                                selectedTab = 0
                                currentScreen = "home"
                            },
                            onNavigateToExam = { currentScreen = "exam" },
                            onNavigateToPursuit = {
                                pursuitModeIdx = -1
                                currentScreen = "pursuit"
                            },
                            onGameCompleted = { id ->
                                sessionModel.completeWorkout(id, "eye_gym") {
                                    Toast.makeText(this, sessionModel.tr("workout_saved"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            isUnlocked = isProUnlocked,
                            onOpenPaywall = { showRootPaywall = true }
                        )
                        "pursuit" -> SmoothPursuitGameScreen(
                            sessionModel = sessionModel,
                            initialMode = pursuitModeIdx,
                            onBack = { currentScreen = "home" },
                            onGoHome = {
                                selectedTab = 0
                                currentScreen = "home"
                            },
                            onNavigateToExam = { currentScreen = "exam" },
                            onNavigateToGym = {
                                eyeGymModeIdx = -1
                                currentScreen = "gym"
                            },
                            onGameCompleted = { id ->
                                sessionModel.completeWorkout(id, "smooth_pursuit") {
                                    Toast.makeText(this, sessionModel.tr("workout_saved"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            isUnlocked = isProUnlocked,
                            onOpenPaywall = { showRootPaywall = true }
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
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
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
                                    eyeGymModeIdx = -1
                                    currentScreen = "gym"
                                } else {
                                    pursuitModeIdx = -1
                                    currentScreen = "pursuit"
                                }
                            },
                            onNavigateToPursuit = {
                                pursuitModeIdx = -1
                                currentScreen = "pursuit"
                            },
                            onNavigateToPursuitSelect = {
                                pursuitModeIdx = -1
                                currentScreen = "pursuit"
                            },
                            onNavigateToPursuitMode = { modeIdx ->
                                pursuitModeIdx = modeIdx
                                currentScreen = "pursuit"
                            },
                            onNavigateToExam = { currentScreen = "exam" }
                        )
                    }

                    if (showRootPaywall) {
                        PaywallScreen(
                            sessionModel = sessionModel,
                            subscriptionState = subscriptionState,
                            onSubscribeClicked = { planKey ->
                                sessionModel.billingManager.launchSubscriptionFlow(this@MainActivity, planKey)
                            },
                            onSwitchToAnnualClicked = {
                                sessionModel.billingManager.launchPlanChangeFlow(
                                    this@MainActivity,
                                    com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY
                                )
                            },
                            onClose = { showRootPaywall = false },
                            isHardGate = false
                        )
                    }
                    }
                }
            }
            }
        }
    }

    private fun startCameraResearch() {
        if (!BuildConfig.DEBUG) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
            !Settings.canDrawOverlays(this)
        ) {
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
