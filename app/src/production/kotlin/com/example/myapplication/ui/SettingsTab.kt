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
fun SettingsTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier,
    onOpenPaywall: () -> Unit = {},
    onOpenCompanionGroup: () -> Unit = {}
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showColorToneDialog by remember { mutableStateOf(false) }
    var showHealthConnectDisclosure by remember { mutableStateOf(false) }
    var showHealthConnectDeniedDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var showAdminPasswordDialog by remember { mutableStateOf(false) }
    var showAdminControlTowerDialog by remember { mutableStateOf(false) }
    val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        HealthConnectManager.permissionRequestContract()
    ) { granted ->
        if (HealthConnectManager.hasAllPermissions(granted)) {
            sessionModel.updateHealthConnectEnabled(true)
        } else {
            sessionModel.updateHealthConnectEnabled(false)
            showHealthConnectDeniedDialog = true
        }
    }

    val sysLang = java.util.Locale.getDefault().displayLanguage

    Column(
        modifier = modifier.padding(20.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IrisScreenHeader(sessionModel.tr("settings_header"))

        val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onOpenPaywall() },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(sessionModel.tr("pro_status_header"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = when (subscriptionState.planType) {
                            com.example.myapplication.model.PlanType.FAMILY_HOST -> sessionModel.tr("pro_host_active")
                            com.example.myapplication.model.PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_member_active")
                            com.example.myapplication.model.PlanType.FREE_TRIAL -> sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining)
                            com.example.myapplication.model.PlanType.EXPIRED, com.example.myapplication.model.PlanType.FREE -> sessionModel.tr("pro_demo_status")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PlanStatusBadge(sessionModel = sessionModel, onClick = onOpenPaywall)
            }
        }

        IrisSectionLabel(sessionModel.tr("settings_profile_row_title"))
        IrisSettingsGroup {
            val liveNick by com.example.myapplication.data.GlobalCheerManager.myNicknameState.collectAsState()
            val liveTag by com.example.myapplication.data.GlobalCheerManager.myTagCodeState.collectAsState()
            val userNickname = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
            val userTagCode = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }
            IrisSettingsRow(
                icon = R.drawable.ic_ms_person_search,
                title = sessionModel.tr("settings_profile_row_title"),
                subtitle = sessionModel.tr("settings_profile_row_sub").format("${userNickname}#${userTagCode}"),
                onClick = { showProfileDialog = true },
                trailing = { IrisChevron() }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_pro_banner_title"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("settings_pro_banner_row1_title"),
                subtitle = sessionModel.tr("settings_pro_banner_row1_sub"),
                onClick = onOpenPaywall,
                trailing = { IrisChevron() }
            )
            IrisRowDivider()
            val isProUnlocked = subscriptionState.isUnlocked
            IrisSettingsRow(
                icon = R.drawable.ic_ms_shield,
                title = sessionModel.tr("settings_pro_banner_row2_title"),
                subtitle = sessionModel.tr("settings_pro_banner_row2_sub"),
                onClick = {
                    if (isProUnlocked) {
                        onOpenCompanionGroup()
                    } else {
                        Toast.makeText(context, sessionModel.tr("pro_companion_locked_toast"), Toast.LENGTH_SHORT).show()
                        onOpenPaywall()
                    }
                },
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isProUnlocked) {
                            IrisPill("PRO")
                        }
                        IrisChevron()
                    }
                }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_noti"))
        IrisSettingsGroup {
            CareReminderSettings(
                lang = sysLang,
                isUnlocked = true,
                onOpenPaywall = onOpenPaywall
            )
            IrisRowDivider()
            val isCheerReceivingEnabled by com.example.myapplication.data.GlobalCheerManager.isReceivingEnabled.collectAsState()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_snowflake,
                title = sessionModel.tr("cheer_receiving_title"),
                subtitle = sessionModel.tr("cheer_receiving_sub"),
                trailing = {
                    Switch(
                        checked = isCheerReceivingEnabled,
                        onCheckedChange = { checked ->
                            com.example.myapplication.data.GlobalCheerManager.setCheerReceivingEnabled(context, checked)
                            Toast.makeText(
                                context,
                                if (checked) sessionModel.tr("cheer_receiving_on_toast") else sessionModel.tr("cheer_receiving_off_toast"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_general"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_translate,
                title = sessionModel.tr("settings_lang_title"),
                subtitle = sessionModel.tr("settings_lang_sub").format(sysLang),
                trailing = { IrisTrailingText(sessionModel.tr("settings_lang_auto")) }
            )
            IrisRowDivider()
            val isHealthConnectUnlocked = sessionModel.entitlementManager.isHealthConnectUnlocked()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_battery_saver,
                title = sessionModel.tr("health_connect_settings_title"),
                subtitle = sessionModel.tr("health_connect_settings_desc"),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isHealthConnectUnlocked) {
                            IrisPill("PRO")
                        }
                        Switch(
                            checked = sessionModel.healthConnectEnabled,
                            onCheckedChange = { enabled ->
                                if (!isHealthConnectUnlocked) {
                                    Toast.makeText(context, "건강 데이터 연동(수면·걸음·수분·심박수)은 Pro 전용 혜택입니다.", Toast.LENGTH_SHORT).show()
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
            IrisRowDivider()
            IrisSettingsRow(
                icon = R.drawable.ic_ms_battery_saver,
                title = sessionModel.tr("settings_battery_title"),
                subtitle = sessionModel.tr("settings_battery_sub"),
                onClick = {
                    try {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        try {
                            val intent2 = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            context.startActivity(intent2)
                        } catch (_: Exception) {
                            Toast.makeText(context, sessionModel.tr("settings_battery_open_failed"), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                trailing = { IrisChevron() }
            )
        }

        IrisSectionLabel(sessionModel.tr("settings_section_support"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_mail,
                title = sessionModel.tr("settings_feedback_title"),
                subtitle = sessionModel.tr("settings_feedback_sub"),
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@irisfit.app?subject=[IrisFit Bug Report / Feedback]&body=Device: ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE})\nFeedback: "))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, sessionModel.tr("settings_feedback_no_app"), Toast.LENGTH_LONG).show()
                    }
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
                subtitle = "IrisFit Official Production Release",
                onClick = {
                    versionTapCount++
                    if (versionTapCount >= 5) {
                        versionTapCount = 0
                        showAdminPasswordDialog = true
                    }
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IrisTrailingText("v${com.example.myapplication.BuildConfig.VERSION_NAME}")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "(Build ${com.example.myapplication.BuildConfig.VERSION_CODE})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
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
                    Text(sessionModel.tr("usage_access_open_settings"))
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
                    try {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {}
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
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(sessionModel.tr("privacy_usage"), fontSize = 12.sp)
                    Text(sessionModel.tr("health_connect_disclosure_body"), fontSize = 12.sp)
                    Text(sessionModel.tr("privacy_sensor"), fontSize = 12.sp)
                    Text(sessionModel.tr("privacy_storage"), fontSize = 12.sp)
                    Text(sessionModel.tr("privacy_ai"), fontSize = 12.sp)
                    Text(sessionModel.tr("privacy_contact"), fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(sessionModel.tr("btn_ok")) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(painterResource(R.drawable.ic_ms_delete), contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(sessionModel.tr("settings_delete_dialog_title")) },
            text = { Text(sessionModel.tr("settings_delete_dialog_body")) },
            confirmButton = {
                TextButton(onClick = {
                    sessionModel.clearAll { showDeleteDialog = false }
                }) { Text(sessionModel.tr("btn_delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(sessionModel.tr("btn_cancel")) }
            }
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

    if (showProfileDialog) {
        ProfileEditDialog(
            sessionModel = sessionModel,
            onDismissRequest = { showProfileDialog = false }
        )
    }
}
