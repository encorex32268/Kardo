package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.SupporterEntitlement
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.SupporterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSupporterRepository(
    initial: SupporterEntitlement = SupporterEntitlement()
) : SupporterRepository {

    val entitlementFlow = MutableStateFlow(initial)
    var refreshOutcome: SupporterRefreshOutcome = SupporterRefreshOutcome.NotOwned(downgraded = false)
    var refreshCalls: Int = 0
        private set
    var clearErrorCalls: Int = 0
        private set

    override fun observeEntitlement(): Flow<SupporterEntitlement> = entitlementFlow

    override suspend fun refreshEntitlement(isUserInitiated: Boolean): SupporterRefreshOutcome {
        refreshCalls++
        return refreshOutcome
    }

    override suspend fun setDebugSupporterOverride(enabled: Boolean) {
        entitlementFlow.value = entitlementFlow.value.copy(
            isSupporter = enabled,
            isDebugOverrideEnabled = enabled
        )
    }

    override fun clearError() {
        clearErrorCalls++
        entitlementFlow.value = entitlementFlow.value.copy(error = null)
    }

    fun emitError(error: SupporterError) {
        entitlementFlow.value = entitlementFlow.value.copy(error = error)
    }
}
