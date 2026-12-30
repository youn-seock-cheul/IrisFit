package com.example.myapplication.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.myapplication.data.GoogleAuthManager
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Billing Library 9.2.1 Manager (billing.md §2 & §4)
 * - Supports unified single Subscription ID (`irisfit_pro`) with `monthly` ($3.99 + 60-day new-customer trial)
 *   and `yearly` ($24.99) Base Plans, with graceful fallback to legacy SKU IDs during Console migration.
 * - Selects the 60-day Free Trial Offer automatically when Play marks the account eligible.
 * - Uses `SubscriptionUpdateParams` + `ReplacementMode.DEFERRED` for Monthly -> Annual plan switches
 *   so remaining trial/monthly time is preserved with zero double-billing.
 * - Binds `obfuscatedAccountId` (SHA-256 of Firebase UID) and verifies tokens via `verifyPlaySubscription`.
 */
class BillingManager(
    private val context: Context,
    private val entitlementManager: EntitlementManager
) : PurchasesUpdatedListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isConnecting = AtomicBoolean(false)

    private val _productDetailsList = MutableStateFlow<List<ProductDetails>>(emptyList())
    val productDetailsList: StateFlow<List<ProductDetails>> = _productDetailsList.asStateFlow()

    // Stores localization keys (e.g. "billing_err_connecting") or Play debug info
    private val _billingErrorMessage = MutableStateFlow<String?>(null)
    val billingErrorMessage: StateFlow<String?> = _billingErrorMessage.asStateFlow()

    private val _purchaseSuccessCount = MutableStateFlow(0)
    val purchaseSuccessCount: StateFlow<Int> = _purchaseSuccessCount.asStateFlow()

    private data class PendingLaunchRequest(
        val activityRef: java.lang.ref.WeakReference<Activity>,
        val planKey: String,
        val oldPurchaseToken: String?
    )

    @Volatile
    private var pendingLaunchRequest: PendingLaunchRequest? = null

    @Volatile
    private var lastLaunchedBasePlanId: String? = null

    @Volatile
    private var lastLaunchedHadFreeTrial: Boolean = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startBillingConnection() {
        if (billingClient.isReady || !isConnecting.compareAndSet(false, true)) return
        _billingErrorMessage.value = null
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                isConnecting.set(false)
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d(TAG, "BillingClient setup finished")
                    queryProductDetails()
                    queryPurchases()
                } else {
                    Log.e(TAG, "BillingClient setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                    pendingLaunchRequest = null
                    _billingErrorMessage.value = when (billingResult.responseCode) {
                        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> "billing_err_unavailable"
                        else -> "billing_err_connecting"
                    }
                    // Transient connection failure must not wipe a valid cached entitlement
                    entitlementManager.updateFromPlayBillingPurchase(
                        hasActivePurchase = false,
                        isTransientError = true
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnecting.set(false)
                Log.w(TAG, "BillingClient temporarily disconnected; auto-reconnection is enabled.")
            }
        })
    }

    fun endConnection() {
        runCatching {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        }
    }

    fun refreshProducts() {
        if (billingClient.isReady) {
            queryProductDetails()
        } else {
            startBillingConnection()
        }
    }

    private fun queryProductDetails() {
        val productList = listOf(
            PRODUCT_ID_PRO,
            PRODUCT_ID_PRO_MONTHLY,
            PRODUCT_ID_PRO_YEARLY
        ).distinct().map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            val detailsList = queryProductDetailsResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                _productDetailsList.value = detailsList
                _billingErrorMessage.value = null
                Log.d(TAG, "Product details retrieved: ${detailsList.size} products")
                val pending = pendingLaunchRequest
                if (pending != null) {
                    pendingLaunchRequest = null
                    val act = pending.activityRef.get()
                    if (act != null && !act.isFinishing && !act.isDestroyed) {
                        mainHandler.post {
                            launchFlowInternal(act, pending.planKey, pending.oldPurchaseToken, isRetry = true)
                        }
                    }
                }
            } else {
                Log.e(TAG, "Failed to query product details: ${billingResult.responseCode} ${billingResult.debugMessage}")
                pendingLaunchRequest = null
                _billingErrorMessage.value = if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    "billing_err_unavailable"
                } else {
                    "billing_err_no_products"
                }
            }
        }
    }

    private data class ResolvedPlanOffer(
        val details: ProductDetails,
        val offer: ProductDetails.SubscriptionOfferDetails,
        val basePlanId: String,
        val hasFreeTrial: Boolean
    )

    private fun resolveOfferForPlan(planOrProductKey: String): ResolvedPlanOffer? {
        val targetBasePlan = when (planOrProductKey) {
            BASE_PLAN_YEARLY, PRODUCT_ID_PRO_YEARLY -> BASE_PLAN_YEARLY
            else -> BASE_PLAN_MONTHLY
        }
        val list = _productDetailsList.value

        // 1. Prefer unified single subscription product `irisfit_pro` matching basePlanId
        val unified = list.firstOrNull { it.productId == PRODUCT_ID_PRO }
        if (unified != null) {
            val matchingOffers = unified.subscriptionOfferDetails.orEmpty()
                .filter { it.basePlanId == targetBasePlan }
            val selected = pickBestOffer(matchingOffers, preferFreeTrial = (targetBasePlan == BASE_PLAN_MONTHLY))
            if (selected != null) {
                return ResolvedPlanOffer(
                    details = unified,
                    offer = selected,
                    basePlanId = targetBasePlan,
                    hasFreeTrial = hasZeroPricePhase(selected)
                )
            }
        }

        // 2. Fallback to legacy separate SKU IDs (`irisfit_pro_monthly` / `irisfit_pro_yearly`)
        val legacyProductId = if (targetBasePlan == BASE_PLAN_YEARLY) PRODUCT_ID_PRO_YEARLY else PRODUCT_ID_PRO_MONTHLY
        val legacy = list.firstOrNull { it.productId == legacyProductId } ?: return null
        val selected = pickBestOffer(
            legacy.subscriptionOfferDetails.orEmpty(),
            preferFreeTrial = (targetBasePlan == BASE_PLAN_MONTHLY)
        ) ?: return null
        return ResolvedPlanOffer(
            details = legacy,
            offer = selected,
            basePlanId = targetBasePlan,
            hasFreeTrial = hasZeroPricePhase(selected)
        )
    }

    private fun hasZeroPricePhase(offer: ProductDetails.SubscriptionOfferDetails): Boolean =
        offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }

    /**
     * For monthly signups, Google Play automatically returns the 60-day Free Trial Offer ONLY
     * to eligible new customers ("Never had any subscription in this app"). We prefer that offer
     * when present and fall back to the base plan (`offerId == null`) for returning accounts.
     */
    private fun pickBestOffer(
        offers: List<ProductDetails.SubscriptionOfferDetails>,
        preferFreeTrial: Boolean
    ): ProductDetails.SubscriptionOfferDetails? {
        if (offers.isEmpty()) return null
        if (preferFreeTrial) {
            offers.firstOrNull { it.offerId != null && hasZeroPricePhase(it) }?.let { return it }
        }
        return offers.firstOrNull { it.offerId == null } ?: offers.first()
    }

    fun hasFreeTrialOffer(planKey: String = BASE_PLAN_MONTHLY): Boolean {
        return resolveOfferForPlan(planKey)?.hasFreeTrial == true
    }

    fun getFreeTrialDays(planKey: String = BASE_PLAN_MONTHLY): Int? {
        val resolved = resolveOfferForPlan(planKey) ?: return null
        val freePhase = resolved.offer.pricingPhases.pricingPhaseList.firstOrNull { it.priceAmountMicros == 0L }
            ?: return null
        val periodDays = parseIsoPeriodToDays(freePhase.billingPeriod) ?: return null
        return periodDays * freePhase.billingCycleCount.coerceAtLeast(1)
    }

    fun getFormattedRecurringPrice(planKey: String): String? {
        val resolved = resolveOfferForPlan(planKey) ?: return null
        val phases = resolved.offer.pricingPhases.pricingPhaseList
        return phases.lastOrNull { it.priceAmountMicros > 0L }?.formattedPrice
            ?: phases.lastOrNull()?.formattedPrice
    }

    fun getFormattedPrice(productId: String): String? {
        val resolved = resolveOfferForPlan(productId) ?: return null
        val phases = resolved.offer.pricingPhases.pricingPhaseList
        if (phases.isEmpty()) return null
        val recurring = phases.lastOrNull { it.priceAmountMicros > 0L }?.formattedPrice ?: phases.last().formattedPrice
        return recurring
    }

    /**
     * Launches initial subscription purchase (defaults to Monthly with 60-day Free Trial Offer if eligible).
     */
    fun launchSubscriptionFlow(activity: Activity, planKey: String = BASE_PLAN_MONTHLY) {
        launchFlowInternal(activity, planKey = planKey, oldPurchaseToken = null)
    }

    /**
     * Launches Monthly -> Annual subscription replacement using ReplacementMode.DEFERRED (billing.md §2-1):
     * preserves the user's remaining 60-day trial or current monthly period and transitions seamlessly
     * to the Annual plan at expiry with zero double-billing.
     */
    fun launchPlanChangeFlow(
        activity: Activity,
        targetPlanKey: String = BASE_PLAN_YEARLY,
        oldPurchaseToken: String? = entitlementManager.subscriptionState.value.activePurchaseToken
    ) {
        if (oldPurchaseToken.isNullOrBlank()) {
            launchSubscriptionFlow(activity, targetPlanKey)
            return
        }
        launchFlowInternal(activity, planKey = targetPlanKey, oldPurchaseToken = oldPurchaseToken)
    }

    private fun launchFlowInternal(
        activity: Activity,
        planKey: String,
        oldPurchaseToken: String?,
        isRetry: Boolean = false
    ) {
        if (!billingClient.isReady) {
            if (!isRetry) {
                pendingLaunchRequest = PendingLaunchRequest(
                    activityRef = java.lang.ref.WeakReference(activity),
                    planKey = planKey,
                    oldPurchaseToken = oldPurchaseToken
                )
                _billingErrorMessage.value = null
                startBillingConnection()
            } else {
                _billingErrorMessage.value = "billing_err_connecting"
            }
            return
        }

        val resolved = resolveOfferForPlan(planKey)
        if (resolved == null) {
            if (!isRetry) {
                pendingLaunchRequest = PendingLaunchRequest(
                    activityRef = java.lang.ref.WeakReference(activity),
                    planKey = planKey,
                    oldPurchaseToken = oldPurchaseToken
                )
                _billingErrorMessage.value = null
                queryProductDetails()
            } else {
                _billingErrorMessage.value = "billing_err_no_products"
            }
            return
        }
        pendingLaunchRequest = null

        val offerToken = resolved.offer.offerToken
        if (offerToken.isBlank()) {
            _billingErrorMessage.value = "billing_err_no_offer"
            return
        }

        lastLaunchedBasePlanId = resolved.basePlanId
        lastLaunchedHadFreeTrial = resolved.hasFreeTrial

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(resolved.details)
                .setOfferToken(offerToken)
                .build()
        )

        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)

        // Bind purchase cryptographically to current Firebase UID to block cross-account misuse
        GoogleAuthManager.obfuscatedAccountIdForCurrentUser()?.let { accountHash ->
            flowBuilder.setObfuscatedAccountId(accountHash)
        }

        // Apply ReplacementMode.DEFERRED when switching an existing subscription (Monthly -> Annual)
        if (!oldPurchaseToken.isNullOrBlank()) {
            val updateParams = BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                .setOldPurchaseToken(oldPurchaseToken)
                .setSubscriptionReplacementMode(
                    BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.DEFERRED
                )
                .build()
            flowBuilder.setSubscriptionUpdateParams(updateParams)
        }

        val result = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingErrorMessage.value = when (result.responseCode) {
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> "billing_err_unavailable"
                else -> "billing_err_launch_failed"
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase -> handlePurchase(purchase, isFreshPurchase = true) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "User canceled billing flow")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryPurchases()
            }
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                _billingErrorMessage.value = "billing_err_unavailable"
            }
            else -> {
                Log.e(TAG, "Purchase failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                _billingErrorMessage.value = "billing_err_launch_failed"
            }
        }
    }

    private fun inferBasePlanFromPurchase(purchase: Purchase): String? {
        return when {
            purchase.products.contains(PRODUCT_ID_PRO_YEARLY) -> BASE_PLAN_YEARLY
            purchase.products.contains(PRODUCT_ID_PRO_MONTHLY) -> BASE_PLAN_MONTHLY
            else -> lastLaunchedBasePlanId ?: entitlementManager.subscriptionState.value.activeBasePlanId
        }
    }

    private fun handlePurchase(purchase: Purchase, attempt: Int = 1, isFreshPurchase: Boolean = true) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                val productId = purchase.products.firstOrNull().orEmpty()
                val basePlanId = inferBasePlanFromPurchase(purchase)
                if (!purchase.isAcknowledged) {
                    val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.d(TAG, "Purchase acknowledged successfully")
                            _billingErrorMessage.value = null
                            applyConfirmedPurchase(purchase, productId, basePlanId, isFreshPurchase)
                        } else if (attempt < 3) {
                            Log.w(TAG, "Acknowledge failed (${billingResult.responseCode}); retrying attempt ${attempt + 1}")
                            mainHandler.postDelayed({ handlePurchase(purchase, attempt + 1, isFreshPurchase) }, 1500L * attempt)
                        } else {
                            Log.e(TAG, "Acknowledge failed after retries: ${billingResult.debugMessage}")
                            _billingErrorMessage.value = "billing_err_ack_failed"
                        }
                    }
                } else {
                    _billingErrorMessage.value = null
                    applyConfirmedPurchase(purchase, productId, basePlanId, isFreshPurchase)
                }
            }
            Purchase.PurchaseState.PENDING -> {
                _billingErrorMessage.value = "billing_err_pending"
            }
        }
    }

    private fun applyConfirmedPurchase(
        purchase: Purchase,
        productId: String,
        basePlanId: String?,
        isFreshPurchase: Boolean = false
    ) {
        entitlementManager.updateFromPlayBillingPurchase(
            hasActivePurchase = true,
            isAutoRenewing = purchase.isAutoRenewing,
            purchaseToken = purchase.purchaseToken,
            basePlanId = basePlanId,
            isTrialOfferHint = lastLaunchedHadFreeTrial
        )
        FirebaseSubscriptionRepository.verifyPurchaseWithServer(
            purchaseToken = purchase.purchaseToken,
            productId = productId.ifBlank { PRODUCT_ID_PRO },
            basePlanId = basePlanId,
            entitlementManager = entitlementManager
        )
        if (isFreshPurchase) {
            _purchaseSuccessCount.value += 1
        }
    }

    fun queryPurchases() {
        restorePurchases {}
    }

    fun restorePurchases(onResult: (Boolean) -> Unit = {}) {
        fun postResult(restored: Boolean) {
            mainHandler.post { onResult(restored) }
        }

        if (!billingClient.isReady) {
            startBillingConnection()
            postResult(false)
            return
        }

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val activePurchase = purchases.firstOrNull { purchase ->
                    val matchesKnownSku = purchase.products.contains(PRODUCT_ID_PRO) ||
                        purchase.products.contains(PRODUCT_ID_PRO_MONTHLY) ||
                        purchase.products.contains(PRODUCT_ID_PRO_YEARLY)
                    matchesKnownSku && purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (activePurchase != null) {
                    if (!activePurchase.isAcknowledged) {
                        handlePurchase(activePurchase, isFreshPurchase = false)
                    } else {
                        val productId = activePurchase.products.firstOrNull().orEmpty()
                        val basePlanId = inferBasePlanFromPurchase(activePurchase)
                        applyConfirmedPurchase(activePurchase, productId, basePlanId, isFreshPurchase = false)
                    }
                    postResult(true)
                } else {
                    entitlementManager.updateFromPlayBillingPurchase(
                        hasActivePurchase = false,
                        isAutoRenewing = false
                    )
                    postResult(false)
                }
            } else {
                _billingErrorMessage.value = if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    "billing_err_unavailable"
                } else {
                    "billing_err_connecting"
                }
                // Preserve cached entitlement on transient query failure
                entitlementManager.updateFromPlayBillingPurchase(
                    hasActivePurchase = false,
                    isTransientError = true
                )
                postResult(false)
            }
        }
    }

    companion object {
        private const val TAG = "IrisFitBilling"

        /** Unified single Play Console Subscription ID (billing.md §2-1). */
        const val PRODUCT_ID_PRO = "irisfit_pro"
        const val BASE_PLAN_MONTHLY = "monthly"
        const val BASE_PLAN_YEARLY = "yearly"

        /** Legacy SKU aliases kept for seamless transition. */
        const val PRODUCT_ID_PRO_MONTHLY = "irisfit_pro_monthly"
        const val PRODUCT_ID_PRO_YEARLY = "irisfit_pro_yearly"
        const val PRODUCT_ID_FAMILY_MONTHLY = PRODUCT_ID_PRO_MONTHLY
        const val PRODUCT_ID_FAMILY_YEARLY = PRODUCT_ID_PRO_YEARLY

        internal fun parseIsoPeriodToDays(isoPeriod: String?): Int? {
            if (isoPeriod.isNullOrBlank()) return null
            val match = Regex("^P(\\d+)([DWMY])$").matchEntire(isoPeriod.trim().uppercase()) ?: return null
            val amount = match.groupValues[1].toIntOrNull() ?: return null
            return when (match.groupValues[2]) {
                "D" -> amount
                "W" -> amount * 7
                "M" -> amount * 30
                "Y" -> amount * 365
                else -> null
            }
        }

        fun openPlaySubscriptionManagement(context: Context): Boolean {
            return runCatching {
                val uri = Uri.Builder()
                    .scheme("https")
                    .authority("play.google.com")
                    .path("store/account/subscriptions")
                    .appendQueryParameter("package", context.packageName)
                    .build()
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
