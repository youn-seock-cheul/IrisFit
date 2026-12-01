package com.example.myapplication.ui

import android.Manifest
import androidx.compose.foundation.layout.RowScope
import androidx.annotation.DrawableRes
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.HealthConnectManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.EyeBatteryCalculator
import com.example.myapplication.ui.theme.LegacyBatteryTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun MainScreen(
    sessionModel: GuidedSessionViewModel,
    onStartCameraSession: () -> Unit,
    onStopCameraSession: () -> Unit,
    onNavigateToExam: () -> Unit,
    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuit: () -> Unit,
    onNavigateToPursuitSelect: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onNavigateToPursuitRandom: () -> Unit = onNavigateToPursuit,
    onNavigateToWorkoutRandom: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showPaywall by remember { mutableStateOf(false) }
    var showCompanionGroup by remember { mutableStateOf(false) }
    var isOnboardingCompleted by remember {
        mutableStateOf(com.example.myapplication.data.PreferencesManager(context).isOnboardingCompleted)
    }
    val activity = context as? android.app.Activity

    if (!isOnboardingCompleted) {
        OnboardingScreen(
            sessionModel = sessionModel,
            onOnboardingFinished = { isOnboardingCompleted = true }
        )
    } else {
        Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                IrisNavItem(selectedTab == 0, R.drawable.ic_ms_home, R.drawable.ic_ms_home_fill, sessionModel.tr("nav_home")) { selectedTab = 0 }
                IrisNavItem(selectedTab == 1, R.drawable.ic_ms_visibility, R.drawable.ic_ms_visibility_fill, sessionModel.tr("nav_gym")) { selectedTab = 1 }
                IrisNavItem(selectedTab == 2, R.drawable.ic_ms_snowflake, R.drawable.ic_ms_snowflake, sessionModel.tr("nav_cheer")) { selectedTab = 2 }
                IrisNavItem(selectedTab == 3, R.drawable.ic_ms_workspace_premium, R.drawable.ic_ms_workspace_premium, sessionModel.tr("nav_pro_lounge")) { selectedTab = 3 }
                IrisNavItem(selectedTab == 4, R.drawable.ic_ms_settings, R.drawable.ic_ms_settings_fill, sessionModel.tr("nav_settings")) { selectedTab = 4 }
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.fillMaxSize().padding(innerPadding)
        when (selectedTab) {
            0 -> WellnessHomeTab(
                sessionModel = sessionModel,
                modifier = modifier,
                onNavigateToGym = {
                    if (sessionModel.entitlementManager.isFocusShiftUnlocked()) onNavigateToGym(0) else showPaywall = true
                },
                onNavigateToPursuitSelect = {
                    if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) {
                        onNavigateToPursuitSelect()
                    } else showPaywall = true
                },
                onNavigateToPursuitMode = onNavigateToPursuitMode,
                onOpenPaywall = { showPaywall = true }
            )
            1 -> GymAndExamTab(
                sessionModel = sessionModel,
                modifier = modifier,
                onNavigateToGym = onNavigateToGym,
                onNavigateToPursuitMode = onNavigateToPursuitMode,
                onNavigateToExam = onNavigateToExam,
                onOpenPaywall = { showPaywall = true }
            )
            2 -> CheerTab(
                sessionModel = sessionModel,
                modifier = modifier
            )
            3 -> ProSubscriptionTab(
                sessionModel = sessionModel,
                modifier = modifier,
                onOpenPaywall = { showPaywall = true },
                onOpenCompanionGroup = { showCompanionGroup = true }
            )
            4 -> SettingsTab(
                sessionModel = sessionModel,
                modifier = modifier,
                onOpenPaywall = { showPaywall = true },
                onOpenCompanionGroup = { showCompanionGroup = true }
            )
        }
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
                onOpenCompanionGroupClicked = {
                    showPaywall = false
                    showCompanionGroup = true
                },
                onClose = { showPaywall = false }
            )
        }
    }

    if (showCompanionGroup) {
        val subState by sessionModel.entitlementManager.subscriptionState.collectAsState()
        Dialog(
            onDismissRequest = { showCompanionGroup = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CompanionGroupScreen(
                companionGroupManager = sessionModel.companionGroupManager,
                lang = sessionModel.currentLang,
                isProHost = subState.planType == com.example.myapplication.model.PlanType.FAMILY_HOST,
                onOpenPaywall = { showPaywall = true },
                onBack = { showCompanionGroup = false }
            )
        }
    }
    }
}

@Composable
private fun RowScope.IrisNavItem(
    selected: Boolean,
    @DrawableRes icon: Int,
    @DrawableRes selectedIcon: Int,
    label: String,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(id = if (selected) selectedIcon else icon),
                contentDescription = label,
                modifier = Modifier.size(24.dp)
            )
        },
        label = { Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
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

@Composable
fun CommunityCheerCard(sessionModel: GuidedSessionViewModel) {
    var showBetaNoticeDialog by remember { mutableStateOf(false) }

    if (showBetaNoticeDialog) {
        BetaNoticeDialog(sessionModel) { showBetaNoticeDialog = false }
    }

    IrisCard {
        IrisCardHeader(
            icon = R.drawable.ic_ms_flag,
            title = sessionModel.tr("cheer_card_title"),
            subtitle = sessionModel.tr("cheer_card_sub"),
            badge = sessionModel.tr("badge_beta")
        )
        IrisBodyText(sessionModel.tr("cheer_card_body"))
        IrisPrimaryButton(
            text = sessionModel.tr("cheer_card_btn"),
            icon = R.drawable.ic_ms_notifications,
            onClick = { showBetaNoticeDialog = true }
        )
    }
}

@Composable
private fun GoalRow(
    sessionModel: GuidedSessionViewModel,
    @DrawableRes icon: Int,
    title: String,
    detail: String,
    reached: Boolean,
    available: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!available) {
            IrisPill(sessionModel.tr("goal_unavailable"))
        } else if (reached) {
            IrisPill(sessionModel.tr("goal_achieved"), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
        } else {
            IrisPill(sessionModel.tr("goal_progress"))
        }
    }
}



@Composable
fun EyeComfortSettingsTab(sessionModel: GuidedSessionViewModel, modifier: Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IrisScreenHeader(sessionModel.tr("eye_comfort_title"), sessionModel.tr("eye_comfort_desc"))

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_light_mode,
                title = sessionModel.tr("eye_comfort_card_title")
            )
            IrisBodyText(sessionModel.tr("eye_comfort_card_desc"))
            IrisPrimaryButton(
                text = sessionModel.tr("eye_comfort_open_settings"),
                icon = R.drawable.ic_ms_arrow_forward,
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            sessionModel.tr("eye_comfort_open_failed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    }
}

@Composable
fun AiCoachTab(sessionModel: GuidedSessionViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showUsageDisclosureDialog by remember { mutableStateOf(false) }

    val initialQueryResult = ScreenTimeManager.queryTodayScreenTime(context)
    var hasPermission by remember { mutableStateOf(initialQueryResult is com.example.myapplication.data.ScreenTimeQueryResult.Success) }
    var realMinutes by remember { mutableIntStateOf((initialQueryResult as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0) }

    LaunchedEffect(Unit) {
        while (true) {
            val res = ScreenTimeManager.queryTodayScreenTime(context)
            hasPermission = res is com.example.myapplication.data.ScreenTimeQueryResult.Success
            realMinutes = (res as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0
            delay(60_000L)
        }
    }

    val hours = realMinutes / 60
    val mins = realMinutes % 60
    val formattedTime = if (hasPermission) "${hours}시간 ${mins}분" else sessionModel.tr("미측정")

    val actualRests = sessionModel.todayRestCount

    val batteryScore = sessionModel.eyeBatteryStats.eyeHealthScore

    Column(
        modifier = modifier.padding(20.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sessionModel.tr("ai_title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PRO", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(sessionModel.tr("ai_desc"))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI 코치 (검토 중)", fontWeight = FontWeight.Bold)
                Text(sessionModel.tr("privacy_ai"), fontSize = 13.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(sessionModel.tr("ai_analysis_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sessionModel.tr("ai_screen_time"), color = Color.Gray)
                    Text(formattedTime, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sessionModel.tr("ai_battery_remain"), color = Color.Gray)
                    val batteryScoreText = if (hasPermission && batteryScore >= 0) {
                        "${batteryScore}% (${sessionModel.tr(sessionModel.eyeBatteryStats.fatigueStatus.labelKey)})"
                    } else {
                        sessionModel.tr("screen_time_unmeasured")
                    }
                    Text(batteryScoreText, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sessionModel.tr("ai_compliance"), color = Color.Gray)
                    Text("${actualRests}회", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                if (!hasPermission) {
                    Text(
                        sessionModel.tr("screen_time_unmeasured"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(onClick = {
                        showUsageDisclosureDialog = true
                    }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(sessionModel.tr("ai_permission_btn"))
                    }
                }
            }
        }

        if (showUsageDisclosureDialog) {
            UsageAccessDisclosureDialog(
                sessionModel = sessionModel,
                onDismiss = { showUsageDisclosureDialog = false },
                onOpenSettings = {
                    showUsageDisclosureDialog = false
                    ScreenTimeManager.openUsageStatsSettings(context)
                }
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(sessionModel.tr("IrisFit PRO 차세대 유료 플랜 혜택"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(sessionModel.tr("pro_demo_status"), style = MaterialTheme.typography.bodySmall)
                Text(sessionModel.tr("안구 훈련(Eye Care) 기능 기반의 독보적인 프리미엄 혜택:"))

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sessionModel.tr("1. Gaze-Nav 시선 스크롤 지도"), fontWeight = FontWeight.Bold)
                        Text(sessionModel.tr("손대지 않고 눈동자 이동만으로 지도 스크롤 & 확대/축소"), fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sessionModel.tr("2. Eye-Blink 힐링 사운드"), fontWeight = FontWeight.Bold)
                        Text(sessionModel.tr("내 깜빡임 주기와 동기화되어 안구 근육을 이완시키는 오디오"), fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sessionModel.tr("3. Gaze-AI 머무름 감지 요약"), fontWeight = FontWeight.Bold)
                        Text(sessionModel.tr("오랫동안 쳐다보는 화면 영역을 LLM이 실시간 감지 및 브리핑"), fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(sessionModel.tr("pro_unavailable"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

}



@Composable
fun PlanStatusBadge(
    sessionModel: GuidedSessionViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val (label, containerColor, contentColor, icon) = when (state.planType) {
        com.example.myapplication.model.PlanType.FAMILY_HOST -> 
            BadgeInfo(sessionModel.tr("badge_plan_host"), Color(0xFFFBC02D), Color(0xFF212121), Icons.Default.Star)
        com.example.myapplication.model.PlanType.FAMILY_MEMBER -> 
            BadgeInfo(sessionModel.tr("badge_plan_member"), Color(0xFF0288D1), Color.White, Icons.Default.Group)
        com.example.myapplication.model.PlanType.FREE_TRIAL -> 
            BadgeInfo(sessionModel.tr("badge_plan_trial").format(state.trialDaysRemaining), Color(0xFF2E7D32), Color.White, Icons.Default.Schedule)
        com.example.myapplication.model.PlanType.EXPIRED, com.example.myapplication.model.PlanType.FREE -> 
            BadgeInfo(sessionModel.tr("badge_plan_free"), Color(0xFF616161), Color.White, Icons.Default.Lock)
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private data class BadgeInfo(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)


