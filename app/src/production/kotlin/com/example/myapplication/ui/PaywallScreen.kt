package com.example.myapplication.ui

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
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
import com.example.myapplication.BuildConfig
import com.example.myapplication.R
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.billing.FirebaseSubscriptionRepository
import com.example.myapplication.data.GoogleAuthManager
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.session.GuidedSessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSubscribeClicked: (String) -> Unit,
    onSwitchToAnnualClicked: () -> Unit = {},
    onOpenCompanionGroupClicked: () -> Unit = {},
    onClose: () -> Unit,
    isHardGate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val productDetails by sessionModel.billingManager.productDetailsList.collectAsState()
    val billingError by sessionModel.billingManager.billingErrorMessage.collectAsState()

    var googleEmail by remember { mutableStateOf(GoogleAuthManager.currentGoogleEmail()) }
    var isGoogleLinked by remember { mutableStateOf(GoogleAuthManager.isGoogleSignedIn()) }
    var isConnectingGoogle by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    var aiModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }
    LaunchedEffect(Unit) {
        val state = GeminiNanoCoachManager.checkAvailability(context)
        aiModelState = state
        FirebaseSubscriptionRepository.recordDeviceAiCompatibility(state)
    }

    val monthlyDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_MONTHLY)
    }
    val annualDynamicPrice = remember(productDetails) {
        sessionModel.billingManager.getFormattedRecurringPrice(BillingManager.BASE_PLAN_YEARLY)
    }
    val hasFreeTrialOffer = remember(productDetails, subscriptionState.status) {
        val playHasOffer = sessionModel.billingManager.hasFreeTrialOffer(BillingManager.BASE_PLAN_MONTHLY)
        // Before Play Console products finish loading, show 60-day trial preview ONLY for brand-new NONE state
        if (productDetails.isNotEmpty()) playHasOffer else subscriptionState.status == SubscriptionStatus.NONE
    }
    val trialDays = remember(productDetails) {
        sessionModel.billingManager.getFreeTrialDays(BillingManager.BASE_PLAN_MONTHLY) ?: 60
    }

    val isActiveOrTrial = subscriptionState.isUnlocked
    val isAlreadyYearly = isActiveOrTrial && subscriptionState.activeBasePlanId == BillingManager.BASE_PLAN_YEARLY

    fun connectGoogleAccount(afterSuccess: () -> Unit = {}) {
        if (activity == null) return
        isConnectingGoogle = true
        GoogleAuthManager.signInWithGoogle(activity) { success, user, err ->
            isConnectingGoogle = false
            if (success && user != null) {
                googleEmail = GoogleAuthManager.currentGoogleEmail() ?: user.email
                isGoogleLinked = GoogleAuthManager.isGoogleSignedIn()
                FirebaseSubscriptionRepository.startObservingForCurrentUser(context, sessionModel.entitlementManager)
                sessionModel.billingManager.queryPurchases()
                afterSuccess()
            } else if (!err.isNullOrBlank()) {
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = sessionModel.tr("pro_tab_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    if (!isHardGate) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = sessionModel.tr("btn_close"))
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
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
                        when {
                            isAlreadyYearly -> {
                                Button(
                                    onClick = {
                                        if (!BillingManager.openPlaySubscriptionManagement(context)) {
                                            Toast.makeText(context, sessionModel.tr("privacy_open_web_failed"), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IrisAdaptiveButtonLabel(
                                        text = sessionModel.tr("billing_manage_sub_btn"),
                                        shortText = sessionModel.tr("billing_manage_sub_short"),
                                        baseFontSize = 15.sp
                                    )
                                }
                            }
                            isActiveOrTrial -> {
                                // Existing Monthly / 60-Day Trial member: Switch to Annual ($12/yr) via ReplacementMode.DEFERRED
                                Button(
                                    onClick = onSwitchToAnnualClicked,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IrisAdaptiveButtonLabel(
                                        text = sessionModel.tr("paywall_cta_switch_annual"),
                                        shortText = sessionModel.tr("paywall_cta_switch_annual"),
                                        baseFontSize = 15.sp
                                    )
                                }
                            }
                            else -> {
                                // New or Expired user: Start Monthly Subscription (with 60-day Free Trial Offer if eligible)
                                val ctaText = if (hasFreeTrialOffer) {
                                    sessionModel.tr("paywall_cta_start_trial_fmt").format(trialDays)
                                } else {
                                    sessionModel.tr("paywall_cta_start_monthly")
                                }
                                Button(
                                    onClick = {
                                        if (!isGoogleLinked) {
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("paywall_google_required_toast"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            connectGoogleAccount {
                                                onSubscribeClicked(BillingManager.BASE_PLAN_MONTHLY)
                                            }
                                        } else {
                                            onSubscribeClicked(BillingManager.BASE_PLAN_MONTHLY)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    IrisAdaptiveButtonLabel(
                                        text = ctaText,
                                        shortText = sessionModel.tr("paywall_cta_short"),
                                        baseFontSize = 15.5.sp
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isActiveOrTrial && !isAlreadyYearly) {
                                sessionModel.tr("paywall_deferred_note")
                            } else {
                                sessionModel.tr("paywall_reassurance")
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    ) { padding ->
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            IrisScrollMoreBox(
                scrollState = scrollState,
                fadeColor = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Icon & Full-Access Headline
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_workspace_premium),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = sessionModel.tr("paywall_gate_title"),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = sessionModel.tr("paywall_gate_sub"),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )

                    // Account Mismatch Warning Banner (billing.md §5)
                    if (subscriptionState.hasAccountMismatch) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = sessionModel.tr("paywall_account_mismatch_title"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = sessionModel.tr("paywall_account_mismatch_body"),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    // Step 1: Google Account Connection Card (billing.md §2-1 & §4-1)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isGoogleLinked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isGoogleLinked) Icons.Rounded.CheckCircle else Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = if (isGoogleLinked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sessionModel.tr("paywall_google_step_title"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isGoogleLinked && !googleEmail.isNullOrBlank()) {
                                        sessionModel.tr("paywall_google_connected_fmt").format(googleEmail)
                                    } else {
                                        sessionModel.tr("settings_google_disconnected_sub")
                                    },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { connectGoogleAccount() },
                                enabled = !isConnectingGoogle,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (isGoogleLinked) {
                                        sessionModel.tr("paywall_google_switch_btn")
                                    } else {
                                        sessionModel.tr("paywall_google_connect_btn")
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Active / Trial Status Banner or Preserved Data Reassurance
                    if (isActiveOrTrial) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = when (subscriptionState.status) {
                                        SubscriptionStatus.TRIAL ->
                                            sessionModel.tr("sub_status_trial_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
                                        SubscriptionStatus.CANCELED ->
                                            sessionModel.tr("sub_status_canceled_fmt").format(subscriptionState.trialDaysRemaining.coerceAtLeast(1))
                                        SubscriptionStatus.BILLING_RETRY ->
                                            sessionModel.tr("sub_status_billing_retry")
                                        SubscriptionStatus.ACTIVE ->
                                            if (isAlreadyYearly) sessionModel.tr("sub_status_active_yearly")
                                            else sessionModel.tr("sub_status_active_monthly")
                                        else -> sessionModel.tr("pro_pass_active_title")
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr("settings_renewal_notice_sub"),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (subscriptionState.status == SubscriptionStatus.EXPIRED ||
                        subscriptionState.status == SubscriptionStatus.REFUNDED
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = sessionModel.tr("paywall_data_preserved_note"),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // Monthly Plan Card (Primary for initial signup — billing.md §2-1)
                    if (!isActiveOrTrial) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasFreeTrialOffer) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = sessionModel.tr("paywall_trial_badge_fmt").format(trialDays),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = sessionModel.tr("paywall_monthly_title"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                val resolvedMonthly = monthlyDynamicPrice ?: "$2.00"
                                Text(
                                    text = monthlyDynamicPrice?.let { "$it / ${sessionModel.tr("paywall_period_month")}" }
                                        ?: "$2 / ${sessionModel.tr("paywall_period_month")} (${sessionModel.tr("paywall_monthly_price")})",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (hasFreeTrialOffer) {
                                        sessionModel.tr("paywall_trial_disclosure_fmt").format(trialDays, resolvedMonthly)
                                    } else {
                                        sessionModel.tr("paywall_returning_disclosure_fmt").format(resolvedMonthly)
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    // Existing Member Optional Annual Upgrade Card ($12/yr via DEFERRED — billing.md §2-1)
                    if (isActiveOrTrial && !isAlreadyYearly) {
                        Text(
                            text = sessionModel.tr("paywall_annual_upgrade_header"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr("paywall_annual_badge"),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = sessionModel.tr("paywall_annual_title"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = annualDynamicPrice?.let { "$it / ${sessionModel.tr("paywall_period_year")}" }
                                        ?: "$12 / ${sessionModel.tr("paywall_period_year")}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sessionModel.tr("paywall_deferred_note"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    // Transparent On-Device Gemini Nano Compatibility Disclosure (billing.md §3-1 & §10)
                    val isAiSupported = aiModelState == GeminiNanoCoachManager.ModelState.AVAILABLE ||
                        aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADABLE ||
                        aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADING
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (isAiSupported) Icons.Rounded.AutoAwesome else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = sessionModel.tr(
                                    if (isAiSupported) "paywall_ai_supported_note" else "paywall_ai_fallback_note"
                                ),
                                fontSize = 11.5.sp,
                                lineHeight = 16.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Retry Pricing + Billing Error Notice
                    if (monthlyDynamicPrice == null) {
                        TextButton(onClick = { sessionModel.billingManager.refreshProducts() }) {
                            Text(sessionModel.tr("paywall_retry_price_btn"), fontSize = 12.sp)
                        }
                    }
                    if (!billingError.isNullOrBlank()) {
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("paywall_restore_btn"),
                            shortText = sessionModel.tr("paywall_restore_short"),
                            baseFontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Subscription Management, Privacy Policy & Account Deletion (Google Play Policy Mandatory)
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
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text("·", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(
                            onClick = { openPrivacyPolicyUrl(context, sessionModel.tr("privacy_open_web_failed")) }
                        ) {
                            Text(
                                text = sessionModel.tr("privacy_open_web_btn"),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    TextButton(
                        onClick = { showDeleteAccountDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = sessionModel.tr("paywall_delete_account_btn"),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Debug-only QA State Helper (strictly excluded from Release builds)
                    if (BuildConfig.DEBUG) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "QA Debug Mock (Debug Build Only)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sessionModel.entitlementManager.setDebugSubscriptionStatus(
                                        SubscriptionStatus.TRIAL,
                                        basePlanId = BillingManager.BASE_PLAN_MONTHLY,
                                        daysRemaining = 60
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text("60d Trial", fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    sessionModel.entitlementManager.setDebugSubscriptionStatus(
                                        SubscriptionStatus.ACTIVE,
                                        basePlanId = BillingManager.BASE_PLAN_MONTHLY,
                                        daysRemaining = 30
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text("Monthly $2", fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    sessionModel.entitlementManager.setDebugSubscriptionStatus(
                                        SubscriptionStatus.EXPIRED,
                                        daysRemaining = 0,
                                        isAutoRenewing = false
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text("Expired", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(sessionModel.tr("paywall_delete_account_btn"), fontWeight = FontWeight.Bold) },
            text = { Text(sessionModel.tr("paywall_delete_account_confirm"), lineHeight = 20.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        GoogleAuthManager.deleteAccount { _, _ ->
                            googleEmail = null
                            isGoogleLinked = false
                            FirebaseSubscriptionRepository.stopObserving()
                            sessionModel.clearAll {
                                Toast.makeText(
                                    context,
                                    sessionModel.tr("paywall_delete_account_done"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                ) {
                    Text(sessionModel.tr("btn_delete_all"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(sessionModel.tr("btn_cancel"))
                }
            }
        )
    }
}
