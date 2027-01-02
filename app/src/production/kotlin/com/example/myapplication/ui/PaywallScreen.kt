package com.example.myapplication.ui

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.BuildConfig
import com.example.myapplication.R
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.billing.EntitlementManager
import com.example.myapplication.billing.FirebaseSubscriptionRepository
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.GoogleAuthManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.launch

// High-Craftsmanship Dark Obsidian-Emerald Aurora Palette
private val AuroraBg = Color(0xFF070E0D)
private val AuroraBgMid = Color(0xFF0B1715)
private val AuroraMint = Color(0xFF83ECCB)
private val AuroraMintBright = Color(0xFF9AF3D6)
private val AuroraMintDeep = Color(0xFF28B88E)
private val AuroraMintOnBtn = Color(0xFF062118)
private val AuroraGlass = Color(0xFF111D1B)
private val AuroraGlassBorder = Color(0xFF233B34)
private val AuroraTextPrimary = Color(0xFFF3FAF7)
private val AuroraTextSecondary = Color(0xFF9EB3AC)
private val AuroraTextMuted = Color(0xFF6B8079)

/**
 * 4-Step High-Craftsmanship Aurora Onboarding & 60-Day Free Trial Paywall (billing.md §2 & §6).
 * - Brand-new users (`isHardGate && NONE`) start at Step 1 with smooth left/right HorizontalPager
 *   swipe (Steps 1-3) and Skip -> Step 4 (Paywall).
 * - Returning/expired users or existing subscribers opening from Settings/Pro Lounge jump straight to Step 4.
 */
@Composable
fun PaywallScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSubscribeClicked: (String) -> Unit,
    onSwitchToAnnualClicked: () -> Unit = {},
    onOpenCompanionGroupClicked: () -> Unit = {},
    onClose: () -> Unit,
    isHardGate: Boolean = false,
    initialPageOverride: Int? = null,
    autoCloseCountdownSeconds: Int? = null,
    onSkipToHome: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val productDetails by sessionModel.billingManager.productDetailsList.collectAsState()
    val billingError by sessionModel.billingManager.billingErrorMessage.collectAsState()

    val showOnboardingIntro = isHardGate &&
        subscriptionState.status == SubscriptionStatus.NONE &&
        !subscriptionState.hasAccountMismatch
    val pagerState = rememberPagerState(
        initialPage = initialPageOverride ?: if (showOnboardingIntro) 0 else 4,
        pageCount = { 6 }
    )
    var autoCloseCancelled by rememberSaveable { mutableStateOf(false) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(autoCloseCountdownSeconds ?: 0) }

    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (pagerState.currentPage > 0 || pagerState.isScrollInProgress) {
            autoCloseCancelled = true
        }
    }

    LaunchedEffect(autoCloseCountdownSeconds, autoCloseCancelled) {
        if (autoCloseCountdownSeconds != null && !autoCloseCancelled) {
            while (secondsLeft > 0) {
                kotlinx.coroutines.delay(1000L)
                secondsLeft--
            }
            if (!autoCloseCancelled) {
                (onSkipToHome ?: onClose).invoke()
            }
        }
    }

    var googleEmail by remember { mutableStateOf(GoogleAuthManager.currentGoogleEmail()) }
    var isGoogleLinked by remember { mutableStateOf(GoogleAuthManager.isGoogleSignedIn()) }
    var isConnectingGoogle by remember { mutableStateOf(false) }
    var showGoogleSwitchDialog by remember { mutableStateOf(false) }

    val initialPurchaseSuccessCount = remember { sessionModel.billingManager.purchaseSuccessCount.value }
    val purchaseSuccessCount by sessionModel.billingManager.purchaseSuccessCount.collectAsState()

    LaunchedEffect(purchaseSuccessCount) {
        if (purchaseSuccessCount > initialPurchaseSuccessCount) {
            Toast.makeText(context, sessionModel.tr("billing_purchase_success"), Toast.LENGTH_LONG).show()
            onClose()
        }
    }

    LaunchedEffect(Unit) {
        val state = GeminiNanoCoachManager.checkAvailability(context)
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
        if (productDetails.isNotEmpty()) playHasOffer else subscriptionState.status == SubscriptionStatus.NONE
    }
    val trialDays = remember(productDetails) {
        sessionModel.billingManager.getFreeTrialDays(BillingManager.BASE_PLAN_MONTHLY) ?: 30
    }

    val isActiveOrTrial = subscriptionState.isUnlocked
    val isAlreadyYearly = isActiveOrTrial && subscriptionState.activeBasePlanId == BillingManager.BASE_PLAN_YEARLY

    fun connectGoogleAccount(signOutFirst: Boolean = false, afterSuccess: (String?) -> Unit = {}) {
        if (activity == null) return
        if (signOutFirst) {
            GoogleAuthManager.signOut()
        }
        isConnectingGoogle = true
        GoogleAuthManager.signInWithGoogle(activity) { success, user, err ->
            isConnectingGoogle = false
            if (success && user != null) {
                val resolvedEmail = GoogleAuthManager.currentGoogleEmail() ?: user.email
                googleEmail = resolvedEmail
                isGoogleLinked = GoogleAuthManager.isGoogleSignedIn()
                FirebaseSubscriptionRepository.startObservingForCurrentUser(context, sessionModel.entitlementManager)
                sessionModel.billingManager.queryPurchases()
                afterSuccess(resolvedEmail)
            } else if (!err.isNullOrBlank()) {
                com.example.myapplication.data.ErrorReportManager.reportError(
                    context = context,
                    where = "PaywallScreen / Step 5 Profile Setup",
                    what = "Google 계정 연결 실패",
                    how = "온보딩 5단계에서 Google 계정 연결 버튼 클릭",
                    why = err
                )
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isExpiredOrRefunded = subscriptionState.status == SubscriptionStatus.EXPIRED ||
        subscriptionState.status == SubscriptionStatus.REFUNDED ||
        (!isActiveOrTrial && sessionModel.entitlementManager.hasUsedFreeTrial())

    fun handleCompleteProfileAndEnter() {
        val currentEmail = googleEmail ?: GoogleAuthManager.currentGoogleEmail()
        try {
            if (isActiveOrTrial) {
                // Already unlocked (e.g., Settings -> Replay Start Guide): just save profile & return to Home
                onClose()
                return
            }
            if (isExpiredOrRefunded) {
                // Trial already consumed/expired: require real Google Play paid subscription
                onSubscribeClicked(BillingManager.BASE_PLAN_MONTHLY)
                return
            }
            // Brand-new user (NONE): grant 1-time 60-day free trial immediately & go to Home
            val granted = sessionModel.entitlementManager.startFreeTrialRegistration(currentEmail)
            if (granted) {
                onClose()
            } else {
                onSubscribeClicked(BillingManager.BASE_PLAN_MONTHLY)
            }
        } catch (t: Throwable) {
            com.example.myapplication.data.ErrorReportManager.reportError(
                context = context,
                where = "PaywallScreen / Step 5 Profile Setup",
                what = "60일 무료체험 시작 및 홈 전환 실패",
                how = "온보딩 5단계에서 '0원으로 60일 무료체험 시작하세요' 버튼 클릭",
                why = t.message ?: t.javaClass.simpleName,
                throwable = t
            )
            Toast.makeText(context, t.message ?: "Error", Toast.LENGTH_SHORT).show()
        }
    }

    val configuration = LocalConfiguration.current
    val isCompactHeight = configuration.screenHeightDp < 540

    val skipTargetPage = if (isExpiredOrRefunded) 4 else 5
    val allowSkip = !isHardGate
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuroraBg),
        contentAlignment = Alignment.TopCenter
    ) {
        // 6-step HorizontalPager: Hook -> Battery -> Care Showcase -> Lumi Coach -> Paywall -> Profile Setup
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .widthIn(max = if (isCompactHeight) 780.dp else 520.dp)
                .fillMaxSize()
        ) { page ->
            when (page) {
                0 -> OnboardingStep1Hook(
                    sessionModel = sessionModel,
                    showSkip = allowSkip,
                    countdownLabel = if (autoCloseCountdownSeconds != null && !autoCloseCancelled && pagerState.currentPage == 0) {
                        sessionModel.tr("onb_returning_auto_home_fmt").format(secondsLeft)
                    } else {
                        null
                    },
                    onSkip = {
                        if (onSkipToHome != null) {
                            onSkipToHome()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(skipTargetPage) }
                        }
                    },
                    onNext = {
                        autoCloseCancelled = true
                        scope.launch { pagerState.animateScrollToPage(1) }
                    }
                )
                1 -> OnboardingStep2Battery(
                    sessionModel = sessionModel,
                    showSkip = allowSkip,
                    onSkip = {
                        if (onSkipToHome != null) {
                            onSkipToHome()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(skipTargetPage) }
                        }
                    },
                    onNext = { scope.launch { pagerState.animateScrollToPage(2) } }
                )
                2 -> OnboardingStep3CareShowcase(
                    sessionModel = sessionModel,
                    showSkip = allowSkip,
                    onSkip = {
                        if (onSkipToHome != null) {
                            onSkipToHome()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(skipTargetPage) }
                        }
                    },
                    onNext = { scope.launch { pagerState.animateScrollToPage(3) } }
                )
                3 -> OnboardingStep3Coach(
                    sessionModel = sessionModel,
                    showSkip = allowSkip,
                    onSkip = {
                        if (onSkipToHome != null) {
                            onSkipToHome()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(skipTargetPage) }
                        }
                    },
                    onNext = { scope.launch { pagerState.animateScrollToPage(4) } }
                )
                4 -> OnboardingStep4Paywall(
                    sessionModel = sessionModel,
                    subscriptionState = subscriptionState,
                    isHardGate = isHardGate,
                    isActiveOrTrial = isActiveOrTrial,
                    isAlreadyYearly = isAlreadyYearly,
                    isExpiredOrRefunded = isExpiredOrRefunded,
                    hasFreeTrialOffer = hasFreeTrialOffer && !isExpiredOrRefunded,
                    trialDays = trialDays,
                    monthlyDynamicPrice = monthlyDynamicPrice,
                    annualDynamicPrice = annualDynamicPrice,
                    billingError = billingError,
                    onGoToProfileStep = {
                        scope.launch { pagerState.animateScrollToPage(5) }
                    },
                    onSubscribeClicked = onSubscribeClicked,
                    onSwitchToAnnualClicked = onSwitchToAnnualClicked,
                    onClose = onClose
                )
                else -> OnboardingStep5ProfileSetup(
                    sessionModel = sessionModel,
                    isHardGate = isHardGate,
                    isGoogleLinked = isGoogleLinked,
                    googleEmail = googleEmail,
                    isConnectingGoogle = isConnectingGoogle,
                    billingError = billingError,
                    onConnectGoogle = {
                        if (isGoogleLinked && !googleEmail.isNullOrBlank()) {
                            showGoogleSwitchDialog = true
                        } else {
                            connectGoogleAccount(signOutFirst = isGoogleLinked)
                        }
                    },
                    onBackToStep4 = { scope.launch { pagerState.animateScrollToPage(4) } },
                    onCompleteAndStart = { handleCompleteProfileAndEnter() },
                    onClose = onClose
                )
            }
        }
        if (showGoogleSwitchDialog) {
            GoogleAccountSwitchDialog(
                sessionModel = sessionModel,
                googleEmail = googleEmail,
                onDismiss = { showGoogleSwitchDialog = false },
                onConfirm = {
                    showGoogleSwitchDialog = false
                    connectGoogleAccount(signOutFirst = true)
                }
            )
        }
    }
}

@Composable
internal fun IrisBrandEyeMark(
    tint: Color = AuroraMintBright,
    pupilColor: Color = Color(0xFF071914),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(26.dp, 18.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val eye = Path().apply {
            moveTo(1.dp.toPx(), cy)
            quadraticTo(cx, -1.dp.toPx(), w - 1.dp.toPx(), cy)
            quadraticTo(cx, h + 1.dp.toPx(), 1.dp.toPx(), cy)
            close()
        }
        drawPath(eye, color = tint)
        drawCircle(color = pupilColor, radius = 4.2.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = 1.4.dp.toPx(), center = Offset(cx - 1.5.dp.toPx(), cy - 1.5.dp.toPx()))
    }
}

@Composable
private fun AuroraOnboardingTopBar(
    skipLabel: String,
    showSkip: Boolean = true,
    countdownLabel: String? = null,
    onSkip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IrisBrandEyeMark()
            Text(
                text = "IrisFit",
                color = AuroraTextPrimary,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            )
            if (!countdownLabel.isNullOrBlank()) {
                Surface(
                    color = AuroraMint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = countdownLabel,
                        color = AuroraMintBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
        if (showSkip) {
            Text(
                text = skipLabel,
                color = AuroraTextSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AuroraOnboardingBottomBar(
    activeIndex: Int,
    ctaText: String,
    onNext: () -> Unit
) {
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 540
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                horizontal = 24.dp,
                vertical = if (isCompactHeight) 10.dp else 18.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(6) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (idx == activeIndex) 8.dp else 6.5.dp)
                        .clip(CircleShape)
                        .background(if (idx == activeIndex) AuroraMint else Color(0xFF2B3E38))
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 46.dp else 54.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF7BEAC6), Color(0xFF9DF4D8), Color(0xFF74E6C1))
                    )
                )
                .clickable(onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = ctaText,
                    color = AuroraMintOnBtn,
                    fontSize = if (isCompactHeight) 15.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = AuroraMintOnBtn,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AuroraSilkBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuroraMintDeep.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.44f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.5f, h * 0.44f)
        )
        val ribbon1 = Path().apply {
            moveTo(-w * 0.1f, h * 0.56f)
            cubicTo(w * 0.25f, h * 0.42f, w * 0.72f, h * 0.58f, w * 1.15f, h * 0.40f)
        }
        drawPath(
            path = ribbon1,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, AuroraMint.copy(alpha = 0.14f), Color(0xFF38BDF8).copy(alpha = 0.08f), Color.Transparent)
            ),
            style = Stroke(width = 46.dp.toPx(), cap = StrokeCap.Round)
        )
        val ribbon2 = Path().apply {
            moveTo(-w * 0.1f, h * 0.48f)
            cubicTo(w * 0.35f, h * 0.62f, w * 0.68f, h * 0.44f, w * 1.15f, h * 0.56f)
        }
        drawPath(
            path = ribbon2,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, AuroraMintDeep.copy(alpha = 0.18f), AuroraMint.copy(alpha = 0.10f), Color.Transparent)
            ),
            style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

// ---------------------------------------------------------------------------
// Step 1: Cinematic Hook
// ---------------------------------------------------------------------------
@Composable
private fun OnboardingStep1Hook(
    sessionModel: GuidedSessionViewModel,
    showSkip: Boolean = true,
    countdownLabel: String? = null,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 540
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuroraBg)
    ) {
        if (!isCompactHeight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.60f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.onboarding_hero_eye),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(
                            Brush.verticalGradient(listOf(AuroraBg.copy(alpha = 0.74f), Color.Transparent))
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.46f to Color(0xFF071312).copy(alpha = 0.14f),
                                    0.76f to AuroraBg.copy(alpha = 0.84f),
                                    0.95f to AuroraBg,
                                    1.0f to AuroraBg
                                )
                            )
                        )
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraMintDeep.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.76f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.76f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AuroraOnboardingTopBar(
                    skipLabel = sessionModel.tr("onb_skip"),
                    showSkip = showSkip,
                    countdownLabel = countdownLabel,
                    onSkip = onSkip
                )
            },
            bottomBar = { AuroraOnboardingBottomBar(activeIndex = 0, ctaText = sessionModel.tr("onb_next"), onNext = onNext) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Text(
                    text = "v${com.example.myapplication.BuildConfig.VERSION_NAME} (${com.example.myapplication.BuildConfig.VERSION_CODE})",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 24.dp, top = 2.dp)
                )
            }
            if (isCompactHeight) {
                // Landscape / compact height: crisp side-by-side layout with zero squishing
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.onboarding_hero_eye),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, AuroraBg.copy(alpha = 0.55f))
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = AuroraTextPrimary)) {
                                    append(sessionModel.tr("onb_s1_title_top"))
                                    append("\n")
                                }
                                withStyle(SpanStyle(color = AuroraMint)) {
                                    append(sessionModel.tr("onb_s1_title_accent"))
                                }
                            },
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 29.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = sessionModel.tr("onb_s1_sub"),
                            color = Color(0xFFB5C7C1),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 26.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Spacer(modifier = Modifier.weight(1f, fill = true))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AuroraTextPrimary)) {
                                append(sessionModel.tr("onb_s1_title_top"))
                                append("\n")
                            }
                            withStyle(SpanStyle(color = AuroraMint)) {
                                append(sessionModel.tr("onb_s1_title_accent"))
                            }
                        },
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 35.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = sessionModel.tr("onb_s1_sub"),
                        color = Color(0xFFB5C7C1),
                        fontSize = 15.sp,
                        lineHeight = 24.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 2: Live Aurora Eye Battery Gauge (Animated 82% <-> 58% gentle pulse)
// ---------------------------------------------------------------------------
@Composable
private fun OnboardingStep2Battery(
    sessionModel: GuidedSessionViewModel,
    showSkip: Boolean = true,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "onb_battery_demo")
    val demoScore by infiniteTransition.animateFloat(
        initialValue = 82f,
        targetValue = 62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "demo_score"
    )
    val displayPct = demoScore.toInt()
    val ringAccent = if (displayPct >= 70) AuroraMint else Color(0xFFFCD34D)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AuroraBg, AuroraBgMid, AuroraBg)))
    ) {
        AuroraSilkBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AuroraOnboardingTopBar(skipLabel = sessionModel.tr("onb_skip"), showSkip = showSkip, onSkip = onSkip) },
            bottomBar = { AuroraOnboardingBottomBar(activeIndex = 1, ctaText = sessionModel.tr("onb_next"), onNext = onNext) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AuroraTextPrimary)) {
                                append(sessionModel.tr("onb_s2_title_top"))
                                append("\n")
                            }
                            withStyle(SpanStyle(color = AuroraMint)) {
                                append(sessionModel.tr("onb_s2_title_accent"))
                            }
                        },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = sessionModel.tr("onb_s2_sub"),
                        color = AuroraTextSecondary,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }

                Box(
                    modifier = Modifier.size(226.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(204.dp)) {
                        val strokePx = 15.dp.toPx()
                        val inset = 18.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)
                        val sweep = 360f * (demoScore / 100f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ringAccent.copy(alpha = 0.20f), Color.Transparent),
                                center = center,
                                radius = size.width * 0.56f
                            ),
                            radius = size.width * 0.56f
                        )
                        drawCircle(
                            color = Color(0xFF0A1413).copy(alpha = 0.82f),
                            radius = arcSize.width / 2f
                        )
                        drawArc(
                            color = ringAccent.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx + 14.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color(0xFF1A2D28),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    ringAccent.copy(alpha = 0.85f),
                                    AuroraMintBright,
                                    ringAccent,
                                    ringAccent.copy(alpha = 0.85f)
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.offset(y = (-6).dp)
                    ) {
                        IrisBrandEyeMark(tint = ringAccent, modifier = Modifier.size(30.dp, 20.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)) {
                                    append("$displayPct")
                                }
                                withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)) {
                                    append("%")
                                }
                            },
                            color = Color(0xFFD8FAF0)
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-2).dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF132622),
                        border = BorderStroke(1.dp, ringAccent.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ringAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = sessionModel.tr("onb_s2_healthy_pill"),
                                color = Color(0xFFD5F9ED),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = AuroraGlass.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, AuroraGlassBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.BarChart, null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                                Text(sessionModel.tr("onb_s2_usage_label"), color = AuroraTextSecondary, fontSize = 13.5.sp)
                            }
                            Text(
                                text = sessionModel.tr("onb_s2_usage_sample"),
                                color = AuroraTextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = AuroraGlassBorder.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.WbSunny, null, tint = Color(0xFFFCD34D), modifier = Modifier.size(18.dp))
                                Text(sessionModel.tr("onb_s2_rest_label"), color = AuroraTextSecondary, fontSize = 13.5.sp)
                            }
                            Text(
                                text = sessionModel.tr("onb_s2_rest_sample"),
                                color = AuroraMint,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 3: 3D Lumi & 4 Floating Glass Training Badges
// ---------------------------------------------------------------------------
@Composable
private fun FloatingTrainingGlassBadge(
    icon: ImageVector,
    label: String,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(88.dp)
            .rotate(tiltDegrees),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF132220).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.34f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, tint = AuroraMintBright, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                color = Color(0xFFD9F3EA),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OnboardingStep3CareShowcase(
    sessionModel: GuidedSessionViewModel,
    showSkip: Boolean = true,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val showcaseBg = Color(0xFF06110F)
    val cards = listOf(
        Triple(Icons.Outlined.Visibility, sessionModel.tr("onb_showcase_c1_title"), sessionModel.tr("onb_showcase_c1_sub")),
        Triple(Icons.Outlined.CenterFocusWeak, sessionModel.tr("onb_showcase_c2_title"), sessionModel.tr("onb_showcase_c2_sub")),
        Triple(Icons.Rounded.AllInclusive, sessionModel.tr("onb_showcase_c3_title"), sessionModel.tr("onb_showcase_c3_sub"))
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF091B17), showcaseBg, showcaseBg)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AuroraOnboardingTopBar(skipLabel = sessionModel.tr("onb_skip"), showSkip = showSkip, onSkip = onSkip) },
            bottomBar = { AuroraOnboardingBottomBar(activeIndex = 2, ctaText = sessionModel.tr("onb_next"), onNext = onNext) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AuroraTextPrimary)) {
                                append(sessionModel.tr("onb_showcase_title_top"))
                                append("\n")
                            }
                            withStyle(SpanStyle(color = AuroraMint)) {
                                append(sessionModel.tr("onb_showcase_title_accent"))
                            }
                        },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = sessionModel.tr("onb_showcase_sub"),
                        color = AuroraTextSecondary,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    cards.forEachIndexed { idx, (icon, title, sub) ->
                        val accent = when (idx) {
                            0 -> AuroraMint
                            1 -> Color(0xFF7DD3FC)
                            else -> Color(0xFFC4B5FD)
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = AuroraGlass,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, null, tint = accent, modifier = Modifier.size(23.dp))
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = title,
                                        color = AuroraTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = sub,
                                        color = AuroraTextSecondary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF132922),
                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.40f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = AuroraMintBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = sessionModel.tr("onb_showcase_memory_pill"),
                            color = Color(0xFFD5F9EC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStep3Coach(
    sessionModel: GuidedSessionViewModel,
    showSkip: Boolean = true,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val step3Bg = Color(0xFF06110F)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(step3Bg)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AuroraOnboardingTopBar(skipLabel = sessionModel.tr("onb_skip"), showSkip = showSkip, onSkip = onSkip) },
            bottomBar = { AuroraOnboardingBottomBar(activeIndex = 3, ctaText = sessionModel.tr("onb_see_benefits"), onNext = onNext) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AuroraTextPrimary)) {
                                append(sessionModel.tr("onb_s3_title_top"))
                                append("\n")
                            }
                            withStyle(SpanStyle(color = AuroraMint)) {
                                append(sessionModel.tr("onb_s3_title_accent"))
                            }
                        },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = sessionModel.tr("onb_s3_sub"),
                        color = AuroraTextSecondary,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.size(264.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.onboarding_lumi_3d),
                            contentDescription = "Lumi AI Coach",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.62f to Color.Transparent,
                                        0.88f to step3Bg.copy(alpha = 0.72f),
                                        1.0f to step3Bg
                                    ),
                                    center = center,
                                    radius = size.minDimension / 2f
                                )
                            )
                        }
                    }

                    FloatingTrainingGlassBadge(
                        icon = Icons.Outlined.CenterFocusWeak,
                        label = sessionModel.tr("onb_s3_badge_focus"),
                        tiltDegrees = -7f,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 4.dp, y = 16.dp)
                    )
                    FloatingTrainingGlassBadge(
                        icon = Icons.Outlined.Visibility,
                        label = sessionModel.tr("onb_s3_badge_pursuit"),
                        tiltDegrees = 7f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 16.dp)
                    )
                    FloatingTrainingGlassBadge(
                        icon = Icons.Rounded.Sync,
                        label = sessionModel.tr("onb_s3_badge_smooth"),
                        tiltDegrees = 6f,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 4.dp, y = (-20).dp)
                    )
                    FloatingTrainingGlassBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        label = sessionModel.tr("onb_s3_badge_intensive"),
                        tiltDegrees = -6f,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-20).dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFD6FAF0), Color(0xFFADF0DA)))
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, null, tint = Color(0xFF1F4B3E), modifier = Modifier.size(20.dp))
                        Text(
                            text = sessionModel.tr("onb_s3_speech"),
                            color = Color(0xFF0A241C),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 4: High-Craftsmanship 3D Gift 60-Day Free Trial / Annual DEFERRED Paywall
// ---------------------------------------------------------------------------
@Composable
private fun FourColorGoogleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = 3.2.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 105f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        drawArc(Color(0xFFFBBC05), startAngle = 145f, sweepAngle = 70f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        drawArc(Color(0xFF4285F4), startAngle = -15f, sweepAngle = 60f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = stroke
        )
    }
}

@Composable
private fun OnboardingStep4Paywall(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    isHardGate: Boolean,
    isActiveOrTrial: Boolean,
    isAlreadyYearly: Boolean,
    isExpiredOrRefunded: Boolean,
    hasFreeTrialOffer: Boolean,
    trialDays: Int,
    monthlyDynamicPrice: String?,
    annualDynamicPrice: String?,
    billingError: String?,
    onGoToProfileStep: () -> Unit,
    onSubscribeClicked: (String) -> Unit,
    onSwitchToAnnualClicked: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val giftCardBg = Color(0xFF141E1C)
    val resolvedMonthly = monthlyDynamicPrice ?: "$3.99"
    val resolvedAnnual = annualDynamicPrice ?: "$24.99"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1614), AuroraBg, AuroraBg)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraMintDeep.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.12f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 6-step page indicator matching Steps 1-6 (Paywall = index 4)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        repeat(6) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 4) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 4) AuroraMint else Color.White.copy(alpha = 0.24f))
                            )
                        }
                    }

                    if (isExpiredOrRefunded) {
                        // 60-day trial expired/consumed: require real Google Play paid subscription ($3.99/mo or $24.99/yr)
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
                                .clickable { onSubscribeClicked(BillingManager.BASE_PLAN_MONTHLY) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sessionModel.tr("paywall_cta_start_monthly"),
                                color = AuroraMintOnBtn,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = { onSubscribeClicked(BillingManager.BASE_PLAN_YEARLY) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = sessionModel.tr("paywall_cta_switch_annual"),
                                color = AuroraMintBright,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        // Highlighted soft mint pill badge right above the CTA: nothing is charged on this step
                        Surface(
                            color = AuroraMint.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f)),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = AuroraMintBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sessionModel.tr("onb_s4_no_charge_now"),
                                    color = Color(0xFFD5F9EC),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 17.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                        // Fresh user (or replay guide): Go to Step 5 Profile Setup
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
                                .clickable(onClick = onGoToProfileStep),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("onb_s4_cta_go_profile"),
                                    color = AuroraMintOnBtn,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = AuroraMintOnBtn,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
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
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                // Close button when opened from Settings/Pro Lounge (!isHardGate)
                if (!isHardGate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Close, contentDescription = sessionModel.tr("btn_close"), tint = AuroraTextSecondary)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Top Special Benefit Pill Badge
                Surface(
                    color = Color(0xFF152A22),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
                        Text(
                            text = sessionModel.tr("onb_s4_badge"),
                            color = Color(0xFFD5F9EC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Headline
                Text(
                    text = sessionModel.tr("onb_s4_title"),
                    color = AuroraTextPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp
                )

                // Conditional Account Mismatch Banner
                if (subscriptionState.hasAccountMismatch) {
                    Surface(
                        color = Color(0xFF31161A),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = Color(0xFFFB7185), modifier = Modifier.size(18.dp))
                            Text(
                                text = sessionModel.tr("paywall_account_mismatch_body"),
                                color = Color(0xFFFECDD3),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Showcase Plan Intro Cards matching AnnualPlanManageScreen style (display-only info cards).
                // Both plans share the same calm neutral surface and thin subtle border so neither
                // looks pre-selected — this onboarding step is information only and charges nothing.
                @Composable
                fun IntroPlanShowcaseCard(
                    isMonthly: Boolean,
                    title: String,
                    priceLine: String,
                    descLine: String,
                    badge: String?
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = giftCardBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = AuroraMint.copy(alpha = 0.28f)
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            if (isMonthly) {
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
                                    color = AuroraMint.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = AuroraMint,
                                            modifier = Modifier.size(26.dp)
                                        )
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
                                        color = AuroraTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!badge.isNullOrBlank()) {
                                        Surface(
                                            color = AuroraMint.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                color = AuroraMintBright,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = priceLine,
                                    color = AuroraTextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = descLine,
                                    color = AuroraTextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                // 1. Monthly Plan Intro Card (3D gift box & free trial badge, neutral card style)
                IntroPlanShowcaseCard(
                    isMonthly = true,
                    title = sessionModel.tr("sub_plan_monthly_title"),
                    priceLine = "$resolvedMonthly / ${sessionModel.tr("paywall_period_month")}",
                    descLine = sessionModel.tr("sub_plan_monthly_desc_fmt").format(resolvedMonthly),
                    badge = sessionModel.tr("onb_s4_monthly_badge")
                )

                // 2. Annual Plan Intro Card
                IntroPlanShowcaseCard(
                    isMonthly = false,
                    title = sessionModel.tr("sub_plan_yearly_title"),
                    priceLine = "$resolvedAnnual / ${sessionModel.tr("paywall_period_year")}",
                    descLine = sessionModel.tr("sub_plan_yearly_desc_fmt").format(resolvedAnnual),
                    badge = null
                )

                // 3-item Benefit Checklist (matching AnnualPlanManageScreen order & density)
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
                            Icon(Icons.Rounded.CheckCircle, null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                            Text(
                                text = benefit,
                                color = Color(0xFFE3F2ED),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Preserved Data reassurance for expired/returning users
                if (subscriptionState.status == SubscriptionStatus.EXPIRED ||
                    subscriptionState.status == SubscriptionStatus.REFUNDED
                ) {
                    Text(
                        text = sessionModel.tr("paywall_data_preserved_note"),
                        color = AuroraMint,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )
                }

                // Clear Deferred & Renewal Notice (matching AnnualPlanManageScreen)
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AuroraTextMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = sessionModel.tr("paywall_deferred_note"),
                            color = AuroraTextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        )
                        Text(
                            text = sessionModel.tr("onb_s4_notice"),
                            color = AuroraTextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Conditional Billing Error (hidden in normal state)
                if (!billingError.isNullOrBlank()) {
                    val resolvedError = if (billingError.startsWith("billing_err_")) {
                        sessionModel.tr(billingError)
                    } else {
                        billingError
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

// ---------------------------------------------------------------------------
// Step 5: Profile Name Setup & Complete Onboarding
// ---------------------------------------------------------------------------
@Composable
private fun OnboardingStep5ProfileSetup(
    sessionModel: GuidedSessionViewModel,
    isHardGate: Boolean,
    isGoogleLinked: Boolean,
    googleEmail: String?,
    isConnectingGoogle: Boolean,
    billingError: String?,
    onConnectGoogle: () -> Unit,
    onBackToStep4: () -> Unit,
    onCompleteAndStart: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val suggestedName = remember(googleEmail) {
        val saved = prefs.userNickname.trim()
        when {
            saved.isNotBlank() -> saved
            !googleEmail.isNullOrBlank() -> googleEmail.substringBefore("@").take(12)
            else -> ""
        }
    }
    var nicknameInput by remember { mutableStateOf(suggestedName) }
    LaunchedEffect(googleEmail) {
        if (nicknameInput.isBlank() && !googleEmail.isNullOrBlank()) {
            nicknameInput = googleEmail.substringBefore("@").take(12)
        }
    }
    var isSaving by remember { mutableStateOf(false) }
    val hasProfileName = nicknameInput.trim().isNotBlank()
    val isReadyToStart = isGoogleLinked && hasProfileName && !isSaving
    val nameFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val ctaShape = RoundedCornerShape(27.dp)
    val ctaGateLabel = when {
        !isGoogleLinked -> sessionModel.tr("onb_s5_cta_need_google")
        !hasProfileName -> sessionModel.tr("onb_s5_cta_need_name")
        else -> sessionModel.tr("onb_s5_cta_start_trial_0")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1614), AuroraBg, AuroraBg)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraMintDeep.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.20f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.20f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.imePadding(),
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 6-step indicator (Profile Setup = index 5)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(6) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 5) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 5) AuroraMint else Color.White.copy(alpha = 0.24f))
                            )
                        }
                    }

                    // Show billing error clearly if Play Store product is unavailable
                    if (!billingError.isNullOrBlank()) {
                        val resolvedError = if (billingError.startsWith("billing_err_")) {
                            sessionModel.tr(billingError)
                        } else {
                            billingError
                        }
                        Text(
                            text = resolvedError,
                            color = Color(0xFFFB7185),
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Smart CTA gate: dims until both steps are complete and labels exactly what is missing
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .then(
                                if (isReadyToStart) {
                                    Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = ctaShape,
                                        clip = false,
                                        ambientColor = AuroraMint.copy(alpha = 0.55f),
                                        spotColor = AuroraMint.copy(alpha = 0.55f)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clip(ctaShape)
                            .background(
                                if (isReadyToStart) {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7), Color(0xFF72E5C0))
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF152320), Color(0xFF152320))
                                    )
                                }
                            )
                            .then(
                                if (isReadyToStart) {
                                    Modifier
                                } else {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = AuroraMint.copy(alpha = 0.28f),
                                        shape = ctaShape
                                    )
                                }
                            )
                            .clickable(enabled = !isSaving && !isConnectingGoogle) {
                                if (!isGoogleLinked) {
                                    // Gate tap launches the Google sign-in prompt directly
                                    onConnectGoogle()
                                    return@clickable
                                }
                                val clean = nicknameInput.trim()
                                if (clean.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("onb_s5_need_name"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    nameFocusRequester.requestFocus()
                                    keyboardController?.show()
                                    return@clickable
                                }
                                // Save locally immediately and sync Firestore asynchronously so transition never hangs
                                prefs.userNickname = clean
                                GlobalCheerManager.updateMyProfile(context, clean, prefs.userTagCode)
                                onCompleteAndStart()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.4.dp,
                                color = AuroraMintOnBtn
                            )
                        } else {
                            Text(
                                text = ctaGateLabel,
                                color = if (isReadyToStart) AuroraMintOnBtn else Color(0xFFA9C6BB),
                                fontSize = if (isReadyToStart) 15.5.sp else 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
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
                // Top Back / Close bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToStep4, modifier = Modifier.size(34.dp)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_arrow_back),
                            contentDescription = null,
                            tint = AuroraTextSecondary
                        )
                    }
                    if (!isHardGate) {
                        IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Close, contentDescription = sessionModel.tr("btn_close"), tint = AuroraTextSecondary)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(34.dp))
                    }
                }

                // Top Step 5 Pill Badge
                Surface(
                    color = Color(0xFF152A22),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = AuroraMintBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = sessionModel.tr("onb_s5_badge"),
                            color = Color(0xFFD5F9EC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Circular 3D Lumi Default Profile Avatar with Mint Halo Ring
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AuroraMint.copy(alpha = 0.36f), Color.Transparent),
                                center = center,
                                radius = size.minDimension / 2f
                            )
                        )
                    }
                    Surface(
                        modifier = Modifier.size(96.dp),
                        shape = CircleShape,
                        color = Color(0xFF102420),
                        border = BorderStroke(2.2.dp, AuroraMint),
                        shadowElevation = 8.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(0f, -0.06f),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.24f
                                    scaleY = 1.24f
                                }
                        )
                    }
                }

                // Headline & crisp one-line helper
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = sessionModel.tr("onb_s5_title"),
                        color = AuroraTextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = sessionModel.tr("onb_s5_two_steps_hint"),
                        color = AuroraMintBright,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                // Unified 2-step card: Step 1 Google account, Step 2 Profile name
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = AuroraGlass,
                    border = BorderStroke(1.2.dp, AuroraMint.copy(alpha = 0.35f)),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Step 1: Google account
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OnboardingStepNumberCircle(number = 1)
                                Text(
                                    text = sessionModel.tr("onb_s5_step1_google"),
                                    color = AuroraMintBright,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!isGoogleLinked) {
                                // Prominent mint connect button
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isConnectingGoogle, onClick = onConnectGoogle),
                                    color = AuroraMint,
                                    shape = RoundedCornerShape(14.dp),
                                    shadowElevation = 4.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isConnectingGoogle) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = AuroraMintOnBtn
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FourColorGoogleLogo(modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(9.dp))
                                        Text(
                                            text = sessionModel.tr("onb_s5_google_connect_cta"),
                                            color = AuroraMintOnBtn,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                // Linked account row: G logo + email + mint check + bright outlined Change button
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = Color(0xFF0A1413),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FourColorGoogleLogo(modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (!googleEmail.isNullOrBlank()) {
                                                googleEmail
                                            } else {
                                                sessionModel.tr("onb_s5_google_connect_cta")
                                            },
                                            color = Color(0xFFD5F9EC),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = AuroraMint,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable(enabled = !isConnectingGoogle, onClick = onConnectGoogle),
                                            color = AuroraMint.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.3.dp, AuroraMint)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isConnectingGoogle) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(12.dp),
                                                        strokeWidth = 1.8.dp,
                                                        color = AuroraMintBright
                                                    )
                                                } else {
                                                    Text(
                                                        text = sessionModel.tr("onb_s5_change_account"),
                                                        color = AuroraMintBright,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = AuroraGlassBorder.copy(alpha = 0.85f))

                        // Step 2: Profile name
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OnboardingStepNumberCircle(number = 2)
                                Text(
                                    text = sessionModel.tr("onb_s5_name_label"),
                                    color = AuroraMintBright,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedTextField(
                                value = nicknameInput,
                                onValueChange = { if (it.length <= 16) nicknameInput = it },
                                placeholder = {
                                    Text(
                                        text = sessionModel.tr("onb_s5_name_placeholder"),
                                        color = AuroraTextMuted,
                                        fontSize = 14.5.sp
                                    )
                                },
                                singleLine = true,
                                trailingIcon = {
                                    if (nicknameInput.isNotEmpty()) {
                                        IconButton(onClick = { nicknameInput = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                tint = AuroraTextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = AuroraTextPrimary,
                                    unfocusedTextColor = AuroraTextPrimary,
                                    focusedBorderColor = AuroraMint,
                                    unfocusedBorderColor = AuroraGlassBorder,
                                    focusedContainerColor = Color(0xFF0A1413),
                                    unfocusedContainerColor = Color(0xFF0A1413),
                                    cursorColor = AuroraMint
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(nameFocusRequester)
                            )
                            Text(
                                text = sessionModel.tr("onb_s5_name_hint"),
                                color = AuroraTextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepNumberCircle(number: Int) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(AuroraMint.copy(alpha = 0.16f))
            .border(1.dp, AuroraMint.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            color = AuroraMintBright,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/**
 * Returning-user Start Guide shown on app launch:
 * - Hosts the full 6-page HorizontalPager starting at Step 1.
 * - Auto-enters Home after 10 seconds if the user stays idle on Step 1; cancels the countdown
 *   as soon as the user swipes or taps Next so they can browse all 6 steps freely.
 */
@Composable
fun ReturningUserIntroScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSubscribeClicked: (String) -> Unit = {},
    onSwitchToAnnualClicked: () -> Unit = {},
    onEnterHome: () -> Unit
) {
    PaywallScreen(
        sessionModel = sessionModel,
        subscriptionState = subscriptionState,
        onSubscribeClicked = onSubscribeClicked,
        onSwitchToAnnualClicked = onSwitchToAnnualClicked,
        onClose = onEnterHome,
        isHardGate = false,
        initialPageOverride = 0,
        autoCloseCountdownSeconds = 10,
        onSkipToHome = onEnterHome
    )
}
