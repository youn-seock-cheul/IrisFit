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
 * Dedicated Annual Plan Upgrade & Subscription Management screen opened from Pro Lounge / Settings.
 * Kept strictly separate from the 1-5 Step Onboarding intro pager (PaywallScreen).
 */
@Composable
fun AnnualPlanManageScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSwitchToAnnualClicked: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val productDetails by sessionModel.billingManager.productDetailsList.collectAsState()
    val billingError by sessionModel.billingManager.billingErrorMessage.collectAsState()

    val annualDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_YEARLY) ?: "$24.99"
    }
    val monthlyDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_MONTHLY) ?: "$3.99"
    }
    val isAlreadyYearly = subscriptionState.isUnlocked &&
        subscriptionState.activeBasePlanId == BillingManager.BASE_PLAN_YEARLY

    val currentStatusLabel = when (subscriptionState.status) {
        SubscriptionStatus.TRIAL -> sessionModel.tr("sub_status_trial_fmt").format(subscriptionState.trialDaysRemaining)
        SubscriptionStatus.ACTIVE -> if (isAlreadyYearly) {
            sessionModel.tr("sub_status_active_yearly")
        } else {
            sessionModel.tr("sub_status_active_monthly")
        }
        SubscriptionStatus.CANCELED -> sessionModel.tr("sub_status_canceled")
        SubscriptionStatus.BILLING_RETRY -> sessionModel.tr("sub_status_billing_retry")
        else -> sessionModel.tr("plan_pro")
    }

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
                    val primaryCtaLabel = if (isAlreadyYearly) {
                        sessionModel.tr("billing_manage_sub_btn")
                    } else {
                        sessionModel.tr("paywall_cta_switch_annual")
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
                            .clickable {
                                if (isAlreadyYearly) {
                                    if (!BillingManager.openPlaySubscriptionManagement(context)) {
                                        Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    onSwitchToAnnualClicked()
                                }
                            },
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
                verticalArrangement = Arrangement.spacedBy(18.dp)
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
                            text = sessionModel.tr("paywall_annual_upgrade_header"),
                            color = Color(0xFFD5F9EC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = currentStatusLabel,
                    color = PlanTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 30.sp
                )

                // Annual Plan Card with 3D Mint Gift Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = PlanGlass,
                    border = BorderStroke(1.2.dp, PlanMint.copy(alpha = 0.38f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.onboarding_gift_3d),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "$annualDynamicPrice / ${sessionModel.tr("paywall_period_year")}",
                                color = PlanTextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${sessionModel.tr("paywall_period_month")} $monthlyDynamicPrice → 50% OFF",
                                color = PlanMint,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = sessionModel.tr("paywall_deferred_note"),
                                color = PlanTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Benefit Checklist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                fontSize = 14.sp,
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
                    Text(
                        text = sessionModel.tr("onb_s4_notice"),
                        color = PlanTextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!BillingManager.openPlaySubscriptionManagement(context)) {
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
