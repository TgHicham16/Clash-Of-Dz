package com.example.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

data class GemPack(
    val productId: String,
    val gems: Long,
    val fallbackPriceUsd: String,
    val badgeTag: String = "" // "", "popular", "best_value"
)

val GEM_PACK_CATALOG: List<GemPack> = listOf(
    GemPack(productId = "clashofdz_gems_80", gems = 80L, fallbackPriceUsd = "$0.99"),
    GemPack(productId = "clashofdz_gems_250", gems = 250L, fallbackPriceUsd = "$2.49", badgeTag = "popular"),
    GemPack(productId = "clashofdz_gems_650", gems = 650L, fallbackPriceUsd = "$4.99"),
    GemPack(productId = "clashofdz_gems_1500", gems = 1500L, fallbackPriceUsd = "$9.99", badgeTag = "best_value")
)

data class VerifiedGemPurchase(
    val pack: GemPack,
    val orderId: String,
    val purchaseTokenHash: String
)

enum class PlayBillingStatus {
    IDLE,
    CONNECTING,
    READY,
    STORE_UNAVAILABLE,
    PURCHASING
}

/**
 * Official Google Play Billing Library v7 manager for Clash of DZ Gem Recharges.
 * Supports Visa, Mastercard, Google Play Balance, Gift Cards, and Carrier Billing natively
 * through Google Play's compliant checkout sheet.
 */
class PlayBillingManager(
    context: Context
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initialized = AtomicBoolean(false)

    private val _status = MutableStateFlow(PlayBillingStatus.IDLE)
    val status: StateFlow<PlayBillingStatus> = _status.asStateFlow()

    private val _formattedPrices = MutableStateFlow<Map<String, String>>(emptyMap())
    val formattedPrices: StateFlow<Map<String, String>> = _formattedPrices.asStateFlow()

    private val _storeProductsReady = MutableStateFlow(false)
    val storeProductsReady: StateFlow<Boolean> = _storeProductsReady.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private val consumedTokensInSession = mutableSetOf<String>()

    @Volatile
    private var onVerifiedPurchaseCallback: ((VerifiedGemPurchase) -> Unit)? = null

    @Volatile
    private var onPurchaseErrorCallback: ((String) -> Unit)? = null

    private var billingClient: BillingClient? = null

    fun setListeners(
        onVerifiedPurchase: (VerifiedGemPurchase) -> Unit,
        onPurchaseError: (String) -> Unit
    ) {
        onVerifiedPurchaseCallback = onVerifiedPurchase
        onPurchaseErrorCallback = onPurchaseError
    }

    fun connectAndLoadProducts() {
        if (billingClient?.isReady == true) {
            if (productDetailsMap.isEmpty()) {
                queryGemPackDetails()
            }
            return
        }
        if (!initialized.compareAndSet(false, true)) {
            return
        }
        _status.value = PlayBillingStatus.CONNECTING

        val client = runCatching {
            BillingClient.newBuilder(appContext)
                .setListener(this)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .build()
                )
                .build()
        }.onFailure { err ->
            Log.w(TAG, "Failed to create BillingClient", err)
            initialized.set(false)
            _status.value = PlayBillingStatus.STORE_UNAVAILABLE
        }.getOrNull() ?: return

        billingClient = client
        startBillingConnection(client)
    }

    private fun startBillingConnection(client: BillingClient) {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _status.value = PlayBillingStatus.READY
                    queryGemPackDetails()
                    restoreUnconsumedPurchases()
                } else {
                    Log.w(TAG, "Billing setup unavailable: ${billingResult.responseCode} ${billingResult.debugMessage}")
                    initialized.set(false)
                    _status.value = PlayBillingStatus.STORE_UNAVAILABLE
                }
            }

            override fun onBillingServiceDisconnected() {
                initialized.set(false)
                _status.value = PlayBillingStatus.IDLE
            }
        })
    }

    private fun queryGemPackDetails() {
        val client = billingClient ?: return
        val productList = GEM_PACK_CATALOG.map { pack ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pack.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val updatedPrices = mutableMapOf<String, String>()
                productDetailsMap.clear()
                for (details in productDetailsList) {
                    productDetailsMap[details.productId] = details
                    val formatted = details.oneTimePurchaseOfferDetails?.formattedPrice
                    if (!formatted.isNullOrBlank()) {
                        updatedPrices[details.productId] = formatted
                    }
                }
                _formattedPrices.value = updatedPrices
                _storeProductsReady.value = productDetailsMap.isNotEmpty()
                _status.value = PlayBillingStatus.READY
            } else {
                Log.w(TAG, "queryProductDetails failed: ${billingResult.debugMessage}")
                _storeProductsReady.value = false
            }
        }
    }

    private fun restoreUnconsumedPurchases() {
        val client = billingClient ?: return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            }
        }
    }

    /**
     * Launches the official Google Play checkout sheet (Visa / Mastercard / Google Play Balance).
     * Returns false if the product SKU is not yet published in Google Play Console.
     */
    fun launchPurchaseFlow(activity: Activity, productId: String): Boolean {
        val client = billingClient
        if (client == null || !client.isReady) {
            connectAndLoadProducts()
            return false
        }
        val details = productDetailsMap[productId] ?: return false
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        _status.value = PlayBillingStatus.PURCHASING
        val result = client.launchBillingFlow(activity, billingFlowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _status.value = PlayBillingStatus.READY
            onPurchaseErrorCallback?.invoke(result.debugMessage.ifBlank { "Google Play checkout unavailable." })
            return false
        }
        return true
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        _status.value = PlayBillingStatus.READY
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // Silent clean dismissal when user cancels Google Play sheet
            }
            else -> {
                val msg = billingResult.debugMessage.ifBlank {
                    "Google Play billing error (${billingResult.responseCode})"
                }
                mainHandler.post { onPurchaseErrorCallback?.invoke(msg) }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            return
        }
        val token = purchase.purchaseToken
        if (token.isBlank() || !consumedTokensInSession.add(token)) {
            return
        }
        val matchedPack = purchase.products.firstNotNullOfOrNull { prodId ->
            GEM_PACK_CATALOG.firstOrNull { it.productId == prodId }
        } ?: return

        val client = billingClient ?: return
        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(token)
            .build()

        // Consume first so replay attacks cannot credit the same Google Play receipt twice
        client.consumeAsync(consumeParams) { consumeResult, _ ->
            if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val tokenHash = sha256Hex(token).take(32)
                val orderId = (purchase.orderId ?: "GP_$tokenHash")
                    .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
                    .take(80)
                val verified = VerifiedGemPurchase(
                    pack = matchedPack,
                    orderId = orderId,
                    purchaseTokenHash = tokenHash
                )
                mainHandler.post { onVerifiedPurchaseCallback?.invoke(verified) }
            } else {
                consumedTokensInSession.remove(token)
                mainHandler.post {
                    onPurchaseErrorCallback?.invoke(
                        consumeResult.debugMessage.ifBlank { "Failed to confirm Google Play purchase." }
                    )
                }
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient?.endConnection() }
        billingClient = null
        initialized.set(false)
        _status.value = PlayBillingStatus.IDLE
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}
