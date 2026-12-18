package com.lihan.kardo.core.domain

object SupporterProductIds {
    const val SUPPORTER_UNLOCK = "kardo_supporter_unlock"
}

enum class SupporterPurchaseState {
    IDLE,
    LOADING,
    PENDING,
    PURCHASED,
    ERROR
}

enum class SupporterError {
    BILLING_UNAVAILABLE,
    PURCHASE_CANCELLED,
    PURCHASE_FAILED,
    ACKNOWLEDGE_FAILED,
    NO_PURCHASE_FOUND
}

data class SupporterEntitlement(
    val isSupporter: Boolean = false,
    val localizedPrice: String? = null,
    val purchaseState: SupporterPurchaseState = SupporterPurchaseState.IDLE,
    val isDebugOverrideEnabled: Boolean = false,
    val error: SupporterError? = null
)

sealed interface SupporterRefreshOutcome {
    data object Owned : SupporterRefreshOutcome
    data object Pending : SupporterRefreshOutcome
    data class NotOwned(val downgraded: Boolean) : SupporterRefreshOutcome
    data class Error(val error: SupporterError) : SupporterRefreshOutcome
}

sealed interface SupporterPurchaseLaunchResult {
    data object Launched : SupporterPurchaseLaunchResult
    data object Unavailable : SupporterPurchaseLaunchResult
    data object AlreadyOwned : SupporterPurchaseLaunchResult
    data object Error : SupporterPurchaseLaunchResult
}
