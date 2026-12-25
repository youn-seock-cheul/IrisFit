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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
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
import com.example.myapplication.session.RestHistory
import com.example.myapplication.ui.theme.LegacyBatteryTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WellnessHomeTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier,
    onNavigateToExam: () -> Unit = {},
    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onNavigateToPursuitSelect: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onOpenPaywall: () -> Unit = {}
) {
    val stats = sessionModel.eyeBatteryStats
    var showFatigueStartupDialog by remember { mutableStateOf(false) }
    var hasShownStartupPopup by rememberSaveable { mutableStateOf(false) }

    val todayDate = remember(sessionModel.today) { LocalDate.parse(sessionModel.today) }
    val sevenDayPoints = remember(sessionModel.records, todayDate, sessionModel.currentLang) {
        val locale = Locale.forLanguageTag(sessionModel.currentLang)
        (6 downTo 0).map { offset ->
            val date = todayDate.minusDays(offset.toLong())
            val counts = RestHistory.counts(sessionModel.records, date, date)
            val totalActions = counts.rests + counts.exercises
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            Triple(label, totalActions, offset == 0)
        }
    }
    val streakDays = remember(sessionModel.records, todayDate) {
        RestHistory.currentCareStreak(sessionModel.records, todayDate)
    }
    val totalRecordsCount = sessionModel.records.size

    LaunchedEffect(stats.fatigueStatus) {
        if (!hasShownStartupPopup && (stats.fatigueStatus == com.example.myapplication.session.EyeFatigueStatus.WARNING ||
            stats.fatigueStatus == com.example.myapplication.session.EyeFatigueStatus.DANGER)) {
            showFatigueStartupDialog = true
            hasShownStartupPopup = true
        }
    }

    if (showFatigueStartupDialog) {
        Dialog(
            onDismissRequest = { showFatigueStartupDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 460.dp)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val fatigueScrollState = rememberScrollState()
                    IrisScrollMoreBox(
                        scrollState = fatigueScrollState,
                        fadeColor = MaterialTheme.colorScheme.surfaceVariant,
                        bottomPadding = 4.dp,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(fatigueScrollState),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFFFF5252).copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_lightbulb),
                                        contentDescription = null,
                                        tint = Color(0xFFFF5252),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = sessionModel.tr("fatigue_popup_title"),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sessionModel.tr("fatigue_popup_sub"),
                                        fontSize = 11.sp,
                                        color = Color(0xFFFF5252),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = sessionModel.tr("fatigue_popup_body"),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    // Sticky Zero-Scroll CTA Footer
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IrisPrimaryButton(
                            text = sessionModel.tr("home_exam_tile"),
                            shortText = sessionModel.tr("home_exam_tile_short"),
                            icon = R.drawable.ic_ms_ophthalmology,
                            onClick = {
                                showFatigueStartupDialog = false
                                onNavigateToExam()
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                showFatigueStartupDialog = false
                                onNavigateToGym(0)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_center_focus_strong), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            IrisAdaptiveButtonLabel(
                                text = sessionModel.tr("fatigue_btn_gym"),
                                shortText = sessionModel.tr("gym_start_focus_btn_short"),
                                baseFontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                showFatigueStartupDialog = false
                                onNavigateToPursuit()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_all_inclusive), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            IrisAdaptiveButtonLabel(
                                text = sessionModel.tr("fatigue_btn_pursuit"),
                                shortText = sessionModel.tr("gym_start_pursuit_btn_short"),
                                baseFontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = { showFatigueStartupDialog = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(sessionModel.tr("btn_cancel"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    val rhythmCard: @Composable () -> Unit = {
        IrisCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = sessionModel.tr("pro_7day_rhythm_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sessionModel.tr("pro_7day_rhythm_sub_fmt").format(streakDays, totalRecordsCount),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IrisPill(
                    text = sessionModel.tr("streak_days_short_fmt").format(streakDays),
                    icon = R.drawable.ic_ms_local_fire_department
                )
            }

            val maxDaily = (sevenDayPoints.maxOfOrNull { it.second } ?: 1).coerceAtLeast(3)
            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                sevenDayPoints.forEach { (dayLabel, count, isToday) ->
                    val ratio = (count.toFloat() / maxDaily.toFloat()).coerceIn(0.08f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (count > 0) "$count" else "-",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height((52 * ratio).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    if (count > 0) {
                                        if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dayLabel,
                            fontSize = 10.5.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    IrisAdaptiveScrollContainer(modifier = modifier) { metrics ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    sessionModel.tr("home_title"),
                    style = if (metrics.sizeClass == IrisScreenSizeClass.NARROW) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.headlineMedium
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sessionModel.healthConnectLinked) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("health_connect_linked")
                    ) {
                        Text(
                            text = sessionModel.tr("health_connect_linked"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlanStatusBadge(sessionModel = sessionModel, onClick = onOpenPaywall)
                IrisProfileAvatarButton()
            }
        }

        val screenTime = sessionModel.screenTimeResult?.let {
            ScreenTimeManager.formatScreenTime(it, sessionModel.currentLang)
        } ?: sessionModel.tr("not_measured")
        Text(
            sessionModel.tr("screen_usage_today").format(screenTime),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (metrics.isTwoPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1.1f)) {
                    LegacyBatteryTheme {
                        EyePedometerCard(
                            sessionModel = sessionModel,
                            onNavigateToExam = onNavigateToExam,
                            onNavigateToGym = { onNavigateToGym(-1) },
                            onNavigateToPursuit = onNavigateToPursuit,
                            onOpenPaywall = onOpenPaywall
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    RestHistoryCard(sessionModel, onOpenPaywall = onOpenPaywall)
                    rhythmCard()
                }
            }
        } else {
            LegacyBatteryTheme {
                EyePedometerCard(
                    sessionModel = sessionModel,
                    onNavigateToExam = onNavigateToExam,
                    onNavigateToGym = { onNavigateToGym(-1) },
                    onNavigateToPursuit = onNavigateToPursuit,
                    onOpenPaywall = onOpenPaywall
                )
            }
            RestHistoryCard(sessionModel, onOpenPaywall = onOpenPaywall)
            rhythmCard()
        }
    }

    if (sessionModel.state.phase != com.example.myapplication.session.SessionPhase.HOME) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.9f).wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Box(modifier = Modifier.padding(20.dp)) {
                    GuidedSessionCard(sessionModel)
                }
            }
        }
    }
}
