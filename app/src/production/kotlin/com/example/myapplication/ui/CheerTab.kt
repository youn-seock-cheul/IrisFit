package com.example.myapplication.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.SnowmanCollectionItem
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.data.SnowmanSoundManager
import com.example.myapplication.session.GuidedSessionViewModel
import java.net.URLEncoder
import kotlinx.coroutines.delay

/**
 * Minimalist 3D Snowman Cheer Hub (v2.2)
 * - Ultra-clean centerpiece hero with true finger-rotatable 360° 3D Snowman.
 * - Profile name & #tag editor, cross-phone deep-link cheer delivery, and bottom-sheet flows.
 * - Pro-only permanent 3D collection retention (Free tier clears collection upon reset/expiry).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheerTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit = {},
    onStartEyeHabit: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }

    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val billingSettled by sessionModel.entitlementManager.billingSyncSettled.collectAsState()
    val isProUnlocked = subscriptionState.isUnlocked

    LaunchedEffect(Unit) {
        GlobalCheerManager.init(context)
        SnowmanGalleryManager.init(context)
        SnowmanSoundManager.preload()
    }

    // Enforce Pro-only 3D collection retention ONLY after Billing sync has settled so paid users never lose collections on transient lag
    LaunchedEffect(isProUnlocked, billingSettled) {
        if (billingSettled) {
            SnowmanGalleryManager.enforceProCollectionPolicy(context, isProUnlocked)
        }
    }

    val persistedStage by GlobalCheerManager.snowmanStage.collectAsState()
    val dailySendGrowth by GlobalCheerManager.dailySendGrowthUsed.collectAsState()
    val dailyReplyGrowth by GlobalCheerManager.dailyReplyGrowthUsed.collectAsState()
    val receivedList by GlobalCheerManager.receivedCheersList.collectAsState()
    val cooldownSec by GlobalCheerManager.cooldownSeconds.collectAsState()
    val recentFriends by GlobalCheerManager.recentCheerFriends.collectAsState()
    val collectionList by SnowmanGalleryManager.collectionList.collectAsState()
    val isCollectionFrozen by SnowmanGalleryManager.isCollectionFrozen.collectAsState()
    val freezeDaysRemaining by SnowmanGalleryManager.freezeDaysRemaining.collectAsState()

    val snowmanStage = persistedStage.coerceIn(0, 5)
    val completedCycles = remember(collectionList.size, snowmanStage) {
        SnowmanGalleryManager.getCompletedCycleCount(context)
    }
    val currentThemeIdx = remember(collectionList.size, completedCycles, snowmanStage) {
        SnowmanGalleryManager.getOrRollPendingThemeId(context)
    }
    val hasCompletedEyeHabitToday = remember(sessionModel.records, sessionModel.today) {
        sessionModel.records.any { it.completedLocalDate == sessionModel.today }
    }
    val isReadyToUnbox = snowmanStage >= 5 && hasCompletedEyeHabitToday
    val currentThemeTitle = if (isReadyToUnbox) {
        sessionModel.tr(SnowmanGalleryManager.themeTitleKeyFor(currentThemeIdx))
    } else {
        sessionModel.tr("cheer_blindbox_mystery_title")
    }
    val unlockedZodiacMap = remember(collectionList) {
        collectionList.associateBy { SnowmanGalleryManager.normalizeThemeId(it.themeId) }
    }
    val unlockedZodiacCount = if (isProUnlocked || isCollectionFrozen) unlockedZodiacMap.size else 0

    val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
    val liveTag by GlobalCheerManager.myTagCodeState.collectAsState()
    val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { "IrisUser" } }
    val myTag = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showSendSheet by remember { mutableStateOf(false) }
    var showInboxSheet by remember { mutableStateOf(false) }
    var showGalleryDialog by remember { mutableStateOf(false) }
    var inspectedItem by remember { mutableStateOf<SnowmanCollectionItem?>(null) }

    fun shareCrossPhoneCheer(message: String, targetName: String? = null) {
        val encFrom = URLEncoder.encode(myNick, "UTF-8")
        val encMsg = URLEncoder.encode(message, "UTF-8")
        val deepLink = "irisfit://cheer?from=$encFrom&msg=$encMsg"
        val greeting = if (!targetName.isNullOrBlank()) {
            sessionModel.tr("cheer_share_target_prefix_fmt").format(targetName) + "\n"
        } else {
            ""
        }
        val shareBody = "$greeting${sessionModel.tr("cheer_share_body_fmt").format(myNick, message, deepLink)}"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, sessionModel.tr("cheer_share_subject"))
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, sessionModel.tr("cheer_share_chooser")))
        }.onFailure {
            Toast.makeText(context, sessionModel.tr("settings_feedback_no_app"), Toast.LENGTH_SHORT).show()
        }
    }

    IrisAdaptiveScrollContainer(modifier = modifier) { metrics ->
        IrisScreenHeader(sessionModel.tr("cheer_header"), sessionModel.tr("cheer_sub"))

        // 1. Top Minimalist 3D Collection Banner
        Surface(
            onClick = { showGalleryDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = sessionModel.tr("gallery_dialog_title"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isProUnlocked) sessionModel.tr("cheer_zodiac_short_label") else sessionModel.tr("cheer_pro_keep_short"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = sessionModel.tr("quick_profile_unlocked_fmt").format(unlockedZodiacCount, SnowmanGalleryManager.TOTAL_ZODIAC_THEMES),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 2. Centerpiece Minimalist 3D Snowman Showcase Card
        IrisCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentThemeTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("cheer_stage_fmt").format(snowmanStage),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // True 3D Finger-Rotatable 12-Zodiac Figurine (Blind-Box Mystery Silhouette until Stage 5 + Eye Habit!)
                Snowman3DInteractiveCanvas(
                    progressStage = snowmanStage,
                    themeId = currentThemeIdx,
                    size = if (metrics.widthDp < 360.dp) 204.dp else 232.dp,
                    interactive = true,
                    show3DBadge = true,
                    mysteryPreview = !isReadyToUnbox
                )

                Text(
                    text = sessionModel.tr("cheer_3d_rotate_hint"),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Clean 5-Step Progress Segments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(5) { step ->
                        val filled = step < snowmanStage
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp),
                            shape = RoundedCornerShape(3.dp),
                            color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {}
                    }
                }

                // Transparent Daily Growth Rhythm Pill (+1 Send / +1 Mutual Reply = max +2/day)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr("cheer_daily_growth_pill_fmt").format(
                                (dailySendGrowth + dailyReplyGrowth).coerceAtMost(2),
                                dailySendGrowth,
                                dailyReplyGrowth
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (hasCompletedEyeHabitToday) {
                                sessionModel.tr("cheer_habit_done_badge")
                            } else {
                                sessionModel.tr("cheer_habit_needed_badge")
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasCompletedEyeHabitToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Stage 5 Completion Action (Habit Gate -> Blind-Box Unboxing & Pro Permanent Collection)
                if (snowmanStage >= 5) {
                    Surface(
                        color = when {
                            !hasCompletedEyeHabitToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            isProUnlocked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                !hasCompletedEyeHabitToday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                isProUnlocked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!hasCompletedEyeHabitToday) {
                                Text(
                                    text = sessionModel.tr("cheer_habit_gate_notice"),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = onStartEyeHabit,
                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(sessionModel.tr("cheer_habit_gate_cta"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                Text(
                                    text = if (isProUnlocked) {
                                        sessionModel.tr("cheer_stage5_pro_ready")
                                    } else {
                                        sessionModel.tr("cheer_stage5_free_notice")
                                    },
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isProUnlocked) {
                                    Button(
                                        onClick = {
                                            val result = SnowmanGalleryManager.archiveBlindBoxSnowman(context, recentFriends)
                                            GlobalCheerManager.resetCurrentSnowmanCycle(context)
                                            if (result != null) {
                                                val title = sessionModel.tr(result.item.themeTitleKey)
                                                val toastText = if (result.isStarUpgrade) {
                                                    sessionModel.tr("cheer_star_upgraded_toast_fmt").format(title, result.item.starLevel)
                                                } else {
                                                    sessionModel.tr("cheer_archived_toast_fmt").format(title)
                                                }
                                                Toast.makeText(context, toastText, Toast.LENGTH_LONG).show()
                                                // Immediately reveal the unboxed 12-Zodiac figurine in 360° 3D!
                                                inspectedItem = result.item
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(sessionModel.tr("cheer_unbox_pro_btn"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onOpenPaywall,
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            IrisAdaptiveButtonLabel(
                                                text = sessionModel.tr("cheer_upgrade_keep_btn"),
                                                shortText = sessionModel.tr("cheer_upgrade_keep_short"),
                                                baseFontSize = 12.5.sp,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                SnowmanGalleryManager.clearCollection(context)
                                                GlobalCheerManager.resetCurrentSnowmanCycle(context)
                                                Toast.makeText(context, sessionModel.tr("cheer_free_reset_toast"), Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            IrisAdaptiveButtonLabel(
                                                text = sessionModel.tr("cheer_free_reset_btn"),
                                                shortText = sessionModel.tr("cheer_free_reset_short"),
                                                baseFontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ONLY 2 Clean Primary Actions (Progressive Disclosure via Bottom Sheets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showSendSheet = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        val sendFull = if (cooldownSec > 0) {
                            sessionModel.tr("cheer_cooldown_fmt").format(cooldownSec)
                        } else {
                            sessionModel.tr("cheer_send_btn_short")
                        }
                        IrisAdaptiveButtonLabel(
                            text = sendFull,
                            baseFontSize = 13.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    OutlinedButton(
                        onClick = { showInboxSheet = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (receivedList.isNotEmpty()) Icons.Rounded.MarkEmailUnread else Icons.Rounded.MailOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("cheer_inbox_btn_fmt").format(receivedList.size),
                            shortText = sessionModel.tr("cheer_inbox_btn_short_fmt").format(receivedList.size),
                            baseFontSize = 13.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }
    }

    // 1. Profile Name Editor Dialog (Option 2: Display Name Model)
    if (showProfileDialog) {
        val defaultTag = remember {
            if (myTag.isBlank() || myTag == "4821") {
                (1000..9999).random().toString()
            } else {
                myTag
            }
        }
        var nickInput by remember { mutableStateOf(myNick) }
        var isSavingProfile by remember { mutableStateOf(false) }
        var syncStatusState by remember { mutableIntStateOf(0) } // 0: checking, 1: ok, 2: error

        LaunchedEffect(Unit) {
            syncStatusState = 0
            com.example.myapplication.data.FirebaseCheerRepository.checkConnectionStatus { success, _ ->
                syncStatusState = if (success) 1 else 2
            }
        }

        val saveProfile: (Boolean) -> Unit = { shareAfterSave ->
            val cleanN = nickInput.trim()
            val cleanT = defaultTag
            if (cleanN.isBlank()) {
                Toast.makeText(context, sessionModel.tr("cheer_profile_nick_empty"), Toast.LENGTH_SHORT).show()
            } else if (!isSavingProfile) {
                isSavingProfile = true
                GlobalCheerManager.updateMyProfile(context, cleanN, cleanT) { _, _ ->
                    isSavingProfile = false
                    showProfileDialog = false
                    if (shareAfterSave) {
                        shareCrossPhoneCheer(
                            message = GlobalCheerManager.getFixedSendMessages(sessionModel.currentLang).first()
                        )
                    } else {
                        Toast.makeText(
                            context,
                            sessionModel.tr("cheer_profile_saved_fmt").format(cleanN),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            icon = { Icon(imageVector = Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(sessionModel.tr("cheer_profile_dialog_title"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Dynamic Firestore sync status indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        val (dotColor, statusText) = when (syncStatusState) {
                            1 -> androidx.compose.ui.graphics.Color(0xFF4CAF50) to "Firestore 서버 동기화 정상"
                            2 -> androidx.compose.ui.graphics.Color(0xFFF44336) to "Firestore 서버 연결 오류 (인증/네트워크 확인 필요)"
                            else -> androidx.compose.ui.graphics.Color(0xFFFF9800) to "Firestore 서버 연결 상태 확인 중…"
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = statusText,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }

                    Text(
                        text = "친구들이 나를 알아볼 수 있도록 표시용 닉네임을 지정해 주세요.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Option A: Google Account Ownership Card / Button at the top
                    val firebaseUser = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }
                    var isGoogleLinked by remember {
                        mutableStateOf(firebaseUser?.providerData?.any { it.providerId == "google.com" } == true)
                    }
                    var googleEmail by remember {
                        mutableStateOf(firebaseUser?.providerData?.firstOrNull { it.providerId == "google.com" }?.email.orEmpty())
                    }
                    var isGoogleConnecting by remember { mutableStateOf(false) }

                    if (isGoogleLinked) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🔵", fontSize = 14.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Google 소셜 계정 연동됨", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(googleEmail.ifBlank { "프로필 안전 보관 중" }, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(
                                    onClick = {
                                        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                                        isGoogleLinked = false
                                        googleEmail = ""
                                        Toast.makeText(context, "Google 계정 연동이 해제되었습니다.", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("연동 해제", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                isGoogleConnecting = true
                                com.example.myapplication.data.GoogleAuthManager.signInWithGoogle(context) { success, user, errorMsg ->
                                    isGoogleConnecting = false
                                    if (success && user != null) {
                                        isGoogleLinked = true
                                        googleEmail = user.email.orEmpty()
                                        val gName = user.displayName.orEmpty()
                                        if (gName.isNotBlank()) {
                                            nickInput = gName.take(16)
                                        }
                                        syncStatusState = 1
                                        Toast.makeText(context, "Google 계정과 연동되었습니다! (구글 이름으로 자동 입력됨)", Toast.LENGTH_SHORT).show()
                                    } else if (errorMsg != null) {
                                        Toast.makeText(context, "Google 연동 안내: $errorMsg", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isGoogleConnecting,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isGoogleConnecting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Text("G ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Google 계정 연결하기", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedTextField(
                        value = nickInput,
                        onValueChange = { if (it.length <= 16) nickInput = it },
                        label = { Text(sessionModel.tr("cheer_profile_nick_label")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { saveProfile(true) },
                        enabled = !isSavingProfile && nickInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(sessionModel.tr("cheer_share_my_profile_btn"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { saveProfile(false) },
                    enabled = !isSavingProfile && nickInput.isNotBlank()
                ) {
                    Text(sessionModel.tr("btn_save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }

    // 2. Send Cheer ModalBottomSheet (Strict Verified Friend Lookup + Cross-Phone Link)
    if (showSendSheet) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedTarget by remember { mutableStateOf("") }
        var remoteVerifiedTarget by remember { mutableStateOf("") }
        var isCheckingHandle by remember { mutableStateOf(false) }
        var isSending by remember { mutableStateOf(false) }
        var lookupSequence by remember { mutableIntStateOf(0) }
        var hasSearched by remember { mutableStateOf(false) }
        val presetMessages = remember(sessionModel.currentLang) {
            GlobalCheerManager.getFixedSendMessages(sessionModel.currentLang)
        }
        var selectedMsgIndex by remember { mutableIntStateOf(0) }

        LaunchedEffect(showSendSheet) {
            if (showSendSheet) {
                searchQuery = ""
                selectedTarget = ""
                remoteVerifiedTarget = ""
                hasSearched = false
                isCheckingHandle = false
            }
        }

        val isSelfTyped = searchQuery.isNotBlank() && GlobalCheerManager.isSelfHandle(context, searchQuery)

        val performSearch: () -> Unit = {
            val query = searchQuery.trim()
            if (query.isNotBlank()) {
                hasSearched = true
                if (GlobalCheerManager.isSelfHandle(context, query)) {
                    isCheckingHandle = false
                    remoteVerifiedTarget = ""
                    selectedTarget = ""
                } else {
                    isCheckingHandle = true
                    remoteVerifiedTarget = ""
                    val sequence = ++lookupSequence
                    GlobalCheerManager.resolveRegisteredRecipient(context, query) { handle ->
                        if (sequence == lookupSequence) {
                            isCheckingHandle = false
                            if (!handle.isNullOrBlank() && !GlobalCheerManager.isSelfHandle(context, handle)) {
                                remoteVerifiedTarget = handle
                                selectedTarget = handle
                            } else {
                                remoteVerifiedTarget = ""
                                selectedTarget = ""
                            }
                        }
                    }
                }
            }
        }

        val localSearchResults = remember(searchQuery, recentFriends) {
            GlobalCheerManager.searchUsersByPrefix(searchQuery, context)
                .filterNot { GlobalCheerManager.isSelfHandle(context, it) }
        }
        val searchResults = (localSearchResults + remoteVerifiedTarget)
            .filter { it.isNotBlank() && !GlobalCheerManager.isSelfHandle(context, it) }
            .distinctBy { it.lowercase() }
        val isVerifiedSelected = selectedTarget.isNotBlank() && !isSelfTyped &&
            (GlobalCheerManager.isVerifiedRecipient(context, selectedTarget) ||
                selectedTarget.equals(remoteVerifiedTarget, ignoreCase = true))

        ModalBottomSheet(onDismissRequest = { showSendSheet = false }) {
            val sendScrollState = rememberScrollState()
            IrisScrollMoreBox(
                scrollState = sendScrollState,
                fadeColor = MaterialTheme.colorScheme.surfaceContainerLow,
                bottomPadding = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                        .verticalScroll(sendScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                Text(
                    text = sessionModel.tr("cheer_card3_title"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { input ->
                            searchQuery = input
                            hasSearched = false
                            selectedTarget = GlobalCheerManager.findExactVerifiedFriend(context, input).orEmpty()
                        },
                        placeholder = { Text(sessionModel.tr("cheer_search_placeholder"), fontSize = 12.5.sp) },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (isVerifiedSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = performSearch,
                        enabled = searchQuery.isNotBlank() && !isCheckingHandle,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        if (isCheckingHandle) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(sessionModel.tr("btn_search"), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Show recent friends chips only if searchQuery is blank or matching multiple
                if (localSearchResults.isNotEmpty() && !isVerifiedSelected) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(localSearchResults) { handle ->
                            FilterChip(
                                selected = selectedTarget.equals(handle, ignoreCase = true),
                                onClick = {
                                    selectedTarget = handle
                                    searchQuery = handle
                                    hasSearched = true
                                },
                                leadingIcon = if (selectedTarget.equals(handle, ignoreCase = true)) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(handle, fontSize = 11.5.sp) }
                            )
                        }
                    }
                }

                // Clear, honest inline feedback for typos / self-handle / search result
                when {
                    isSelfTyped -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_err_self_send"),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    isCheckingHandle -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_checking_handle"),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    hasSearched && isVerifiedSelected -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_verified_recipient_fmt").format(selectedTarget),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                    hasSearched && !isVerifiedSelected -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_user_not_found_hint"),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    searchResults.isEmpty() -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_no_friends_yet_hint"),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Preset Message Selection (Clear Radio Card Style)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sessionModel.tr("cheer_select_preset_title"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    presetMessages.forEachIndexed { idx, msg ->
                        val isSelected = selectedMsgIndex == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMsgIndex = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = sessionModel.tr("cheer_selected_label"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        isSending = true
                        GlobalCheerManager.sendSelectedCheer(
                            context = context,
                            selectedMessage = presetMessages[selectedMsgIndex],
                            targetUserId = selectedTarget,
                            isPro = isProUnlocked
                        ) { ok, feedback ->
                            isSending = false
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            if (ok) {
                                showSendSheet = false
                            }
                        }
                    },
                    enabled = !isSending && cooldownSec <= 0 && isVerifiedSelected,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            cooldownSec > 0 -> sessionModel.tr("cheer_cooldown_fmt").format(cooldownSec)
                            isSending -> sessionModel.tr("cheer_checking_handle")
                            else -> sessionModel.tr("cheer_send_btn")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val msg = presetMessages[selectedMsgIndex]
                        val verifiedTarget = selectedTarget.takeIf { isVerifiedSelected }
                        if (cooldownSec <= 0) {
                            val grew = GlobalCheerManager.advanceSnowmanOnLinkShare(context, verifiedTarget)
                            if (!grew && snowmanStage < 5) {
                                Toast.makeText(context, sessionModel.tr("cheer_link_daily_cap_toast"), Toast.LENGTH_SHORT).show()
                            }
                        }
                        showSendSheet = false
                        shareCrossPhoneCheer(message = msg, targetName = verifiedTarget)
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    IrisAdaptiveButtonLabel(
                        text = sessionModel.tr("cheer_send_other_phone_btn"),
                        baseFontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            }
        }
    }

    // 3. Received Cheer Inbox ModalBottomSheet
    if (showInboxSheet) {
        ModalBottomSheet(onDismissRequest = { showInboxSheet = false }) {
            val inboxScrollState = rememberScrollState()
            IrisScrollMoreBox(
                scrollState = inboxScrollState,
                fadeColor = MaterialTheme.colorScheme.surfaceContainerLow,
                bottomPadding = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                        .verticalScroll(inboxScrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Text(
                    text = sessionModel.tr("cheer_inbox_title"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                if (receivedList.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MailOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = sessionModel.tr("cheer_inbox_empty"),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    showInboxSheet = false
                                    shareCrossPhoneCheer(GlobalCheerManager.getFixedSendMessages(sessionModel.currentLang).first())
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(sessionModel.tr("cheer_share_my_profile_btn"), fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    receivedList.forEach { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(item.maskedUserId, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(item.timeAgo, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(item.message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            GlobalCheerManager.sendThankReplyAndClearSlot(context, item.id) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(sessionModel.tr("cheer_reply_thanks_btn"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showInboxSheet = false
                                            shareCrossPhoneCheer(
                                                message = sessionModel.tr("cheer_reply_thanks_msg"),
                                                targetName = item.maskedUserId
                                            )
                                        },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(sessionModel.tr("cheer_reply_link_btn"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    // 4. 12-Zodiac 3D Snowman Collection Shelf Dialog (3x4 Grid, Pro-only retention, tap unlocked for 360° 3D inspection)
    if (showGalleryDialog) {
        AlertDialog(
            onDismissRequest = { showGalleryDialog = false },
            icon = { Icon(imageVector = Icons.Rounded.ViewInAr, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(sessionModel.tr("gallery_dialog_title"), fontWeight = FontWeight.Bold)
                    Text(
                        text = sessionModel.tr("cheer_zodiac_progress_fmt").format(unlockedZodiacCount),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            text = {
                val galleryScrollState = rememberScrollState()
                IrisScrollMoreBox(
                    scrollState = galleryScrollState,
                    fadeColor = MaterialTheme.colorScheme.surface,
                    bottomPadding = 4.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(galleryScrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    if (!isProUnlocked) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isCollectionFrozen && freezeDaysRemaining > 0) {
                                        sessionModel.tr("cheer_gallery_frozen_grace_fmt").format(freezeDaysRemaining)
                                    } else {
                                        sessionModel.tr("cheer_gallery_pro_only_desc")
                                    },
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Button(
                                    onClick = {
                                        showGalleryDialog = false
                                        onOpenPaywall()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(sessionModel.tr("cheer_upgrade_keep_btn"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 3 x 4 (12-Zodiac) Collector's Shelf Grid
                    SnowmanZodiacCatalog.all.chunked(3).forEach { rowSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSpecs.forEach { spec ->
                                val collectedItem = if (isProUnlocked) unlockedZodiacMap[spec.themeId] else null
                                val isCollected = collectedItem != null
                                val displayName = sessionModel.tr(spec.titleKey)
                                    .substringAfter(" ")
                                    .ifBlank { "No.${spec.themeId}" }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (collectedItem != null) {
                                                inspectedItem = collectedItem
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    sessionModel.tr("cheer_zodiac_locked_toast_fmt").format(sessionModel.tr(spec.titleKey)),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCollected) {
                                        spec.glowColor.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (isCollected) 1.5.dp else 1.dp,
                                        color = if (isCollected) spec.accentColor else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Snowman3DInteractiveCanvas(
                                            progressStage = 5,
                                            themeId = spec.themeId,
                                            size = 76.dp,
                                            interactive = false,
                                            show3DBadge = false,
                                            initialYawDeg = 0f,
                                            initialPitchDeg = 0f,
                                            lockedSilhouette = !isCollected,
                                            starLevel = collectedItem?.starLevel ?: 1
                                        )
                                        Text(
                                            text = String.format(java.util.Locale.US, "No.%02d", spec.themeId),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCollected) spec.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = displayName,
                                            fontSize = 10.sp,
                                            fontWeight = if (isCollected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCollected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isProUnlocked && collectionList.isEmpty()) {
                        Text(
                            text = sessionModel.tr("gallery_empty_desc"),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }
                }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGalleryDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }

    // 5. Full-360° 3D Collected Snowman Inspector Dialog (Grab & Rotate Left/Right/Up/Down!)
    inspectedItem?.let { item ->
        AlertDialog(
            onDismissRequest = { inspectedItem = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = sessionModel.tr(item.themeTitleKey),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.starLevel >= 2) {
                        Text(
                            text = "★${item.starLevel}",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Snowman3DInteractiveCanvas(
                        progressStage = 5,
                        themeId = item.themeId,
                        size = 248.dp,
                        interactive = true,
                        show3DBadge = true,
                        starLevel = item.starLevel
                    )
                    Text(
                        text = sessionModel.tr("cheer_3d_rotate_hint"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    val metaLine = buildString {
                        append("No.${item.no} · ★${item.starLevel} · ${item.completedAtStr}")
                        if (item.friendsList.isNotEmpty()) {
                            append(" · ")
                            append(item.friendsList.take(3).joinToString(", "))
                        }
                    }
                    Text(
                        text = metaLine,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(onClick = { inspectedItem = null }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }
}
