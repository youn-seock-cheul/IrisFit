package com.example.myapplication.ui

import android.Manifest
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.BorderStroke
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
fun GymAndExamTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier,
    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onNavigateToExam: () -> Unit,
    onOpenPaywall: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val isFocusUnlocked = sessionModel.entitlementManager.isFocusShiftUnlocked()
    val isPursuitUnlocked = sessionModel.entitlementManager.isSmoothPursuitUnlocked()

    Column(
        modifier = modifier.padding(20.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IrisScreenHeader(sessionModel.tr("gym_header"), sessionModel.tr("gym_sub"))

        IrisInfoBanner(
            icon = R.drawable.ic_ms_check_circle,
            title = sessionModel.tr("gym_card_banner"),
            text = sessionModel.tr("gym_card_banner_sub")
        )

                data class GymRxCardItem(val iconRes: Int, val titleKey: String, val descKey: String, val badgeKey: String, val badgeVector: ImageVector)

        // 1. Focus Shift Prescription Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_center_focus_strong,
                title = sessionModel.tr("gym_focus_title"),
                subtitle = sessionModel.tr("gym_focus_meta"),
                badge = if (!isFocusUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("gym_focus_prescription_guide"))

            val focusRxModes = listOf(
                GymRxCardItem(R.drawable.ic_ms_all_inclusive, "gym_focus_rx_1_title", "gym_focus_rx_1_desc", "gym_focus_rx_1_badge", Icons.Rounded.DesktopWindows),
                GymRxCardItem(R.drawable.ic_ms_bolt, "gym_focus_rx_2_title", "gym_focus_rx_2_desc", "gym_focus_rx_2_badge", Icons.Rounded.CenterFocusStrong),
                GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "gym_focus_rx_3_title", "gym_focus_rx_3_desc", "gym_focus_rx_3_badge", Icons.Rounded.Spa),
                GymRxCardItem(R.drawable.ic_ms_target, "gym_focus_rx_4_title", "gym_focus_rx_4_desc", "gym_focus_rx_4_badge", Icons.Rounded.Smartphone)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                focusRxModes.forEachIndexed { mode, modeItem ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isFocusUnlocked || mode == 0) onNavigateToGym(mode) else onOpenPaywall()
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = modeItem.iconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr(modeItem.titleKey),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = modeItem.badgeVector,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sessionModel.tr(modeItem.badgeKey),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = sessionModel.tr(modeItem.descKey),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 30.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Smooth Pursuit Prescription Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_all_inclusive,
                title = sessionModel.tr("gym_pursuit_title"),
                subtitle = sessionModel.tr("gym_pursuit_meta"),
                badge = if (!isPursuitUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("pursuit_prescription_guide"))

            val pursuitRxModes = listOf(
                GymRxCardItem(R.drawable.ic_ms_all_inclusive, "pursuit_rx_1_title", "pursuit_rx_1_desc", "pursuit_rx_1_badge", Icons.Rounded.DesktopWindows),
                GymRxCardItem(R.drawable.ic_ms_gesture, "pursuit_rx_2_title", "pursuit_rx_2_desc", "pursuit_rx_2_badge", Icons.Rounded.Smartphone),
                GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "pursuit_rx_3_title", "pursuit_rx_3_desc", "pursuit_rx_3_badge", Icons.Rounded.Visibility),
                GymRxCardItem(R.drawable.ic_ms_show_chart, "pursuit_rx_4_title", "pursuit_rx_4_desc", "pursuit_rx_4_badge", Icons.Rounded.Bedtime)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pursuitRxModes.forEachIndexed { mode, modeItem ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isPursuitUnlocked) onNavigateToPursuitMode(mode) else onOpenPaywall()
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = modeItem.iconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr(modeItem.titleKey),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = modeItem.badgeVector,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sessionModel.tr(modeItem.badgeKey),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = sessionModel.tr(modeItem.descKey),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 30.dp)
                            )
                        }
                    }
                }
            }
        }

        var showCameraExamDialog by remember { mutableStateOf(false) }

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_visibility,
                title = sessionModel.tr("camera_exam_card_title"),
                subtitle = sessionModel.tr("camera_exam_card_sub")
            )
            IrisBodyText(sessionModel.tr("camera_exam_card_desc"))
            IrisPrimaryButton(
                text = sessionModel.tr("camera_exam_btn_start"),
                icon = R.drawable.ic_ms_play_arrow,
                onClick = {
                    if (sessionModel.entitlementManager.subscriptionState.value.isUnlocked) {
                        showCameraExamDialog = true
                    } else {
                        onOpenPaywall()
                    }
                }
            )
        }

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_ophthalmology,
                title = sessionModel.tr("gym_exam_title"),
                subtitle = sessionModel.tr("gym_exam_meta")
            )
            IrisBodyText(sessionModel.tr("gym_exam_sub"))
            IrisPrimaryButton(
                text = sessionModel.tr("gym_exam_btn"),
                icon = R.drawable.ic_ms_play_arrow,
                onClick = onNavigateToExam
            )
        }

        if (showCameraExamDialog) {
            CameraEyeExamDialog(
                sessionModel = sessionModel,
                onDismiss = { showCameraExamDialog = false }
            )
        }
    }
}
