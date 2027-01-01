package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.session.GuidedSessionViewModel

import androidx.compose.runtime.*

private val PlanBg = Color(0xFF070E0D)
private val PlanMint = Color(0xFF83ECCB)
private val PlanMintDeep = Color(0xFF28B88E)
private val PlanMintOnBtn = Color(0xFF062118)
private val PlanGlass = Color(0xFF141E1C)
private val PlanBorder = Color(0xFF233B34)
private val PlanTextPrimary = Color(0xFFF3FAF7)
private val PlanTextSecondary = Color(0xFF9EB3AC)
private val PlanTextMuted = Color(0xFF6B8079)

/**
 * Dedicated Plan Selection & Subscription Management screen opened from Pro Lounge / Home badge.
 * - Highlights Monthly ($3.99) first so users never feel pressured into Annual.
 * - Shows exact period start ~ end dates (`yyyy.MM.dd ~ yyyy.MM.dd`).
 * - Trial & Annual users can choose Monthly or Annual; Monthly users can switch to Annual.
 */
@Composable
fun AnnualPlanManageScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSelectPlanClicked: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val productDetails by sessionModel.billingManager.productDetailsList.collectAsState()
    val billingError by sessionModel.billingManager.billingErrorMessage.collectAsState()
    val initialPurchaseSuccessCount = remember { sessionModel.billingManager.purchaseSuccessCount.value }
    val purchaseSuccessCount by sessionModel.billingManager.purchaseSuccessCount.collectAsState()

    androidx.compose.runtime.LaunchedEffect(purchaseSuccessCount) {
        if (purchaseSuccessCount > initialPurchaseSuccessCount) {
            Toast.makeText(context, sessionModel.tr("billing_purchase_success"), Toast.LENGTH_LONG).show()
            onClose()
        }
    }

    val annualDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_YEARLY) ?: "$24.99"
    }
    val monthlyDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_MONTHLY) ?: "$3.99"
    }
    val isTrial = subscriptionState.status == SubscriptionStatus.TRIAL
    val isAlreadyYearly = subscriptionState.isUnlocked &&
        !isTrial &&
        subscriptionState.activeBasePlanId == BillingManager.BASE_PLAN_YEARLY
    val isAlreadyMonthly = subscriptionState.isUnlocked &&
        !isTrial &&
        subscriptionState.activeBasePlanId != BillingManager.BASE_PLAN_YEARLY

    // Trial or Yearly users can pick between Monthly and Yearly (Monthly emphasized by default);
    // Monthly users see Annual upgrade option.
    var selectedPlanKey by remember(isTrial, isAlreadyYearly, isAlreadyMonthly) {
        mutableStateOf(
            if (isAlreadyMonthly) BillingManager.BASE_PLAN_YEARLY else BillingManager.BASE_PLAN_MONTHLY
        )
    }

    val currentStatusLabel = when (subscriptionState.status) {
        SubscriptionStatus.TRIAL -> sessionModel.tr("sub_status_trial_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
        SubscriptionStatus.ACTIVE -> if (isAlreadyYearly) {
            sessionModel.tr("sub_status_active_yearly")
        } else {
            sessionModel.tr("sub_status_active_monthly")
        }
        SubscriptionStatus.CANCELED -> sessionModel.tr("sub_status_canceled")
        SubscriptionStatus.BILLING_RETRY -> sessionModel.tr("sub_status_billing_retry")
        else -> sessionModel.tr("plan_pro")
    }
    val periodRange = remember(subscriptionState) { subscriptionState.formattedPeriodRange() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1614), PlanBg, PlanBg))),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PlanMintDeep.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.14f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.widthIn(max = 520.dp),
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val primaryCtaLabel = if (selectedPlanKey == BillingManager.BASE_PLAN_MONTHLY) {
                        sessionModel.tr("sub_cta_select_monthly").format(monthlyDynamicPrice)
                    } else {
                        sessionModel.tr("sub_cta_select_yearly").format(annualDynamicPrice)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(27.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7), Color(0xFF72E5C0))
                                )
                            )
                            .clickable { onSelectPlanClicked(selectedPlanKey) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = primaryCtaLabel,
                            color = PlanMintOnBtn,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = sessionModel.tr("btn_close"), tint = PlanTextSecondary)
                    }
                }

                // Header Pill
                Surface(
                    color = Color(0xFF152A22),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, PlanMint.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
                        Text(
                            text = sessionModel.tr("sub_plan_choose_title"),
                            color = Color(0xFFD5F9EC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentStatusLabel,
                        color = PlanTextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 28.sp
                    )
                    if (!periodRange.isNullOrBlank()) {
                        Surface(
                            color = PlanGlass,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, PlanMint.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = sessionModel.tr("sub_period_fmt").format(
                                    periodRange.substringBefore(" ~ "),
                                    periodRange.substringAfter(" ~ ")
                                ),
                                color = PlanMint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Plan Option Cards:
                // - Trial & Yearly users: Monthly (highlighted first) + Annual
                // - Monthly users: Monthly (current badge) + Annual (selectable upgrade)
                @Composable
                fun PlanSelectCard(
                    planKey: String,
                    title: String,
                    priceLine: String,
                    descLine: String,
                    badge: String?,
                    isCurrent: Boolean,
                    enabled: Boolean
                ) {
                    val isSelected = selectedPlanKey == planKey
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled) { selectedPlanKey = planKey },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Color(0xFF162723) else PlanGlass,
                        border = BorderStroke(
                            if (isSelected) 1.6.dp else 1.dp,
                            if (isSelected) PlanMint else PlanBorder
                        ),
                        shadowElevation = if (isSelected) 6.dp else 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (planKey == BillingManager.BASE_PLAN_MONTHLY) {
                                Image(
                                    painter = painterResource(id = R.drawable.onboarding_gift_3d),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            } else {
                                Surface(
                                    color = PlanMint.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Star, null, tint = PlanMint, modifier = Modifier.size(26.dp))
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = title,
                                        color = PlanTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val pillLabel = if (isCurrent) sessionModel.tr("sub_plan_current_badge") else badge
                                    if (!pillLabel.isNullOrBlank()) {
                                        Surface(
                                            color = PlanMint.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = pillLabel,
                                                color = PlanMint,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = priceLine,
                                    color = PlanTextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = descLine,
                                    color = PlanTextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = if (enabled) ({ selectedPlanKey = planKey }) else null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PlanMint,
                                    unselectedColor = PlanTextMuted
                                )
                            )
                        }
                    }
                }

                // 1. Monthly Card (always visible & prominent)
                PlanSelectCard(
                    planKey = BillingManager.BASE_PLAN_MONTHLY,
                    title = sessionModel.tr("sub_plan_monthly_title"),
                    priceLine = "$monthlyDynamicPrice / ${sessionModel.tr("paywall_period_month")}",
                    descLine = sessionModel.tr("sub_plan_monthly_desc_fmt").format(monthlyDynamicPrice),
                    badge = sessionModel.tr("sub_plan_recommended_badge"),
                    isCurrent = isAlreadyMonthly,
                    enabled = !isAlreadyMonthly
                )

                // 2. Annual Card
                PlanSelectCard(
                    planKey = BillingManager.BASE_PLAN_YEARLY,
                    title = sessionModel.tr("sub_plan_yearly_title"),
                    priceLine = "$annualDynamicPrice / ${sessionModel.tr("paywall_period_year")}",
                    descLine = sessionModel.tr("sub_plan_yearly_desc_fmt").format(annualDynamicPrice),
                    badge = null,
                    isCurrent = isAlreadyYearly,
                    enabled = true
                )

                // Benefit Checklist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        sessionModel.tr("onb_s4_check_1"),
                        sessionModel.tr("onb_s4_check_2"),
                        sessionModel.tr("onb_s4_check_3")
                    ).forEach { benefit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PlanMint, modifier = Modifier.size(18.dp))
                            Text(
                                text = benefit,
                                color = Color(0xFFE3F2ED),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = PlanTextMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = sessionModel.tr("paywall_deferred_note"),
                            color = PlanTextSecondary,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Start,
                            lineHeight = 17.sp
                        )
                        Text(
                            text = sessionModel.tr("onb_s4_notice"),
                            color = PlanTextSecondary,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Start,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Clear, self-explanatory 2-row subscription utility card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = PlanGlass.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, PlanBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row 1: Restore previous paid subscription
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sessionModel.billingManager.restorePurchases { restored ->
                                        val msgKey = if (restored) "paywall_restore_found" else "paywall_restore_empty"
                                        Toast.makeText(context, sessionModel.tr(msgKey), Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_refresh),
                                contentDescription = null,
                                tint = PlanMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("sub_util_restore_title"),
                                    color = PlanTextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = sessionModel.tr("sub_util_restore_desc"),
                                    color = PlanTextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = PlanTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.8.dp,
                            color = PlanBorder
                        )

                        // Row 2: Cancel plan or change payment method in Google Play
                        var showChurnFeedbackDialog by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (com.example.myapplication.data.RemoteAppConfigManager.config.value.enableChurnSurvey) {
                                        showChurnFeedbackDialog = true
                                    } else if (!BillingManager.openPlaySubscriptionManagement(context)) {
                                        Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_settings),
                                contentDescription = null,
                                tint = PlanMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("sub_util_manage_title"),
                                    color = PlanTextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = sessionModel.tr("sub_util_manage_desc"),
                                    color = PlanTextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = PlanTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (showChurnFeedbackDialog) {
                            ChurnFeedbackDialog(
                                sessionModel = sessionModel,
                                eventType = "CANCEL_SUBSCRIPTION",
                                onDismiss = { showChurnFeedbackDialog = false },
                                onContinue = {
                                    showChurnFeedbackDialog = false
                                    if (!BillingManager.openPlaySubscriptionManagement(context)) {
                                        Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }

                if (!billingError.isNullOrBlank()) {
                    val resolvedError = if (billingError!!.startsWith("billing_err_")) {
                        sessionModel.tr(billingError!!)
                    } else {
                        billingError!!
                    }
                    Text(
                        text = resolvedError,
                        color = Color(0xFFFB7185),
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
