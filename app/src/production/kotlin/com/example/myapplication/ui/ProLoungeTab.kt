package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.myapplication.R
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.AppIconTheme
import com.example.myapplication.data.DynamicIconManager
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.data.MappingStatus
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.PreviewState
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RestHistory
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    onOpenSmartEyeCheck: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isUnlocked = subscriptionState.isUnlocked

    var showLumiStudioDialog by remember { mutableStateOf(false) }
    var showFatigueReportDialog by remember { mutableStateOf(false) }
    var showReportAiDialog by remember { mutableStateOf(false) }
    var activeIconIndex by remember { mutableIntStateOf(DynamicIconManager.getActiveIconIndex(context)) }

    var fatigueReportText by remember { mutableStateOf("") }
    var isGeneratingReport by remember { mutableStateOf(false) }
    var reportModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }

    val todayDate = LocalDate.parse(sessionModel.today)
    val stats = sessionModel.eyeBatteryStats
    val isMeasured = stats.screenTimeMeasured
    val effectiveHealth = sessionModel.effectiveHealthSignals

    // Unified 48-slot breakdown directly from ViewModel (100% consistent with Home RestHistoryCard; zero fake Optimal when unmeasured)
    val slotStatuses = remember(stats, sessionModel.records, effectiveHealth) {
        sessionModel.computeTodaySlotBreakdown()
    }
    val (dangerMins, warningMins, cautionMins, optimalMins) = remember(slotStatuses) {
        var danger = 0
        var warning = 0
        var caution = 0
        var optimal = 0
        slotStatuses.forEach { st ->
            when (st) {
                com.example.myapplication.session.EyeFatigueStatus.OPTIMAL -> optimal += 30
                com.example.myapplication.session.EyeFatigueStatus.CAUTION -> caution += 30
                com.example.myapplication.session.EyeFatigueStatus.WARNING -> warning += 30
                com.example.myapplication.session.EyeFatigueStatus.DANGER -> danger += 30
                com.example.myapplication.session.EyeFatigueStatus.UNMEASURED -> Unit
            }
        }
        listOf(danger, warning, caution, optimal)
    }

    // Real 7-Day Recovery Activity Trend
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
        RestHistory.currentRestStreak(sessionModel.records, todayDate)
    }
    val totalRecordsCount = sessionModel.records.size
    val totalElapsedSlotMins = (dangerMins + warningMins + cautionMins + optimalMins).coerceAtLeast(30)

    val insightsCard: @Composable () -> Unit = {
        IrisCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sessionModel.tr("pro_toolkit_report_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IrisPill("BETA")
            }

            // Proportional 24h Distribution Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp)),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                listOf(
                    dangerMins to Color(0xFFFF5252),
                    warningMins to Color(0xFFFF9800),
                    cautionMins to Color(0xFFFFC107),
                    optimalMins to Color(0xFF00E676)
                ).forEach { (mins, color) ->
                    if (mins > 0) {
                        Box(
                            modifier = Modifier
                                .weight(mins.toFloat() / totalElapsedSlotMins)
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMiniStat(sessionModel.tr("status_optimal"), "${optimalMins / 60}h${optimalMins % 60}m", Color(0xFF10B981))
                MetricMiniStat(sessionModel.tr("status_caution"), "${cautionMins / 60}h${cautionMins % 60}m", Color(0xFFD97706))
                MetricMiniStat(sessionModel.tr("status_warning"), "${warningMins / 60}h${warningMins % 60}m", Color(0xFFEA580C))
                MetricMiniStat(sessionModel.tr("status_danger"), "${dangerMins / 60}h${dangerMins % 60}m", Color(0xFFDC2626))
            }

            if (!isMeasured) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sessionModel.tr("history_unmeasured_callout"),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (sessionModel.healthBatterySummary.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sessionModel.healthBatterySummary.joinToString(" · "),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (isUnlocked) {
                        showFatigueReportDialog = true
                        isGeneratingReport = true
                        scope.launch {
                            reportModelState = GeminiNanoCoachManager.checkAvailability(context)
                            fatigueReportText = GeminiNanoCoachManager.generate24hFatigueReport(
                                context = context,
                                dangerMinutes = dangerMins,
                                warningMinutes = warningMins,
                                cautionMinutes = cautionMins,
                                optimalMinutes = optimalMins,
                                currentBattery = stats.eyeHealthScore.coerceAtLeast(0),
                                tone = PreferencesManager(context).aiTone,
                                lang = sessionModel.currentLang
                            )
                            isGeneratingReport = false
                        }
                    } else {
                        Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                        onOpenPaywall()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = sessionModel.tr("pro_generate_ai_report_btn"),
                    fontWeight = FontWeight.Bold
                )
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
                    text = "${streakDays}d",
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
        val headerSubtitle = when (subscriptionState.planType) {
            PlanType.FREE_TRIAL -> sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining)
            PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_title")
            PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_title")
        }
        IrisScreenHeader(
            sessionModel.tr("pro_tab_title"),
            headerSubtitle
        )

        // 1 & 2. 24h Biometric Insights & 7-Day Rhythm (2-Pane on Fold/Tablet)
        if (metrics.isTwoPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1.1f)) { insightsCard() }
                Box(modifier = Modifier.weight(0.9f)) { rhythmCard() }
            }
        } else {
            insightsCard()
            rhythmCard()
        }

        // 3. Dedicated Pro Studios (Zero duplication with Settings: Lumi Studio + 40cm Visual Clarity Studio)
        if (metrics.sizeClass == IrisScreenSizeClass.NARROW) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProToolkitCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = sessionModel.tr("pro_toolkit_buddy_title"),
                    subtitle = sessionModel.tr("pro_toolkit_buddy_sub"),
                    isUnlocked = true,
                    onClick = { showLumiStudioDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
                ProToolkitCard(
                    icon = Icons.Rounded.CenterFocusStrong,
                    title = sessionModel.tr("pro_toolkit_eye_check_title"),
                    subtitle = sessionModel.tr("pro_toolkit_eye_check_sub"),
                    isUnlocked = true,
                    onClick = onOpenSmartEyeCheck,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProToolkitCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = sessionModel.tr("pro_toolkit_buddy_title"),
                    subtitle = sessionModel.tr("pro_toolkit_buddy_sub"),
                    isUnlocked = true,
                    onClick = { showLumiStudioDialog = true },
                    modifier = Modifier.weight(1f)
                )
                ProToolkitCard(
                    icon = Icons.Rounded.CenterFocusStrong,
                    title = sessionModel.tr("pro_toolkit_eye_check_title"),
                    subtitle = sessionModel.tr("pro_toolkit_eye_check_sub"),
                    isUnlocked = true,
                    onClick = onOpenSmartEyeCheck,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Iris Aura & 10 Dynamic App Icon Sanctuary (1:1 Exact Launcher Icon Preview)
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("sanctuary_icons_title"),
                subtitle = sessionModel.tr("sanctuary_icons_sub"),
                badge = if (!isUnlocked) "PRO" else "$totalRecordsCount",
                badgeIcon = if (!isUnlocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_check_circle
            )

            val cols = metrics.iconGridColumns
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DynamicIconManager.iconThemes.chunked(cols).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val requiredCount = when {
                                theme.index <= 4 -> 0
                                theme.index == 5 -> 1
                                theme.index == 6 -> 2
                                theme.index == 7 -> 3
                                theme.index == 8 -> 5
                                theme.index == 9 -> 7
                                else -> 10
                            }
                            val themeUnlocked = theme.index == 1 || (isUnlocked && totalRecordsCount >= requiredCount)
                            val isApplied = activeIconIndex == theme.index
                            val themeTitle = sessionModel.tr(theme.titleKey)
                            val themeDesc = sessionModel.tr(theme.descKey)
                            val tierColor = Color(theme.tierAccentHex)

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (theme.index > 1 && !isUnlocked) {
                                            Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                                            onOpenPaywall()
                                        } else if (!themeUnlocked) {
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("sanctuary_icon_locked_fmt").format(requiredCount),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            activeIconIndex = theme.index
                                            DynamicIconManager.switchAppIcon(context, theme.index)
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("sanctuary_icon_applied_fmt").format(themeTitle),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                color = if (isApplied) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isApplied) 1.6.dp else if (theme.index >= 8) 1.2.dp else 1.dp,
                                    color = when {
                                        isApplied -> MaterialTheme.colorScheme.primary
                                        theme.index >= 8 -> tierColor.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdaptiveLauncherIconPreview(
                                        theme = theme,
                                        size = 46.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                color = tierColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = theme.tierBadge,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = tierColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    maxLines = 1
                                                )
                                            }
                                            if (isApplied) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            } else if (!themeUnlocked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = themeTitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (themeUnlocked) {
                                                if (isApplied) sessionModel.tr("sanctuary_icon_active") else themeDesc
                                            } else {
                                                sessionModel.tr("sanctuary_icon_req_fmt").format(requiredCount)
                                            },
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        repeat(cols - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 5. Membership Pass Summary Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IrisPill(
                        text = when (subscriptionState.planType) {
                            PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_host_active")
                            PlanType.FREE_TRIAL -> sessionModel.tr("pro_trial_badge")
                            PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_free_badge")
                        }
                    )
                    Text(
                        text = when (subscriptionState.planType) {
                            PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_title").format(subscriptionState.trialDaysRemaining)
                            PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_title")
                            PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_title")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = when (subscriptionState.planType) {
                        PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_sub")
                        PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_sub")
                        PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_sub")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (subscriptionState.planType != PlanType.FAMILY_HOST && subscriptionState.planType != PlanType.FAMILY_MEMBER) {
                        Button(
                            onClick = onOpenPaywall,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (subscriptionState.planType == PlanType.FREE_TRIAL) {
                                    sessionModel.tr("pro_pass_subscribe_ahead")
                                } else {
                                    sessionModel.tr("pro_pass_upgrade_btn")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (!com.example.myapplication.billing.BillingManager.openPlaySubscriptionManagement(context)) {
                                    Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = sessionModel.tr("billing_manage_sub_short"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            sessionModel.billingManager.restorePurchases { restored ->
                                val msgKey = if (restored) "paywall_restore_found" else "paywall_restore_empty"
                                Toast.makeText(context, sessionModel.tr(msgKey), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            sessionModel.tr("paywall_restore_btn"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Polished AI Eye Friend "Lumi" Studio Dialog (Direct Chat CTA + Tone/Voice Personas + Collapsible Advanced TTS)
    if (showLumiStudioDialog) {
        val prefs = remember { PreferencesManager(context) }
        var ttsEnabled by remember { mutableStateOf(prefs.isTtsEnabled) }
        var currentTone by remember { mutableStateOf(prefs.aiTone) }
        var showAdvancedVoices by remember { mutableStateOf(false) }

        var availableVoices by remember { mutableStateOf<List<android.speech.tts.Voice>>(emptyList()) }
        var currentEngine by remember { mutableStateOf("") }
        var mappedVoiceName by remember(currentTone, sessionModel.currentLang) {
            mutableStateOf(IrisVoiceManager.getMappedVoice(context, currentTone, sessionModel.currentLang))
        }
        val previewStates = remember { mutableStateMapOf<String, PreviewState>() }

        LaunchedEffect(Unit) {
            IrisVoiceManager.setPreviewStateListener { voiceName, state ->
                previewStates[voiceName] = state
            }
        }

        LaunchedEffect(sessionModel.currentLang) {
            IrisVoiceManager.getAvailableVoices(context, sessionModel.currentLang) { voices, engineName ->
                availableVoices = voices
                currentEngine = engineName
            }
        }

        val toneList = listOf(
            "friendly" to sessionModel.tr("voice_female_friendly"),
            "calm" to sessionModel.tr("voice_female_calm"),
            "friendly_male" to sessionModel.tr("voice_male_friendly"),
            "calm_male" to sessionModel.tr("voice_male_calm")
        )
        val currentToneShortTitle = toneList.firstOrNull { it.first == currentTone }?.second?.lineSequence()?.firstOrNull()
            ?: sessionModel.tr("pro_tone_friendly")

        AlertDialog(
            onDismissRequest = { showLumiStudioDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LumiAvatarCanvas(
                        lumiState = LumiState.HAPPY_POP,
                        batteryScore = stats.eyeHealthScore.coerceAtLeast(80),
                        modifier = Modifier.size(38.dp)
                    )
                    Column {
                        Text(sessionModel.tr("pro_toolkit_buddy_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            sessionModel.tr("pro_toolkit_buddy_sub"),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Direct 1:1 Lumi AI Consultation CTA Card
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("lumi_studio_hero_desc"),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = {
                                    showLumiStudioDialog = false
                                    onOpenAiCoach()
                                },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(sessionModel.tr("pro_open_chat_btn"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    // 2. Dust Lumi Outing Mode (Optional Video/Reading App Floating Eye Helper)
                    val outingRunning by com.example.myapplication.service.IrisBuddyOverlayService.isRunning.collectAsState()
                    var outingChecked by remember(outingRunning) {
                        mutableStateOf(outingRunning || (prefs.isLumiOutingEnabled && com.example.myapplication.service.IrisBuddyOverlayService.canDrawOverlays(context)))
                    }
                    var videoReadingOnly by remember { mutableStateOf(prefs.isOutingVideoReadingOnly) }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = sessionModel.tr("lumi_outing_toggle_title"),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sessionModel.tr("lumi_outing_toggle_desc"),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = outingChecked,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            if (com.example.myapplication.service.IrisBuddyOverlayService.canDrawOverlays(context)) {
                                                com.example.myapplication.service.IrisBuddyOverlayService.start(context)
                                                outingChecked = true
                                                Toast.makeText(context, sessionModel.tr("lumi_outing_started_toast"), Toast.LENGTH_SHORT).show()
                                            } else {
                                                outingChecked = false
                                                Toast.makeText(context, sessionModel.tr("lumi_outing_perm_needed_toast"), Toast.LENGTH_LONG).show()
                                                com.example.myapplication.service.IrisBuddyOverlayService.openOverlayPermissionSettings(context)
                                            }
                                        } else {
                                            com.example.myapplication.service.IrisBuddyOverlayService.stop(context)
                                            outingChecked = false
                                            Toast.makeText(context, sessionModel.tr("lumi_outing_stopped_toast"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sessionModel.tr("lumi_outing_video_only_label"),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = videoReadingOnly,
                                    onCheckedChange = { only ->
                                        videoReadingOnly = only
                                        prefs.isOutingVideoReadingOnly = only
                                    }
                                )
                            }
                        }
                    }

                    // 3. TTS Toggle & Floating Dock Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sessionModel.tr("pro_tts_switch_label"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Switch(checked = ttsEnabled, onCheckedChange = {
                            ttsEnabled = it
                            prefs.isTtsEnabled = it
                        })
                    }

                    OutlinedButton(
                        onClick = {
                            prefs.lumiPositionX = -1f
                            prefs.lumiPositionY = -1f
                            LumiDockState.requestReset()
                            Toast.makeText(context, sessionModel.tr("lumi_position_reset_toast"), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(sessionModel.tr("lumi_position_reset_btn"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 3. Persona Voice & Tone Cards
                    Text(sessionModel.tr("voice_select_title"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(sessionModel.tr("voice_select_sub"), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        toneList.forEach { (toneKey, toneLabel) ->
                            val (status, mappedName) = IrisVoiceManager.getMappingStatus(context, toneKey, sessionModel.currentLang)
                            val isSelected = currentTone == toneKey

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        currentTone = toneKey
                                        prefs.aiTone = toneKey
                                        val previewText = when (toneKey) {
                                            "friendly" -> sessionModel.tr("voice_preview_female_friendly")
                                            "calm" -> sessionModel.tr("voice_preview_female_calm")
                                            "friendly_male" -> sessionModel.tr("voice_preview_male_friendly")
                                            else -> sessionModel.tr("voice_preview_male_calm")
                                        }
                                        IrisVoiceManager.speak(context, previewText, sessionModel.currentLang, toneKey, ttsEnabled = true, forcePlay = true)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.GraphicEq else Icons.Rounded.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(text = toneLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }

                                    Surface(
                                        color = when (status) {
                                            MappingStatus.CONNECTED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            MappingStatus.ENGINE_MISMATCH -> MaterialTheme.colorScheme.errorContainer
                                            MappingStatus.NOT_CONNECTED -> MaterialTheme.colorScheme.surface
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        val badgeColor = when (status) {
                                            MappingStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                                            MappingStatus.ENGINE_MISMATCH -> MaterialTheme.colorScheme.error
                                            MappingStatus.NOT_CONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = when (status) {
                                                    MappingStatus.CONNECTED -> Icons.Rounded.CheckCircle
                                                    MappingStatus.ENGINE_MISMATCH -> Icons.Rounded.WarningAmber
                                                    MappingStatus.NOT_CONNECTED -> Icons.Rounded.Info
                                                },
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = when (status) {
                                                    MappingStatus.CONNECTED -> sessionModel.tr("tts_status_connected_fmt").format(mappedName?.take(8) ?: "")
                                                    MappingStatus.ENGINE_MISMATCH -> sessionModel.tr("tts_status_engine_mismatch")
                                                    MappingStatus.NOT_CONNECTED -> sessionModel.tr("tts_status_not_connected")
                                                },
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Collapsible Advanced System TTS Voice Mapping
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedVoices = !showAdvancedVoices },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sessionModel.tr("tts_installed_voices_title"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (showAdvancedVoices) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showAdvancedVoices) {
                        Text(
                            text = sessionModel.tr("tts_installed_voices_sub_fmt").format(currentToneShortTitle),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (availableVoices.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                availableVoices.forEachIndexed { idx, voice ->
                                    val isMapped = mappedVoiceName == voice.name
                                    Surface(
                                        color = if (isMapped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = sessionModel.tr("tts_voice_name_fmt").format("#${idx + 1} · ${voice.locale.displayName}"),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = sessionModel.tr("tts_voice_network_fmt").format(
                                                    sessionModel.tr(if (voice.isNetworkConnectionRequired) "tts_net_required" else "tts_net_not_required")
                                                ),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                val previewState = previewStates[voice.name]
                                                val hasPreviewed = previewState == PreviewState.DONE
                                                val isPreviewing = previewState == PreviewState.STARTED
                                                val isError = previewState == PreviewState.ERROR

                                                TextButton(onClick = {
                                                    previewStates[voice.name] = PreviewState.STARTED
                                                    IrisVoiceManager.previewVoice(
                                                        context,
                                                        voice.name,
                                                        currentEngine,
                                                        voice.locale.toString(),
                                                        sessionModel.tr("tts_preview_sample_sentence")
                                                    )
                                                }) {
                                                    Text(
                                                        sessionModel.tr(
                                                            when {
                                                                isPreviewing -> "tts_btn_previewing"
                                                                isError -> "tts_btn_retry"
                                                                else -> "tts_btn_preview"
                                                            }
                                                        )
                                                    )
                                                }

                                                TextButton(
                                                    onClick = {
                                                        IrisVoiceManager.setMappedVoice(
                                                            context,
                                                            currentTone,
                                                            sessionModel.currentLang,
                                                            voice.name,
                                                            currentEngine,
                                                            voice.locale.toString()
                                                        )
                                                        mappedVoiceName = voice.name
                                                        val previewText = when (currentTone) {
                                                            "friendly" -> sessionModel.tr("voice_preview_female_friendly")
                                                            "calm" -> sessionModel.tr("voice_preview_female_calm")
                                                            "friendly_male" -> sessionModel.tr("voice_preview_male_friendly")
                                                            else -> sessionModel.tr("voice_preview_male_calm")
                                                        }
                                                        IrisVoiceManager.speak(context, previewText, sessionModel.currentLang, currentTone, ttsEnabled = true, forcePlay = true)
                                                    },
                                                    enabled = hasPreviewed || isMapped
                                                ) {
                                                    Text(
                                                        sessionModel.tr(
                                                            when {
                                                                isMapped -> "tts_btn_connected"
                                                                hasPreviewed -> "tts_btn_connect"
                                                                else -> "tts_btn_preview_first"
                                                            }
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = sessionModel.tr("tts_no_voices_installed"),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLumiStudioDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 24h AI Eye Fatigue Deep Report Dialog
    if (showFatigueReportDialog) {
        AlertDialog(
            onDismissRequest = { showFatigueReportDialog = false },
            title = { Text(sessionModel.tr("pro_report_dialog_title"), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val statusMsg = if (reportModelState == GeminiNanoCoachManager.ModelState.AVAILABLE) {
                        sessionModel.tr("ai_status_on_device_active")
                    } else {
                        sessionModel.tr("ai_status_local_fallback")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = statusMsg,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    if (isGeneratingReport) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Text(
                            text = fatigueReportText,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = sessionModel.tr("buddy_chat_disclaimer"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFatigueReportDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            },
            dismissButton = {
                if (!isGeneratingReport) {
                    TextButton(onClick = { showReportAiDialog = true }) {
                        Text(sessionModel.tr("ai_report_btn"))
                    }
                }
            }
        )
    }

    if (showReportAiDialog) {
        AiResponseReportDialog(
            tr = sessionModel::tr,
            onHideOnly = {
                showReportAiDialog = false
                showFatigueReportDialog = false
                Toast.makeText(context, sessionModel.tr("ai_report_submitted_toast"), Toast.LENGTH_SHORT).show()
            },
            onSendEmail = { reason ->
                showReportAiDialog = false
                openAiReportEmail(
                    context = context,
                    reason = reason,
                    excerpt = fatigueReportText,
                    fallbackMessage = sessionModel.tr("settings_feedback_no_app")
                )
            },
            onDismiss = { showReportAiDialog = false }
        )
    }
}

/**
 * Renders the EXACT adaptive launcher icon drawable registered in AndroidManifest.xml
 * so the in-app Sanctuary preview matches the user's home screen icon 1:1.
 */
@Composable
fun AdaptiveLauncherIconPreview(
    theme: AppIconTheme,
    size: Dp = 40.dp
) {
    val context = LocalContext.current
    val bitmap = remember(theme.launcherIconRes) {
        runCatching {
            ContextCompat.getDrawable(context, theme.launcherIconRes)?.toBitmap(width = 144, height = 144)?.asImageBitmap()
        }.getOrNull()
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(id = theme.backgroundRes),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.fillMaxSize()
            )
            Icon(
                painter = painterResource(id = theme.foregroundRes),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MetricMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ProToolkitCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isUnlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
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
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                if (!isUnlocked) {
                    IrisPill("PRO")
                }
            }
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
