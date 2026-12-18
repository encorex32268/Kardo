package com.lihan.kardo.core.domain

enum class SubscriptionPlan(val maxSelectedBarcodes: Int?) {
    FREE(maxSelectedBarcodes = null),
    PRO(maxSelectedBarcodes = null);

    fun canSelectMore(currentSelectedCount: Int): Boolean {
        return maxSelectedBarcodes == null || currentSelectedCount < maxSelectedBarcodes
    }

    fun isSelectionLimitReached(currentSelectedCount: Int): Boolean {
        return !canSelectMore(currentSelectedCount)
    }
}
