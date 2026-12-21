package com.lihan.kardo.core.data.billing

import android.app.Activity
import android.content.Context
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
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal class GooglePlayBillingGateway(
    context: Context
) : PlayBillingGateway {

    private val appContext = context.applicationContext
    private val connectionMutex = Mutex()
    private val _purchaseUpdates = MutableSharedFlow<BillingPurchaseUpdate>(extraBufferCapacity = 8)
    override val purchaseUpdates: Flow<BillingPurchaseUpdate> = _purchaseUpdates.asSharedFlow()

    @Volatile
    private var cachedProductDetails: ProductDetails? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val mapped = purchases.orEmpty().map { it.toRecord() }
                _purchaseUpdates.tryEmit(BillingPurchaseUpdate.Updated(mapped))
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _purchaseUpdates.tryEmit(BillingPurchaseUpdate.UserCancelled)
            }

            else -> {
                _purchaseUpdates.tryEmit(BillingPurchaseUpdate.Error(billingResult.responseCode))
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    private suspend fun ensureConnected(): Boolean = connectionMutex.withLock {
        if (billingClient.isReady) return true
        return withTimeoutOrNull(10_000L) {
            suspendCancellableCoroutine { continuation: CancellableContinuation<Boolean> ->
                billingClient.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (continuation.isActive) {
                            continuation.resume(
                                billingResult.responseCode == BillingClient.BillingResponseCode.OK
                            )
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        if (continuation.isActive) {
                            continuation.resume(false)
                        }
                    }
                })
            }
        } ?: false
    }

    override suspend fun queryProductInfo(productId: String): BillingProductInfo? {
        if (!ensureConnected()) return null
        val details = fetchProductDetails(productId) ?: return null
        val price = details.oneTimePurchaseOfferDetails?.formattedPrice
            ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
            ?: return null
        return BillingProductInfo(
            productId = details.productId,
            formattedPrice = price
        )
    }

    override suspend fun queryPurchases(): Pair<BillingQueryStatus, List<BillingPurchaseRecord>> {
        if (!ensureConnected()) {
            return BillingQueryStatus.UNAVAILABLE to emptyList()
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val result = billingClient.queryPurchasesAsync(params)
        return when (result.billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                BillingQueryStatus.OK to result.purchasesList.map { it.toRecord() }
            }

            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> {
                BillingQueryStatus.UNAVAILABLE to emptyList()
            }

            else -> {
                BillingQueryStatus.ERROR to emptyList()
            }
        }
    }

    override suspend fun acknowledgePurchase(purchaseToken: String): Boolean {
        if (!ensureConnected()) return false
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        val result = billingClient.acknowledgePurchase(params)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        productId: String
    ): SupporterPurchaseLaunchResult {
        if (!ensureConnected()) return SupporterPurchaseLaunchResult.Unavailable
        val details = cachedProductDetails?.takeIf { it.productId == productId }
            ?: fetchProductDetails(productId)
            ?: return SupporterPurchaseLaunchResult.Unavailable

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> SupporterPurchaseLaunchResult.Launched
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> SupporterPurchaseLaunchResult.AlreadyOwned
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> SupporterPurchaseLaunchResult.Unavailable
            else -> SupporterPurchaseLaunchResult.Error
        }
    }

    private suspend fun fetchProductDetails(productId: String): ProductDetails? {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        val result = billingClient.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return null
        }
        val details = result.productDetailsList?.firstOrNull { it.productId == productId }
        if (details != null) {
            cachedProductDetails = details
        }
        return details
    }

    private fun Purchase.toRecord(): BillingPurchaseRecord {
        val mappedState = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> BillingPurchaseState.PURCHASED
            Purchase.PurchaseState.PENDING -> BillingPurchaseState.PENDING
            else -> BillingPurchaseState.UNSPECIFIED
        }
        return BillingPurchaseRecord(
            productIds = productsList.map { it.productId }.ifEmpty { products },
            purchaseToken = purchaseToken,
            state = mappedState,
            isAcknowledged = isAcknowledged
        )
    }
}
