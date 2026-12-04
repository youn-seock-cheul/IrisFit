package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.launch

@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit,
    onOpenCompanionGroup: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val scrollState = rememberScrollState()
    val isUnlocked = subscriptionState.isUnlocked

    // Dialog states for the 4 VIP toolkits
    var showAiChatDialog by remember { mutableStateOf(false) }
    var showFatigueReportDialog by remember { mutableStateOf(false) }
    var showCameraExamDialog by remember { mutableStateOf(false) }

    // Toolkit 1 states (Iris Buddy controls)
    var overlayEnabled by remember { mutableStateOf(true) }
    var aiTone by remember { mutableStateOf("friendly") } // friendly / calm

    // Toolkit 2 states (24h Report)
    var fatigueReportText by remember { mutableStateOf("") }
    var isGeneratingReport by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TAB HEADER
        Text(
            text = sessionModel.tr("pro_tab_title"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // =========================================================================
        // 1. TOP: SMART VIP MEMBERSHIP PASS CARD
        // =========================================================================
        val isDark = androidx.compose.foundation.isSystemInDarkTheme()
        val passContainerColor = when (subscriptionState.planType) {
            PlanType.FREE_TRIAL, PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> 
                if (isDark) Color(0xFF1B3B2B) else Color(0xFFE8F5E9)
            PlanType.EXPIRED, PlanType.FREE -> MaterialTheme.colorScheme.surfaceVariant
        }
        val passContentColor = when (subscriptionState.planType) {
            PlanType.FREE_TRIAL, PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> 
                if (isDark) Color(0xFFFFD700) else Color(0xFF1B5E20)
            PlanType.EXPIRED, PlanType.FREE -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val passBorderColor = when (subscriptionState.planType) {
            PlanType.FREE_TRIAL, PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> 
                if (isDark) Color(0xFF2E7D32) else Color(0xFF81C784)
            PlanType.EXPIRED, PlanType.FREE -> passContentColor.copy(alpha = 0.3f)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = passContainerColor),
            border = BorderStroke(1.dp, passBorderColor)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = passContentColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when (subscriptionState.planType) {
                                PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_title").format(subscriptionState.trialDaysRemaining)
                                PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_title")
                                PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_title")
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = passContentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = passContentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = when (subscriptionState.planType) {
                        PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_sub")
                        PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_sub").format("2026-12-31")
                        PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_sub")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = passContentColor.copy(alpha = 0.9f)
                )

                if (subscriptionState.planType == PlanType.FREE_TRIAL || subscriptionState.planType == PlanType.EXPIRED || subscriptionState.planType == PlanType.FREE) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = passContentColor, contentColor = passContainerColor)
                    ) {
                        Text(
                            text = if (subscriptionState.planType == PlanType.FREE_TRIAL) sessionModel.tr("pro_pass_subscribe_ahead") else sessionModel.tr("pro_pass_upgrade_btn"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // =========================================================================
        // 2. CENTER: 4 VIP PREMIUM TOOLKITS (2x2 CARD GRID)
        // =========================================================================
        Text(
            text = sessionModel.tr("pro_features_title"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        val toolkits = listOf(
            // ① AI Eye Friend (Iris Buddy)
            Triple(
                Triple(Icons.Rounded.AutoAwesome, sessionModel.tr("pro_toolkit_buddy_title"), sessionModel.tr("pro_toolkit_buddy_sub")),
                true
            ) {
                if (isUnlocked) showAiChatDialog = true else onOpenPaywall()
            },
            // ② 24h AI Eye Fatigue Report
            Triple(
                Triple(Icons.Rounded.Insights, sessionModel.tr("pro_toolkit_report_title"), sessionModel.tr("pro_toolkit_report_sub")),
                true
            ) {
                if (isUnlocked) {
                    showFatigueReportDialog = true
                    if (fatigueReportText.isBlank()) {
                        isGeneratingReport = true
                        scope.launch {
                            val stats = sessionModel.eyeBatteryStats
                            fatigueReportText = GeminiNanoCoachManager.generate24hFatigueReport(
                                context,
                                dangerMinutes = 45,
                                warningMinutes = 60,
                                cautionMinutes = 90,
                                optimalMinutes = 180,
                                currentBattery = stats.eyeHealthScore
                            )
                            isGeneratingReport = false
                        }
                    }
                } else {
                    onOpenPaywall()
                }
            },
            // ③ 40cm Optotype Change Archive
            Triple(
                Triple(Icons.Rounded.QueryStats, sessionModel.tr("pro_toolkit_archive_title"), sessionModel.tr("pro_toolkit_archive_sub")),
                true
            ) {
                if (isUnlocked) showCameraExamDialog = true else onOpenPaywall()
            },
            // ④ Companion Pro Family Management (Locked during Welcome Pro trial)
            Triple(
                Triple(Icons.Rounded.GroupAdd, sessionModel.tr("pro_toolkit_companion_title"), sessionModel.tr("pro_toolkit_companion_sub")),
                subscriptionState.planType == PlanType.FAMILY_HOST || subscriptionState.planType == PlanType.FAMILY_MEMBER
            ) {
                if (isUnlocked && (subscriptionState.planType == PlanType.FAMILY_HOST || subscriptionState.planType == PlanType.FAMILY_MEMBER)) {
                    onOpenCompanionGroup()
                } else if (subscriptionState.planType == PlanType.FREE_TRIAL) {
                    Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                } else {
                    onOpenPaywall()
                }
            }
        )

        toolkits.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { (meta, enabledState, onClick) ->
                    val (icon, title, sub) = meta
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onClick() },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (!isUnlocked || (!enabledState && subscriptionState.planType == PlanType.FREE_TRIAL)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (!isUnlocked) "PRO" else sessionModel.tr("pro_trial_locked_badge").take(10) + "..",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = sub,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowItems.size < 2) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // =========================================================================
    // DIALOGS FOR VIP TOOLKITS
    // =========================================================================

    // Toolkit ① AI Eye Friend (Iris Buddy) Control Dialog
    if (showAiChatDialog) {
        val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
        var ttsEnabled by remember { mutableStateOf(prefs.isTtsEnabled) }
        var currentTone by remember { mutableStateOf(prefs.aiTone) }

        AlertDialog(
            onDismissRequest = { showAiChatDialog = false },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(sessionModel.tr("pro_toolkit_buddy_title"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(sessionModel.tr("pro_toolkit_buddy_sub"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    // Overlay Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sessionModel.tr("pro_overlay_switch_label"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = overlayEnabled, onCheckedChange = { overlayEnabled = it })
                    }

                    // TTS Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sessionModel.tr("pro_tts_switch_label"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = ttsEnabled, onCheckedChange = { 
                            ttsEnabled = it
                            prefs.isTtsEnabled = it
                        })
                    }

                    // Tone selector
                    Text(sessionModel.tr("pro_tone_label"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentTone == "friendly",
                            onClick = { 
                                currentTone = "friendly"
                                prefs.aiTone = "friendly"
                            },
                            label = { Text(sessionModel.tr("pro_tone_friendly")) }
                        )
                        FilterChip(
                            selected = currentTone == "calm",
                            onClick = { 
                                currentTone = "calm"
                                prefs.aiTone = "calm"
                            },
                            label = { Text(sessionModel.tr("pro_tone_calm")) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAiChatDialog = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(sessionModel.tr("pro_open_chat_btn"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Toolkit ② 24h AI Eye Fatigue Deep Report Dialog
    if (showFatigueReportDialog) {
        AlertDialog(
            onDismissRequest = { showFatigueReportDialog = false },
            icon = { Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(sessionModel.tr("pro_report_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isGeneratingReport) {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Text(
                            text = fatigueReportText,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFatigueReportDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }

    // Toolkit ③ 40cm Optotype Change Archive Dialog (Camera Exam Dialog)
    if (showCameraExamDialog) {
        Dialog(
            onDismissRequest = { showCameraExamDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CameraEyeExamDialog(
                sessionModel = sessionModel,
                onDismiss = { showCameraExamDialog = false }
            )
        }
    }
}
