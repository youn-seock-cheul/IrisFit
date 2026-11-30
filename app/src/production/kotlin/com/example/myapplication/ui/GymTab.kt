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

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_center_focus_strong,
                title = sessionModel.tr("gym_focus_title"),
                subtitle = sessionModel.tr("gym_focus_meta"),
                badge = if (!isFocusUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("gym_focus_sub"))
            val focusModes = listOf(
                R.drawable.ic_ms_all_inclusive to "focus_mode_pulsating_zoom",
                R.drawable.ic_ms_bolt to "focus_mode_rapid_blink",
                R.drawable.ic_ms_radio_button_unchecked to "focus_mode_wave_ripple",
                R.drawable.ic_ms_target to "focus_mode_cross_target"
            )
            focusModes.chunked(2).forEachIndexed { rowIndex, pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { colIndex, (icon, key) ->
                        val mode = rowIndex * 2 + colIndex
                        IrisTonalButton(
                            text = sessionModel.tr(key),
                            icon = icon,
                            onClick = {
                                if (isFocusUnlocked || mode == 0) onNavigateToGym(mode) else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_all_inclusive,
                title = sessionModel.tr("gym_pursuit_title"),
                subtitle = sessionModel.tr("gym_pursuit_meta"),
                badge = if (!isPursuitUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("gym_pursuit_sub"))
            val modes = listOf(
                R.drawable.ic_ms_all_inclusive to "pursuit_mode_infinity",
                R.drawable.ic_ms_gesture to "pursuit_mode_figure8",
                R.drawable.ic_ms_radio_button_unchecked to "pursuit_mode_circle",
                R.drawable.ic_ms_show_chart to "pursuit_mode_s_curve"
            )
            modes.chunked(2).forEachIndexed { rowIndex, pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { colIndex, (icon, key) ->
                        val mode = rowIndex * 2 + colIndex
                        IrisTonalButton(
                            text = sessionModel.tr(key),
                            icon = icon,
                            onClick = {
                                if (isPursuitUnlocked) onNavigateToPursuitMode(mode) else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f)
                        )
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
