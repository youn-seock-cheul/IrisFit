package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

private data class MainNavDest(
    val index: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
    val labelKey: String
)

@Composable
fun MainScreen(
    sessionModel: GuidedSessionViewModel,
    selectedTab: Int? = null,
    onSelectTab: ((Int) -> Unit)? = null,
    onStartCameraSession: () -> Unit = {},
    onStopCameraSession: () -> Unit = {},
    onNavigateToExam: () -> Unit = {},
    onNavigateToGym: () -> Unit = {},
    onNavigateToGymMode: (Int) -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onNavigateToPursuitSelect: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onNavigateToWorkoutRandom: () -> Unit = {}
) {
    val context = LocalContext.current
    var internalSelectedTab by rememberSaveable { mutableIntStateOf(0) }
    val activeTab = selectedTab ?: internalSelectedTab
    fun updateTab(tab: Int) {
        if (onSelectTab != null) onSelectTab(tab) else internalSelectedTab = tab
    }

    var showPaywall by rememberSaveable { mutableStateOf(false) }
    val activity = context as? android.app.Activity
    var showAiBuddyChat by rememberSaveable { mutableStateOf(false) }
    var showSmartEyeCheck by rememberSaveable { mutableStateOf(false) }
    var showQuickProfile by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = com.example.myapplication.data.PreferencesManager(context)
        if (!prefs.isOnboardingCompleted) {
            prefs.isOnboardingCompleted = true
        }
    }

    val destinations = remember {
        listOf(
            MainNavDest(0, R.drawable.ic_ms_home, R.drawable.ic_ms_home_fill, "nav_home"),
            MainNavDest(1, R.drawable.ic_ms_visibility, R.drawable.ic_ms_visibility_fill, "nav_gym"),
            MainNavDest(2, R.drawable.ic_ms_snowflake, R.drawable.ic_ms_snowflake, "nav_cheer"),
            MainNavDest(3, R.drawable.ic_ms_workspace_premium, R.drawable.ic_ms_workspace_premium, "nav_pro_lounge"),
            MainNavDest(4, R.drawable.ic_ms_settings, R.drawable.ic_ms_settings_fill, "nav_settings")
        )
    }

    CompositionLocalProvider(LocalQuickProfileLauncher provides { showQuickProfile = true }) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth)
        val useRail = metrics.useNavigationRail
        val isNarrow = metrics.sizeClass == IrisScreenSizeClass.NARROW

        val tabContent: @Composable (Modifier) -> Unit = { contentMod ->
            Box(modifier = contentMod) {
                val tabModifier = Modifier.fillMaxSize()
                when (activeTab) {
                    0 -> WellnessHomeTab(
                        sessionModel = sessionModel,
                        modifier = tabModifier,
                        onNavigateToGym = { modeIdx ->
                            if (sessionModel.entitlementManager.isFocusShiftUnlocked() || modeIdx <= 0) {
                                if (modeIdx >= 0) onNavigateToGymMode(modeIdx) else onNavigateToGym()
                            } else {
                                showPaywall = true
                            }
                        },
                        onNavigateToPursuit = {
                            onNavigateToPursuit()
                        },
                        onNavigateToPursuitSelect = {
                            onNavigateToPursuit()
                        },
                        onNavigateToPursuitMode = { modeIdx ->
                            if (sessionModel.entitlementManager.isSmoothPursuitUnlocked() || modeIdx <= 0) {
                                onNavigateToPursuitMode(modeIdx)
                            } else {
                                showPaywall = true
                            }
                        },
                        onOpenPaywall = { showPaywall = true }
                    )
                    1 -> GymAndExamTab(
                        sessionModel = sessionModel,
                        modifier = tabModifier,
                        onNavigateToGym = { modeIdx ->
                            if (sessionModel.entitlementManager.isFocusShiftUnlocked() || modeIdx <= 0) {
                                if (modeIdx >= 0) onNavigateToGymMode(modeIdx) else onNavigateToGym()
                            } else {
                                showPaywall = true
                            }
                        },
                        onNavigateToPursuitMode = { modeIdx ->
                            if (sessionModel.entitlementManager.isSmoothPursuitUnlocked() || modeIdx <= 0) {
                                if (modeIdx >= 0) onNavigateToPursuitMode(modeIdx) else onNavigateToPursuit()
                            } else {
                                showPaywall = true
                            }
                        },
                        onNavigateToExam = onNavigateToExam,
                        onOpenPaywall = { showPaywall = true }
                    )
                    2 -> CheerTab(
                        sessionModel = sessionModel,
                        modifier = tabModifier,
                        onOpenPaywall = { showPaywall = true },
                        onStartEyeHabit = {
                            updateTab(0)
                            if (sessionModel.recordsReady && !sessionModel.busy) {
                                sessionModel.prepare()
                            }
                        }
                    )
                    3 -> ProSubscriptionTab(
                        sessionModel = sessionModel,
                        modifier = tabModifier,
                        onOpenPaywall = { showPaywall = true },
                        onOpenAiCoach = { showAiBuddyChat = true },
                        onOpenSmartEyeCheck = { showSmartEyeCheck = true }
                    )
                    4 -> SettingsTab(
                        sessionModel = sessionModel,
                        modifier = tabModifier,
                        onOpenPaywall = { showPaywall = true }
                    )
                }

                // Living Companion Floating Iris Coach "Lumi"
                IrisBuddyFloatingView(
                    sessionModel = sessionModel,
                    onOpenChat = { showAiBuddyChat = true }
                )
            }
        }

        if (useRail) {
            // Galaxy Z Fold Unfolded / Tablet adaptive NavigationRail layout
            Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.5f))
                        destinations.forEach { dest ->
                            val label = sessionModel.tr(dest.labelKey)
                            NavigationRailItem(
                                selected = activeTab == dest.index,
                                onClick = { updateTab(dest.index) },
                                icon = {
                                    Icon(
                                        painter = painterResource(id = if (activeTab == dest.index) dest.selectedIcon else dest.icon),
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    androidx.compose.material3.VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    tabContent(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            // S26 / S26+ / Ultra / Z Fold Cover adaptive Bottom NavigationBar
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { dest ->
                            IrisNavItem(
                                selected = activeTab == dest.index,
                                icon = dest.icon,
                                selectedIcon = dest.selectedIcon,
                                label = sessionModel.tr(dest.labelKey),
                                compact = isNarrow
                            ) { updateTab(dest.index) }
                        }
                    }
                }
            ) { innerPadding ->
                tabContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }
    }
    }

    if (showQuickProfile) {
        IrisQuickProfileDialog(
            sessionModel = sessionModel,
            onOpenPaywall = { showPaywall = true },
            onNavigateToCheer = { updateTab(2) },
            onDismiss = { showQuickProfile = false }
        )
    }

    if (showAiBuddyChat) {
        AiCoachBottomSheet(
            sessionModel = sessionModel,
            currentFatigueScore = sessionModel.eyeBatteryStats.eyeHealthScore,
            lang = sessionModel.currentLang,
            onStartRest = {
                showAiBuddyChat = false
                updateTab(0)
                if (sessionModel.recordsReady && !sessionModel.busy) {
                    sessionModel.prepare()
                }
            },
            onNavigateToGym = { modeIdx ->
                showAiBuddyChat = false
                if (sessionModel.entitlementManager.isFocusShiftUnlocked() || modeIdx <= 0) {
                    if (modeIdx >= 0) onNavigateToGymMode(modeIdx) else onNavigateToGym()
                } else {
                    showPaywall = true
                }
            },
            onNavigateToPursuit = {
                showAiBuddyChat = false
                if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) onNavigateToPursuit() else showPaywall = true
            },
            onOpenEyeClarityCheck = {
                showAiBuddyChat = false
                showSmartEyeCheck = true
            },
            onOpenCheerTab = {
                showAiBuddyChat = false
                updateTab(2)
            },
            onOpenQuickProfile = {
                showAiBuddyChat = false
                showQuickProfile = true
            },
            onOpenPaywall = {
                showAiBuddyChat = false
                showPaywall = true
            },
            onDismiss = { showAiBuddyChat = false }
        )
    }

    if (showSmartEyeCheck) {
        SmartDistanceEyeCheckDialog(
            sessionModel = sessionModel,
            onDismiss = { showSmartEyeCheck = false }
        )
    }

    if (showPaywall) {
        val state by sessionModel.entitlementManager.subscriptionState.collectAsState()
        Dialog(
            onDismissRequest = { showPaywall = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            PaywallScreen(
                sessionModel = sessionModel,
                subscriptionState = state,
                onSubscribeClicked = { productId ->
                    activity?.let { sessionModel.billingManager.launchSubscriptionFlow(it, productId) }
                },
                onClose = { showPaywall = false }
            )
        }
    }
}

@Composable
private fun RowScope.IrisNavItem(
    selected: Boolean,
    @DrawableRes icon: Int,
    @DrawableRes selectedIcon: Int,
    label: String,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(id = if (selected) selectedIcon else icon),
                contentDescription = label,
                modifier = Modifier.size(if (compact) 20.dp else 23.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
fun BetaNoticeDialog(sessionModel: GuidedSessionViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_ms_info), contentDescription = null) },
        title = { Text(text = sessionModel.tr("beta_notice_title"), fontWeight = FontWeight.Bold) },
        text = { Text(text = sessionModel.tr("beta_notice_body")) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(sessionModel.tr("btn_ok")) }
        }
    )
}
