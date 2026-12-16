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
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Billing Library 9.2.1 Manager
 * - Uses native enableAutoServiceReconnection() and PendingPurchasesParams (one-time + prepaid).
 * - Uses PBL 8+/9+ QueryProductDetailsResult callback signature.
 * - Marshals all UI callbacks safely onto the Main thread.
 * - Emits localization keys for user-facing error messages instead of hardcoded Korean.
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
                    _billingErrorMessage.value = when (billingResult.responseCode) {
                        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> "billing_err_unavailable"
                        else -> "billing_err_connecting"
                    }
                    entitlementManager.updatePlayBillingStatus(hasActivePlaySubscription = false)
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnecting.set(false)
                // PBL 8+/9+ enableAutoServiceReconnection() handles automatic reconnection natively.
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

    private fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_PRO_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_PRO_YEARLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            val detailsList = queryProductDetailsResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                _productDetailsList.value = detailsList
                _billingErrorMessage.value = null
                Log.d(TAG, "Product details retrieved: ${detailsList.size} products")
            } else {
                Log.e(TAG, "Failed to query product details: ${billingResult.responseCode} ${billingResult.debugMessage}")
                _billingErrorMessage.value = if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    "billing_err_unavailable"
                } else {
                    "billing_err_no_products"
                }
            }
        }
    }

    /**
     * Selects the base/primary subscription offer and returns all pricing phases cleanly
     * (e.g., intro price -> recurring price) to comply with Play Subscriptions disclosure policy.
     */
    fun getFormattedPrice(productId: String): String? {
        val details = _productDetailsList.value.firstOrNull { it.productId == productId } ?: return null
        val offer = selectPreferredOffer(details) ?: return null
        val phases = offer.pricingPhases.pricingPhaseList
        if (phases.isEmpty()) return null
        return if (phases.size > 1) {
            val first = phases.first().formattedPrice
            val recurring = phases.last().formattedPrice
            if (first != recurring) "$first -> $recurring" else recurring
        } else {
            phases.first().formattedPrice
        }
    }

    private fun selectPreferredOffer(details: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = details.subscriptionOfferDetails.orEmpty()
        if (offers.isEmpty()) return null
        // Prefer base plan offer (no offerId) when available, otherwise first eligible offer
        return offers.firstOrNull { it.offerId == null } ?: offers.first()
    }

    fun launchSubscriptionFlow(activity: Activity, productId: String = PRODUCT_ID_PRO_YEARLY) {
        if (!billingClient.isReady) {
            startBillingConnection()
            _billingErrorMessage.value = "billing_err_connecting"
            return
        }

        val details = _productDetailsList.value.firstOrNull { it.productId == productId }
        if (details == null) {
            queryProductDetails()
            _billingErrorMessage.value = "billing_err_no_products"
            return
        }

        val offerToken = selectPreferredOffer(details)?.offerToken.orEmpty()
        if (offerToken.isBlank()) {
            _billingErrorMessage.value = "billing_err_no_offer"
            return
        }

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .setOfferToken(offerToken)
                .build()
        )

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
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
                purchases?.forEach { purchase -> handlePurchase(purchase) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "User canceled billing flow")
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

    private fun handlePurchase(purchase: Purchase, attempt: Int = 1) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!purchase.isAcknowledged) {
                    val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.d(TAG, "Purchase acknowledged successfully")
                            _billingErrorMessage.value = null
                            entitlementManager.updatePlayBillingStatus(hasActivePlaySubscription = true)
                        } else if (attempt < 3) {
                            Log.w(TAG, "Acknowledge failed (${billingResult.responseCode}); retrying attempt ${attempt + 1}")
                            mainHandler.postDelayed({ handlePurchase(purchase, attempt + 1) }, 1500L * attempt)
                        } else {
                            Log.e(TAG, "Acknowledge failed after retries: ${billingResult.debugMessage}")
                            _billingErrorMessage.value = "billing_err_ack_failed"
                        }
                    }
                } else {
                    _billingErrorMessage.value = null
                    entitlementManager.updatePlayBillingStatus(hasActivePlaySubscription = true)
                }
            }
            Purchase.PurchaseState.PENDING -> {
                _billingErrorMessage.value = "billing_err_pending"
            }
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
                    (purchase.products.contains(PRODUCT_ID_PRO_MONTHLY) ||
                        purchase.products.contains(PRODUCT_ID_PRO_YEARLY)) &&
                        purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (activePurchase != null) {
                    if (!activePurchase.isAcknowledged) {
                        handlePurchase(activePurchase)
                    } else {
                        entitlementManager.updatePlayBillingStatus(hasActivePlaySubscription = true)
                    }
                    postResult(true)
                } else {
                    entitlementManager.updatePlayBillingStatus(hasActivePlaySubscription = false)
                    postResult(false)
                }
            } else {
                _billingErrorMessage.value = if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    "billing_err_unavailable"
                } else {
                    "billing_err_connecting"
                }
                postResult(false)
            }
        }
    }

    companion object {
        private const val TAG = "IrisFitBilling"
        const val PRODUCT_ID_PRO_MONTHLY = "irisfit_pro_monthly"
        const val PRODUCT_ID_PRO_YEARLY = "irisfit_pro_yearly"
        const val PRODUCT_ID_FAMILY_MONTHLY = PRODUCT_ID_PRO_MONTHLY
        const val PRODUCT_ID_FAMILY_YEARLY = PRODUCT_ID_PRO_YEARLY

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
