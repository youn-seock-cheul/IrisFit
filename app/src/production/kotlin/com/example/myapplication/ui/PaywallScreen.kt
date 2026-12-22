package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.session.GuidedSessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSubscribeClicked: (String) -> Unit,
    onOpenCompanionGroupClicked: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPlanIsAnnual by remember { mutableStateOf(true) }
    val productDetails by sessionModel.billingManager.productDetailsList.collectAsState()
    val billingError by sessionModel.billingManager.billingErrorMessage.collectAsState()

    val annualDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedPrice(BillingManager.PRODUCT_ID_PRO_YEARLY)
    }
    val monthlyDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedPrice(BillingManager.PRODUCT_ID_PRO_MONTHLY)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(sessionModel.tr("pro_tab_title"), fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = sessionModel.tr("btn_close"))
                    }
                }
            )
        },
        bottomBar = {
            val isAlreadyPaid = subscriptionState.planType == PlanType.FAMILY_HOST ||
                subscriptionState.planType == PlanType.FAMILY_MEMBER
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAlreadyPaid) {
                            Button(
                                onClick = {
                                    if (!BillingManager.openPlaySubscriptionManagement(context)) {
                                        Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                IrisAdaptiveButtonLabel(
                                    text = sessionModel.tr("billing_manage_sub_btn"),
                                    shortText = sessionModel.tr("billing_manage_sub_short"),
                                    baseFontSize = 15.5.sp
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    val sku = if (selectedPlanIsAnnual) {
                                        BillingManager.PRODUCT_ID_PRO_YEARLY
                                    } else {
                                        BillingManager.PRODUCT_ID_PRO_MONTHLY
                                    }
                                    onSubscribeClicked(sku)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                IrisAdaptiveButtonLabel(
                                    text = if (selectedPlanIsAnnual) sessionModel.tr("paywall_cta_btn") else sessionModel.tr("paywall_cta_monthly_btn"),
                                    shortText = sessionModel.tr("paywall_cta_short"),
                                    baseFontSize = 15.5.sp
                                )
                            }
                        }

                        Text(
                            text = sessionModel.tr("paywall_reassurance"),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        val paywallScrollState = rememberScrollState()
        IrisScrollMoreBox(
            scrollState = paywallScrollState,
            fadeColor = MaterialTheme.colorScheme.background,
            bottomPadding = 10.dp,
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(paywallScrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 1. HEADER: Value Proposition
            Text(
                text = sessionModel.tr("paywall_headline_title"),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = sessionModel.tr("paywall_headline_sub"),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Clear separation between 90-day no-card welcome trial & Play Store subscription
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                val noteText = if (subscriptionState.planType == PlanType.FREE_TRIAL) {
                    sessionModel.tr("paywall_welcome_trial_notice_fmt").format(subscriptionState.trialDaysRemaining)
                } else {
                    sessionModel.tr("paywall_trial_separation_note")
                }
                Text(
                    text = noteText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. 3 KEY PERSONAL PRO HIGHLIGHTS
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_center_focus_strong,
                    title = sessionModel.tr("paywall_effect_1_title"),
                    description = sessionModel.tr("paywall_effect_1_sub")
                )
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_show_chart,
                    title = sessionModel.tr("paywall_effect_2_title"),
                    description = sessionModel.tr("paywall_effect_2_sub")
                )
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_smart_toy,
                    title = sessionModel.tr("paywall_effect_3_title"),
                    description = sessionModel.tr("paywall_effect_3_sub")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. PRICING CARDS (100% dynamic Play Store localized prices)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionModel.tr("paywall_select_plan_header"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (productDetails.isEmpty()) {
                    TextButton(
                        onClick = { sessionModel.billingManager.startBillingConnection() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(sessionModel.tr("paywall_retry_price_btn"), fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Annual Pass
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlanIsAnnual = true },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedPlanIsAnnual) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = if (selectedPlanIsAnnual) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("paywall_annual_badge"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        RadioButton(
                            selected = selectedPlanIsAnnual,
                            onClick = { selectedPlanIsAnnual = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = sessionModel.tr("paywall_annual_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = annualDynamicPrice?.let { "$it / ${sessionModel.tr("paywall_period_year")}" }
                            ?: sessionModel.tr("paywall_annual_price"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sessionModel.tr("paywall_annual_sub"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = sessionModel.tr("paywall_annual_benefit"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Monthly Pass (unified vertical structure matching Annual card)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlanIsAnnual = false },
                colors = CardDefaults.cardColors(
                    containerColor = if (!selectedPlanIsAnnual) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = if (!selectedPlanIsAnnual) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr("paywall_monthly_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        RadioButton(
                            selected = !selectedPlanIsAnnual,
                            onClick = { selectedPlanIsAnnual = false }
                        )
                    }
                    Text(
                        text = monthlyDynamicPrice?.let { "$it / ${sessionModel.tr("paywall_period_month")}" }
                            ?: sessionModel.tr("paywall_monthly_price"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = sessionModel.tr("paywall_monthly_sub"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!billingError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val resolvedError = billingError?.let { code ->
                    if (code.startsWith("billing_err_")) sessionModel.tr(code) else code
                }.orEmpty()
                Text(
                    text = resolvedError,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Restore Purchases Button
            OutlinedButton(
                onClick = {
                    sessionModel.billingManager.restorePurchases { restored ->
                        val msgKey = if (restored) "paywall_restore_found" else "paywall_restore_empty"
                        Toast.makeText(context, sessionModel.tr(msgKey), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                IrisAdaptiveButtonLabel(
                    text = sessionModel.tr("paywall_restore_btn"),
                    shortText = sessionModel.tr("paywall_restore_short"),
                    baseFontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subscription Management & Privacy Policy Links
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (!BillingManager.openPlaySubscriptionManagement(context)) {
                            Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(
                        text = sessionModel.tr("billing_manage_sub_short"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text("·", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { openPrivacyPolicyUrl(context, sessionModel.tr("privacy_open_web_failed")) }
                ) {
                    Text(
                        text = sessionModel.tr("privacy_open_web_btn"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PaywallBioImpactRow(
    icon: Int,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text = description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
