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
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.example.myapplication.session.LocalDataDeleteSelection
import com.example.myapplication.session.EyeBatteryCalculator
import com.example.myapplication.ui.theme.LegacyBatteryTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier,
    onOpenPaywall: () -> Unit = {},
    onNavigateToHome: () -> Unit = {}
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showColorToneDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showHealthConnectDisclosure by remember { mutableStateOf(false) }
    var showHealthConnectDeniedDialog by remember { mutableStateOf(false) }
    var tooltipKeyPrefix by remember { mutableStateOf<String?>(null) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var showAdminPasswordDialog by remember { mutableStateOf(false) }
    var showAdminControlTowerDialog by remember { mutableStateOf(false) }
    var showOnboardingSwipePreview by remember { mutableStateOf(false) }
    var showBugReportDialog by remember { mutableStateOf(false) }
    var bugReportScreen by remember { mutableStateOf("SettingsTab") }
    var bugReportInitialMemo by remember { mutableStateOf("") }
    var googleAuthError by remember { mutableStateOf<String?>(null) }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        HealthConnectManager.permissionRequestContract()
    ) { granted ->
        if (HealthConnectManager.hasAnyPermission(granted)) {
            sessionModel.updateHealthConnectEnabled(true)
        } else {
            sessionModel.updateHealthConnectEnabled(false)
            showHealthConnectDeniedDialog = true
        }
    }

    val currentLangCode = sessionModel.currentLang
    val savedLangPref = remember(currentLangCode) {
        com.example.myapplication.data.repository.UserPreferencesRepository.getSelectedLanguage(context)
    }
    val currentLangLabel = when (savedLangPref) {
        "ko" -> "한국어"
        "en" -> "English"
        "ja" -> "日本語"
        "es" -> "Español"
        "zh" -> "中文"
        "fr" -> "Français"
        else -> sessionModel.tr("settings_lang_auto")
    }
    val hasUsageAccess = remember(sessionModel.screenTimeResult) {
        ScreenTimeManager.hasUsageStatsPermission(context)
    }
    var showUsageDisclosureDialog by remember { mutableStateOf(false) }

    IrisAdaptiveScrollContainer(
        modifier = modifier
    ) { _ ->
        IrisScreenHeader(sessionModel.tr("settings_header"))

        val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
        var googleEmail by remember { mutableStateOf(com.example.myapplication.data.GoogleAuthManager.currentGoogleEmail()) }
        var isGoogleLinked by remember { mutableStateOf(com.example.myapplication.data.GoogleAuthManager.isGoogleSignedIn()) }
        var showGoogleSwitchDialog by remember { mutableStateOf(false) }

        fun launchGoogleSignIn() {
            val activity = context as? android.app.Activity ?: return
            com.example.myapplication.data.GoogleAuthManager.signInWithGoogle(activity) { success, user, err ->
                if (success && user != null) {
                    googleAuthError = null
                    googleEmail = com.example.myapplication.data.GoogleAuthManager.currentGoogleEmail() ?: user.email
                    isGoogleLinked = com.example.myapplication.data.GoogleAuthManager.isGoogleSignedIn()
                    com.example.myapplication.billing.FirebaseSubscriptionRepository.startObservingForCurrentUser(
                        context,
                        sessionModel.entitlementManager
                    )
                    sessionModel.billingManager.queryPurchases()
                } else if (!err.isNullOrBlank()) {
                    googleAuthError = err
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Top Membership, Google Account & Renewal Notice Card (billing.md §2 & §4)
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("pro_status_header"),
                subtitle = when (subscriptionState.status) {
                    com.example.myapplication.model.SubscriptionStatus.TRIAL ->
                        sessionModel.tr("sub_status_trial_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
                    com.example.myapplication.model.SubscriptionStatus.ACTIVE ->
                        if (subscriptionState.activeBasePlanId == com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY) {
                            sessionModel.tr("sub_status_active_yearly")
                        } else {
                            sessionModel.tr("sub_status_active_monthly")
                        }
                    com.example.myapplication.model.SubscriptionStatus.CANCELED ->
                        sessionModel.tr("sub_status_canceled_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
                    com.example.myapplication.model.SubscriptionStatus.BILLING_RETRY ->
                        sessionModel.tr("sub_status_billing_retry")
                    com.example.myapplication.model.SubscriptionStatus.REFUNDED ->
                        sessionModel.tr("sub_status_refunded")
                    com.example.myapplication.model.SubscriptionStatus.EXPIRED ->
                        sessionModel.tr("sub_status_expired")
                    com.example.myapplication.model.SubscriptionStatus.NONE ->
                        sessionModel.tr("sub_status_none")
                },
                onClick = { onOpenPaywall() },
                trailing = { PlanStatusBadge(sessionModel = sessionModel, onClick = onOpenPaywall) }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_shield,
                title = sessionModel.tr("settings_google_account_title"),
                subtitle = if (isGoogleLinked && !googleEmail.isNullOrBlank()) {
                    sessionModel.tr("settings_google_connected_sub_fmt").format(googleEmail)
                } else {
                    sessionModel.tr("settings_google_disconnected_sub")
                },
                onClick = {
                    if (isGoogleLinked && !googleEmail.isNullOrBlank()) {
                        showGoogleSwitchDialog = true
                    } else {
                        launchGoogleSignIn()
                    }
                },
                trailing = { IrisChevron() }
            )
            if (showGoogleSwitchDialog) {
                GoogleAccountSwitchDialog(
                    sessionModel = sessionModel,
                    googleEmail = googleEmail,
                    onDismiss = { showGoogleSwitchDialog = false },
                    onConfirm = {
                        showGoogleSwitchDialog = false
                        launchGoogleSignIn()
                    }
                )
            }
            if (!googleAuthError.isNullOrBlank()) {
                IrisRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "계정 연결 오류: $googleAuthError",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            bugReportScreen = "SettingsTab / GoogleAuth"
                            bugReportInitialMemo = "Google 계정 연결 오류: $googleAuthError"
                            showBugReportDialog = true
                        }
                    ) {
                        Text("오류 내용 보내기", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_notifications,
                title = sessionModel.tr("settings_renewal_notice_title"),
                subtitle = sessionModel.tr("settings_renewal_notice_sub"),
                onClick = {
                    com.example.myapplication.billing.BillingManager.openPlaySubscriptionManagement(context)
                },
                trailing = { IrisChevron() }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_noti"))
        IrisSettingsGroup {
            CareReminderSettings(
                lang = currentLangCode,
                isUnlocked = true,
                onOpenPaywall = onOpenPaywall
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_notifications,
                title = sessionModel.tr("settings_sys_notif_sound_title"),
                subtitle = sessionModel.tr("settings_sys_notif_sound_desc"),
                onClick = {
                    com.example.myapplication.data.GlobalCheerManager.openNotificationChannelSettings(context)
                },
                trailing = { IrisChevron() }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_general"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_translate,
                title = sessionModel.tr("settings_lang_title"),
                subtitle = sessionModel.tr("settings_lang_sub").format(currentLangLabel),
                onClick = { showLanguageDialog = true },
                trailing = { IrisTrailingText(currentLangLabel) }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("settings_feedback_title"),
                subtitle = sessionModel.tr("settings_feedback_sub"),
                onClick = {
                    com.example.myapplication.data.ErrorReportManager.reportError(
                        context,
                        where = "SettingsTab",
                        what = "UserFeedback_TK611880",
                        how = "User clicked Send Feedback in Settings",
                        why = "User requested support / feedback via Gmail channel"
                    )
                    Toast.makeText(context, sessionModel.tr(
                        if (currentLangCode == "ko") "의견이 성공적으로 접수되었습니다. 감사합니다!"
                        else "Feedback submitted successfully. Thank you!"
                    ), Toast.LENGTH_SHORT).show()
                },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_visibility,
                title = sessionModel.tr("usage_access_settings_row_title"),
                subtitle = sessionModel.tr(if (hasUsageAccess) "usage_access_status_granted" else "usage_access_status_needed"),
                onClick = {
                    if (hasUsageAccess) {
                        ScreenTimeManager.openUsageStatsSettings(context)
                    } else {
                        showUsageDisclosureDialog = true
                    }
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        androidx.compose.material3.IconButton(
                            onClick = { tooltipKeyPrefix = "settings_usage_tooltip" },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = sessionModel.tr("settings_usage_tooltip_title"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IrisChevron()
                    }
                }
            )
            val showHealthConnectSetting = false
            if (showHealthConnectSetting) {
            IrisRowDivider()
            val isHealthConnectUnlocked = sessionModel.entitlementManager.isHealthConnectUnlocked()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_battery_saver,
                title = sessionModel.tr("health_connect_settings_title"),
                subtitle = sessionModel.tr("health_connect_settings_desc"),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.material3.IconButton(
                            onClick = { tooltipKeyPrefix = "settings_health_tooltip" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = sessionModel.tr("settings_health_tooltip_title"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!isHealthConnectUnlocked) {
                            IrisPill("PRO")
                        }
                        Switch(
                            checked = sessionModel.healthConnectEnabled,
                            onCheckedChange = { enabled ->
                                if (!isHealthConnectUnlocked) {
                                    Toast.makeText(context, sessionModel.tr("health_connect_pro_only_toast"), Toast.LENGTH_SHORT).show()
                                    onOpenPaywall()
                                } else if (!enabled) {
                                    sessionModel.updateHealthConnectEnabled(false)
                                } else if (HealthConnectManager.isAvailable(context)) {
                                    showHealthConnectDisclosure = true
                                } else {
                                    Toast.makeText(context, sessionModel.tr("health_connect_unavailable"), Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    }
                }
            )
            }
            IrisRowDivider()
            val outingRunning by com.example.myapplication.service.IrisBuddyOverlayService.isRunning.collectAsState()
            var outingEnabled by remember(outingRunning) {
                mutableStateOf(
                    outingRunning || (
                        com.example.myapplication.data.PreferencesManager(context).isLumiOutingEnabled &&
                            com.example.myapplication.service.IrisBuddyOverlayService.canDrawOverlays(context)
                        )
                )
            }
            IrisSettingsRow(
                icon = R.drawable.ic_ms_visibility,
                title = sessionModel.tr("lumi_outing_toggle_title"),
                subtitle = sessionModel.tr("lumi_outing_toggle_desc"),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.material3.IconButton(
                            onClick = { tooltipKeyPrefix = "settings_outing_tooltip" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = sessionModel.tr("settings_outing_tooltip_title"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Switch(
                            checked = outingEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (com.example.myapplication.service.IrisBuddyOverlayService.canDrawOverlays(context)) {
                                    com.example.myapplication.service.IrisBuddyOverlayService.start(context)
                                    outingEnabled = true
                                    Toast.makeText(context, sessionModel.tr("lumi_outing_started_toast"), Toast.LENGTH_SHORT).show()
                                } else {
                                    outingEnabled = false
                                    Toast.makeText(context, sessionModel.tr("lumi_outing_perm_needed_toast"), Toast.LENGTH_LONG).show()
                                    com.example.myapplication.service.IrisBuddyOverlayService.openOverlayPermissionSettings(context)
                                }
                            } else {
                                com.example.myapplication.service.IrisBuddyOverlayService.stop(context)
                                outingEnabled = false
                                Toast.makeText(context, sessionModel.tr("lumi_outing_stopped_toast"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    }
                }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_light_mode,
                title = sessionModel.tr("settings_color_tone"),
                subtitle = sessionModel.tr(sessionModel.colorTone.labelKey),
                onClick = { showColorToneDialog = true },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_shield,
                title = sessionModel.tr("eye_comfort_card_title"),
                subtitle = sessionModel.tr("eye_comfort_open_settings"),
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, sessionModel.tr("eye_comfort_open_failed"), Toast.LENGTH_SHORT).show()
                    }
                },
                trailing = { IrisChevron() }
            )
        }



        IrisSectionLabel(sessionModel.tr("settings_section_support"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_star,
                title = sessionModel.tr("settings_replay_guide_title"),
                subtitle = sessionModel.tr("settings_replay_guide_sub"),
                onClick = { showOnboardingSwipePreview = true },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_mail,
                title = sessionModel.tr("settings_feedback_title"),
                subtitle = sessionModel.tr("settings_feedback_sub"),
                onClick = {
                    if (!com.example.myapplication.data.AppReportSender.launchFeedbackEmailWithCompressedLog(context)) {
                        Toast.makeText(context, sessionModel.tr("settings_feedback_no_app"), Toast.LENGTH_LONG).show()
                    }
                },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_info,
                title = "오류 / 버그 제보하기",
                subtitle = "앱 진단 로그와 함께 개발팀에 바로 전달",
                onClick = {
                    bugReportScreen = "SettingsTab"
                    bugReportInitialMemo = ""
                    showBugReportDialog = true
                },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_privacy_tip,
                title = sessionModel.tr("settings_privacy_row"),
                onClick = { showPrivacyDialog = true },
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_info,
                title = sessionModel.tr("settings_version_row"),
                subtitle = sessionModel.tr("settings_version_release_sub"),
                onClick = if (com.example.myapplication.BuildConfig.DEBUG) {
                    {
                        versionTapCount++
                        if (versionTapCount >= 5) {
                            versionTapCount = 0
                            showAdminPasswordDialog = true
                        }
                    }
                } else {
                    null
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IrisTrailingText("v${com.example.myapplication.BuildConfig.VERSION_NAME}")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "(${com.example.myapplication.BuildConfig.VERSION_CODE})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            )
        }

        tooltipKeyPrefix?.let { prefix ->
            AlertDialog(
                onDismissRequest = { tooltipKeyPrefix = null },
                title = { Text(sessionModel.tr("${prefix}_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                text = { Text(sessionModel.tr("${prefix}_body"), fontSize = 13.sp, lineHeight = 19.sp) },
                confirmButton = {
                    TextButton(onClick = { tooltipKeyPrefix = null }) {
                        Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_data"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_delete,
                title = sessionModel.tr("settings_delete_btn"),
                subtitle = sessionModel.tr("settings_delete_sub"),
                destructive = true,
                onClick = { showDeleteDialog = true },
                trailing = { IrisChevron() }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showBugReportDialog) {
        BugReportDialog(
            currentScreen = bugReportScreen,
            initialFeedback = bugReportInitialMemo,
            onDismiss = { showBugReportDialog = false }
        )
    }

    if (showColorToneDialog) {
        ColorToneDialog(
            model = sessionModel,
            onDismiss = { showColorToneDialog = false },
            onOpenPaywall = {
                showColorToneDialog = false
                onOpenPaywall()
            }
        )
    }
    if (showLanguageDialog) {
        val options = listOf(
            "" to sessionModel.tr("settings_lang_auto"),
            "ko" to "한국어",
            "en" to "English",
            "ja" to "日本語",
            "es" to "Español",
            "zh" to "中文",
            "fr" to "Français"
        )
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(sessionModel.tr("settings_lang_title"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (code, label) ->
                        val selected = savedLangPref == code
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sessionModel.setLanguage(code)
                                    showLanguageDialog = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                if (selected) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_check_circle),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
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

    if (showHealthConnectDisclosure) {
        AlertDialog(
            onDismissRequest = { showHealthConnectDisclosure = false },
            title = { Text(sessionModel.tr("health_connect_disclosure_title")) },
            text = { Text(sessionModel.tr("health_connect_disclosure_body")) },
            confirmButton = {
                TextButton(onClick = {
                    showHealthConnectDisclosure = false
                    healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                }) {
                    Text(sessionModel.tr("health_connect_allow_btn"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHealthConnectDisclosure = false }) {
                    Text(sessionModel.tr("btn_cancel"))
                }
            }
        )
    }

    if (showHealthConnectDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showHealthConnectDeniedDialog = false },
            title = { Text(sessionModel.tr("health_connect_settings_title")) },
            text = { Text(sessionModel.tr("health_permission_denied")) },
            confirmButton = {
                TextButton(onClick = {
                    showHealthConnectDeniedDialog = false
                    HealthConnectManager.openHealthConnectSettings(context)
                }) {
                    Text(sessionModel.tr("usage_access_open_settings"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHealthConnectDeniedDialog = false }) {
                    Text(sessionModel.tr("btn_cancel"))
                }
            }
        )
    }
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = { Icon(painterResource(R.drawable.ic_ms_privacy_tip), contentDescription = null) },
            title = { Text(sessionModel.tr("privacy_policy_title")) },
            text = {
                val privacyScrollState = rememberScrollState()
                IrisScrollMoreBox(
                    scrollState = privacyScrollState,
                    fadeColor = MaterialTheme.colorScheme.surface,
                    bottomPadding = 4.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(privacyScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(sessionModel.tr("privacy_usage"), fontSize = 12.sp)
                        Text(sessionModel.tr("health_connect_disclosure_body"), fontSize = 12.sp)
                        Text(sessionModel.tr("privacy_sensor"), fontSize = 12.sp)
                        Text(sessionModel.tr("privacy_storage"), fontSize = 12.sp)
                        Text(sessionModel.tr("privacy_ai"), fontSize = 12.sp)
                        Text(sessionModel.tr("privacy_contact"), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(sessionModel.tr("btn_ok")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    openPrivacyPolicyUrl(context, sessionModel.tr("privacy_open_web_failed"))
                }) {
                    Text(sessionModel.tr("privacy_open_web_btn"))
                }
            }
        )
    }

    if (showDeleteDialog) {
        SelectiveDeleteDialog(
            sessionModel = sessionModel,
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showAdminPasswordDialog) {
        AdminPasswordDialog(
            onDismissRequest = { showAdminPasswordDialog = false },
            onAuthenticated = {
                showAdminPasswordDialog = false
                showAdminControlTowerDialog = true
            }
        )
    }

    if (showAdminControlTowerDialog) {
        AdminControlTowerDialog(
            sessionModel = sessionModel,
            onDismissRequest = { showAdminControlTowerDialog = false }
        )
    }

    if (showOnboardingSwipePreview) {
        val state by sessionModel.entitlementManager.subscriptionState.collectAsState()
        val hostActivity = context as? android.app.Activity
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showOnboardingSwipePreview = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            AppScaledDensity {
                PaywallScreen(
                    sessionModel = sessionModel,
                    subscriptionState = state,
                    onSubscribeClicked = { planKey ->
                        hostActivity?.let { sessionModel.billingManager.launchSubscriptionFlow(it, planKey) }
                    },
                    onSwitchToAnnualClicked = {
                        hostActivity?.let {
                            sessionModel.billingManager.launchPlanChangeFlow(
                                it,
                                com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY
                            )
                        }
                    },
                    onClose = {
                        showOnboardingSwipePreview = false
                        onNavigateToHome()
                    },
                    isHardGate = false,
                    initialPageOverride = 0
                )
            }
        }
    }
}

/**
 * Selective local-data delete dialog: lists exactly what each checkbox wipes.
 * Eye records start checked; settings, cheer history, and the 3D collection start unchecked.
 * Confirm is disabled until at least one group is selected.
 */
@Composable
private fun SelectiveDeleteDialog(
    sessionModel: GuidedSessionViewModel,
    onDismiss: () -> Unit
) {
    var eyeRecordsChecked by remember { mutableStateOf(true) }
    var settingsChecked by remember { mutableStateOf(false) }
    var cheerHistoryChecked by remember { mutableStateOf(false) }
    var snowmanCollectionChecked by remember { mutableStateOf(false) }
    var deleteReason by remember { mutableStateOf<String?>(null) }
    var deleteComment by remember { mutableStateOf("") }
    val hasSelection = eyeRecordsChecked || settingsChecked || cheerHistoryChecked || snowmanCollectionChecked

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_ms_delete), contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { AppScaledDensity { Text(sessionModel.tr("settings_delete_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 17.sp) } },
        text = {
            AppScaledDensity {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = sessionModel.tr("settings_delete_dialog_body"),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SelectiveDeleteOption(
                        checked = eyeRecordsChecked,
                        onCheckedChange = { eyeRecordsChecked = it },
                        title = sessionModel.tr("settings_delete_group_eye_title"),
                        description = sessionModel.tr("settings_delete_group_eye_desc")
                    )
                    SelectiveDeleteOption(
                        checked = settingsChecked,
                        onCheckedChange = { settingsChecked = it },
                        title = sessionModel.tr("settings_delete_group_settings_title"),
                        description = sessionModel.tr("settings_delete_group_settings_desc")
                    )
                    SelectiveDeleteOption(
                        checked = cheerHistoryChecked,
                        onCheckedChange = { cheerHistoryChecked = it },
                        title = sessionModel.tr("settings_delete_group_cheer_title"),
                        description = sessionModel.tr("settings_delete_group_cheer_desc"),
                        cautionLabel = sessionModel.tr("settings_delete_caution_badge")
                    )
                    SelectiveDeleteOption(
                        checked = snowmanCollectionChecked,
                        onCheckedChange = { snowmanCollectionChecked = it },
                        title = sessionModel.tr("settings_delete_group_snowman_title"),
                        description = sessionModel.tr("settings_delete_group_snowman_desc"),
                        cautionLabel = sessionModel.tr("settings_delete_caution_badge")
                    )
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ChurnReasonPickerContent(
                        sessionModel = sessionModel,
                        selectedReason = deleteReason,
                        onSelectReason = { deleteReason = if (deleteReason == it) null else it },
                        comment = deleteComment,
                        onCommentChange = { if (it.length <= 300) deleteComment = it },
                        scrollable = false
                    )
                }
            }
        },
        confirmButton = {
            AppScaledDensity {
                TextButton(
                    enabled = hasSelection,
                    onClick = {
                        if (deleteReason != null || deleteComment.isNotBlank()) {
                            submitChurnFeedbackFromSession(
                                sessionModel = sessionModel,
                                eventType = "DELETE_DATA",
                                reasonCode = deleteReason ?: "OTHER",
                                comment = deleteComment
                            )
                        }
                        sessionModel.clearSelected(
                            LocalDataDeleteSelection(
                                eyeRecords = eyeRecordsChecked,
                                settings = settingsChecked,
                                cheerHistory = cheerHistoryChecked,
                                snowmanCollection = snowmanCollectionChecked
                            )
                        ) { onDismiss() }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                ) {
                    Text(sessionModel.tr("btn_delete"), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            AppScaledDensity {
                TextButton(onClick = onDismiss) { Text(sessionModel.tr("btn_cancel")) }
            }
        }
    )
}

@Composable
private fun SelectiveDeleteOption(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    description: String,
    cautionLabel: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(end = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = if (cautionLabel != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 10.dp, bottom = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (cautionLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = cautionLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = if (cautionLabel != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
