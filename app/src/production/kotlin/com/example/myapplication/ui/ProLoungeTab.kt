package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isUnlocked = subscriptionState.isUnlocked

    var activeIconIndex by remember { mutableIntStateOf(DynamicIconManager.getActiveIconIndex(context)) }
    var showOutingPreviewDialog by remember { mutableStateOf(false) }

    val totalRecordsCount = sessionModel.records.size
    val snowmanCollection by SnowmanGalleryManager.collectionList.collectAsState()

    val membershipBanner: @Composable () -> Unit = {
        val status = subscriptionState.status
        val isYearly = subscriptionState.activeBasePlanId == com.example.myapplication.billing.BillingManager.BASE_PLAN_YEARLY
        val badgeText = when (status) {
            com.example.myapplication.model.SubscriptionStatus.TRIAL -> sessionModel.tr("pro_trial_badge")
            com.example.myapplication.model.SubscriptionStatus.ACTIVE -> if (isYearly) "PRO · 1Y" else "PRO · 1M"
            com.example.myapplication.model.SubscriptionStatus.CANCELED -> sessionModel.tr("pro_trial_badge")
            com.example.myapplication.model.SubscriptionStatus.BILLING_RETRY -> "RETRY"
            else -> sessionModel.tr("pro_free_badge")
        }
        val titleText = when (status) {
            com.example.myapplication.model.SubscriptionStatus.TRIAL ->
                sessionModel.tr("sub_status_trial_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
            com.example.myapplication.model.SubscriptionStatus.ACTIVE ->
                if (isYearly) sessionModel.tr("sub_status_active_yearly") else sessionModel.tr("sub_status_active_monthly")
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
        }
        val subText = when (status) {
            com.example.myapplication.model.SubscriptionStatus.TRIAL -> sessionModel.tr("pro_pass_welcome_sub")
            com.example.myapplication.model.SubscriptionStatus.ACTIVE ->
                if (isYearly) sessionModel.tr("pro_pass_active_sub") else sessionModel.tr("paywall_deferred_note")
            com.example.myapplication.model.SubscriptionStatus.CANCELED -> sessionModel.tr("paywall_data_preserved_note")
            com.example.myapplication.model.SubscriptionStatus.BILLING_RETRY -> sessionModel.tr("billing_manage_sub_btn")
            else -> sessionModel.tr("pro_pass_free_sub")
        }
        val showSubscribeCta = !isYearly
        val ctaLabel = when {
            status == com.example.myapplication.model.SubscriptionStatus.TRIAL ||
                status == com.example.myapplication.model.SubscriptionStatus.ACTIVE ->
                sessionModel.tr("paywall_cta_switch_annual")
            else -> sessionModel.tr("pro_pass_upgrade_btn")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF334155),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = titleText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = subText,
                    fontSize = 12.5.sp,
                    color = Color(0xFF94A3B8)
                )

                if (showSubscribeCta) {
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        IrisAdaptiveButtonLabel(
                            text = ctaLabel,
                            shortText = sessionModel.tr("pro_subscribe_btn_short"),
                            baseFontSize = 13.5.sp,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }
        }
    }

    val aiCoachVipCard: @Composable () -> Unit = {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFF38BDF8), Color(0xFFA855F7))))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF311042))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFFFFD700).copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = sessionModel.tr("pro_vip_card_title"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = sessionModel.tr("pro_vip_card_sub"),
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }
                        Surface(
                            color = Color(0xFF9333EA),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("badge_exclusive"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = sessionModel.tr("pro_vip_card_bullets"),
                        fontSize = 12.5.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isUnlocked) showOutingPreviewDialog = true else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            IrisAdaptiveButtonLabel(
                                text = sessionModel.tr("pro_vip_btn_outing"),
                                shortText = sessionModel.tr("pro_vip_btn_outing_short"),
                                baseFontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Button(
                            onClick = {
                                if (isUnlocked) onOpenAiCoach() else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            IrisAdaptiveButtonLabel(
                                text = sessionModel.tr("pro_vip_btn_chat"),
                                shortText = sessionModel.tr("pro_vip_btn_chat_short"),
                                baseFontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    val lumiFriendsCarouselCard: @Composable () -> Unit = {
        val pagerState = rememberPagerState(pageCount = { 12 })

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("gallery_title"),
                subtitle = sessionModel.tr("gallery_subtitle"),
                badge = if (isUnlocked) sessionModel.tr("pro_gallery_count_fmt").format(snowmanCollection.size) else "PRO"
            )
            IrisBodyText(sessionModel.tr("gallery_instruction"))

            Spacer(modifier = Modifier.height(6.dp))

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            ) { page ->
                val themeId = page + 1
                val normalizedId = SnowmanGalleryManager.normalizeThemeId(themeId)
                val collectedItem = snowmanCollection.find { SnowmanGalleryManager.normalizeThemeId(it.themeId) == normalizedId }
                val isCollected = collectedItem != null

                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val scale = kotlin.math.max(0.92f, 1f - pageOffset * 0.12f)
                val alpha = kotlin.math.max(0.6f, 1f - pageOffset * 0.3f)

                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCollected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (isCollected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (isCollected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "No.%02d".format(normalizedId),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCollected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (isCollected) {
                                Text(
                                    text = sessionModel.tr("pro_star_level_fmt").format(collectedItem.starLevel),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFC107)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr("pro_locked_label"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }

                        // Interactive 3D Canvas Showcase
                        val canInteract3D = isUnlocked && isCollected
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = if (canInteract3D) 0.6f else 0.25f))
                                .let { mod ->
                                    if (!isUnlocked) mod.clickable { onOpenPaywall() } else mod
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Snowman3DInteractiveCanvas(
                                progressStage = 5,
                                themeId = normalizedId,
                                size = 190.dp,
                                interactive = canInteract3D,
                                show3DBadge = canInteract3D,
                                lockedSilhouette = !isCollected || !isUnlocked,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isCollected) {
                                    sessionModel.tr(collectedItem.themeTitleKey)
                                        .ifBlank { sessionModel.tr("pro_friend_collected_title_fmt").format(normalizedId) }
                                } else {
                                    sessionModel.tr("pro_friend_locked_title_fmt").format(normalizedId)
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCollected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCollected) {
                                    sessionModel.tr("pro_friend_collected_date_fmt").format(collectedItem.completedAtStr)
                                } else {
                                    sessionModel.tr("pro_friend_unlock_hint")
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Swipe / Page Indicator Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(12) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (isSelected) 8.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                    )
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

        // 1. Membership Pass Banner at the Very Top
        membershipBanner()

        // 2. AI Coach Lumi VIP Promotion Card (2nd Position)
        aiCoachVipCard()

        // 3. Lumi Friends Gallery with Interactive 3D Carousel (3rd Position)
        lumiFriendsCarouselCard()

        // 4. Sanctuary Icons Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("sanctuary_card_title"),
                subtitle = sessionModel.tr("sanctuary_icons_sub"),
                badge = if (!isUnlocked) "PRO" else sessionModel.tr("pro_sanctuary_count_fmt").format(totalRecordsCount),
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
    }

    // In-App Floating Dust Outing Mode Preview Dialog
    if (showOutingPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showOutingPreviewDialog = false },
            title = {
                Text(sessionModel.tr("pro_outing_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = sessionModel.tr("pro_outing_dialog_body"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Glowing Dust Orb Preview Animation
                    InAppDustOrbPreview()

                    Text(
                        text = sessionModel.tr("pro_outing_dialog_perm_note"),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showOutingPreviewDialog = false
                            if (com.example.myapplication.service.IrisBuddyOverlayService.canDrawOverlays(context)) {
                                com.example.myapplication.service.IrisBuddyOverlayService.start(context)
                                Toast.makeText(context, sessionModel.tr("pro_outing_started_toast"), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, sessionModel.tr("pro_outing_perm_needed_toast"), Toast.LENGTH_LONG).show()
                                com.example.myapplication.service.IrisBuddyOverlayService.openOverlayPermissionSettings(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(sessionModel.tr("pro_outing_start_btn"), fontWeight = FontWeight.Bold)
                    }

                    TextButton(
                        onClick = { showOutingPreviewDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun InAppDustOrbPreview() {
    val infiniteTransition = rememberInfiniteTransition(label = "in_app_dust")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dust_pulse"
    )

    Box(
        modifier = Modifier
            .size(130.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF6EE7B7).copy(alpha = 0.8f),
                        Color(0xFF38BDF8).copy(alpha = 0.4f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((65 * pulse).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White, Color(0xFFA7F3D0))
                    )
                )
        )
    }
}

@Composable
private fun AdaptiveLauncherIconPreview(theme: AppIconTheme, size: Dp) {
    val context = LocalContext.current
    val bitmap = remember(theme.index) {
        try {
            val drawableId = when (theme.index) {
                1 -> R.drawable.ic_launcher_theme_1
                2 -> R.drawable.ic_launcher_theme_2
                3 -> R.drawable.ic_launcher_theme_3
                4 -> R.drawable.ic_launcher_theme_4
                5 -> R.drawable.ic_launcher_theme_5
                6 -> R.drawable.ic_launcher_theme_6
                7 -> R.drawable.ic_launcher_theme_7
                8 -> R.drawable.ic_launcher_theme_8
                9 -> R.drawable.ic_launcher_theme_9
                else -> R.drawable.ic_launcher_theme_10
            }
            ContextCompat.getDrawable(context, drawableId)?.toBitmap()?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(6.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
