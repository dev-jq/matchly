package com.nextmatchwidget.app.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.nextmatchwidget.app.BuildConfig
import com.nextmatchwidget.app.data.MatchPreferences

/**
 * Manages Google Play Billing for Matchly Premium.
 * Product ID: "matchly_premium_onetime" (one-time purchase)
 *
 * Usage:
 *   val billing = BillingManager(context)
 *   billing.init()
 *   billing.purchasePremium(activity)
 */
class BillingManager(private val context: Context) {

    companion object {
        private const val TAG = "BillingManager"
        const val PRODUCT_ID = "matchly_premium_onetime"
    }

    private var billingClient: BillingClient? = null
    private var productDetails: ProductDetails? = null

    // Callback — wywołany gdy stan premium się zmieni
    var onPremiumStateChanged: ((Boolean) -> Unit)? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    handlePurchase(purchase)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "User cancelled purchase")
            }
            else -> {
                Log.e(TAG, "Purchase error: ${result.debugMessage}")
            }
        }
    }

    fun init() {
        billingClient = BillingClient.newBuilder(context)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()

        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d(TAG, "Billing connected")
                    CoroutineScope(Dispatchers.IO).launch {
                        queryProductDetails()
                        verifyExistingPurchases()
                    }
                } else {
                    Log.e(TAG, "Billing setup failed: ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d(TAG, "Billing disconnected — reconnecting...")
                // Auto-reconnect przy następnej operacji
            }
        })
    }

    // Pobierz szczegóły produktu z Play Store
    private suspend fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient?.queryProductDetails(params)
        }

        if (result?.billingResult?.responseCode == BillingClient.BillingResponseCode.OK) {
            productDetails = result.productDetailsList?.firstOrNull()
            Log.d(TAG, "Product loaded: ${productDetails?.name}")
        }
    }

    // Weryfikuj istniejące zakupy przy starcie aplikacji
    private suspend fun verifyExistingPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient?.queryPurchasesAsync(params)
        }

        val hasPremium = result?.purchasesList?.any { purchase ->
            purchase.products.contains(PRODUCT_ID) &&
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED
        } ?: false

        // Aktualizuj stan premium w preferencjach
        val currentPremium = MatchPreferences.isPremiumFromStore(context)
        if (hasPremium != currentPremium) {
            MatchPreferences.setPremium(context, hasPremium)
            withContext(Dispatchers.Main) {
                onPremiumStateChanged?.invoke(hasPremium)
            }
        }

        Log.d(TAG, "Premium status verified: $hasPremium")
    }

    // Rozpocznij zakup Premium
    fun purchasePremium(activity: Activity) {
        if (BuildConfig.DEBUG) {
            // W debug nie możemy kupować — symuluj zakup
            Log.d(TAG, "DEBUG: Simulating premium purchase")
            return
        }

        val details = productDetails
        if (details == null) {
            Log.e(TAG, "Product details not loaded yet — retry init()")
            // Spróbuj ponownie załadować
            CoroutineScope(Dispatchers.IO).launch {
                queryProductDetails()
            }
            return
        }

        val offerToken = details.oneTimePurchaseOfferDetails?.let {
            // Dla produktów jednorazowych nie ma offer token
            null
        }

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .build()
        )

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val result = billingClient?.launchBillingFlow(activity, flowParams)
        Log.d(TAG, "Launch billing flow: ${result?.debugMessage}")
    }

    // Obsłuż zakup
    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            if (!purchase.isAcknowledged) {
                // Potwierdź zakup (wymagane przez Google)
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()

                CoroutineScope(Dispatchers.IO).launch {
                    billingClient?.acknowledgePurchase(acknowledgePurchaseParams)
                    Log.d(TAG, "Purchase acknowledged")
                }
            }

            // Aktywuj premium
            MatchPreferences.setPremium(context, true)
            CoroutineScope(Dispatchers.Main).launch {
                onPremiumStateChanged?.invoke(true)
            }
            Log.d(TAG, "Premium activated!")
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            Log.d(TAG, "Purchase pending — waiting for confirmation")
        }
    }

    fun destroy() {
        billingClient?.endConnection()
    }
}