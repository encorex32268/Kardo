package com.lihan.kardo.core.data.billing

import android.app.Activity
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import kotlinx.coroutines.flow.Flow

internal data class BillingProductInfo(
    val productId: String,
    val formattedPrice: String
)

internal enum class BillingQueryStatus {
    OK,
    UNAVAILABLE,
    ERROR
}

internal enum class BillingPurchaseState {
    PURCHASED,
    PENDING,
    UNSPECIFIED
}

internal data class BillingPurchaseRecord(
    val productIds: List<String>,
    val purchaseToken: String,
    val state: BillingPurchaseState,
    val isAcknowledged: Boolean
)

internal sealed interface BillingPurchaseUpdate {
    data class Updated(val purchases: List<BillingPurchaseRecord>) : BillingPurchaseUpdate
    data object UserCancelled : BillingPurchaseUpdate
    data class Error(val responseCode: Int) : BillingPurchaseUpdate
}

internal interface PlayBillingGateway {
    val purchaseUpdates: Flow<BillingPurchaseUpdate>
    suspend fun queryProductInfo(productId: String): BillingProductInfo?
    suspend fun queryPurchases(): Pair<BillingQueryStatus, List<BillingPurchaseRecord>>
    suspend fun acknowledgePurchase(purchaseToken: String): Boolean
    suspend fun launchBillingFlow(activity: Activity, productId: String): SupporterPurchaseLaunchResult
}
