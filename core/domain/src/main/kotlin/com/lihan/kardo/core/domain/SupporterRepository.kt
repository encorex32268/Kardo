package com.lihan.kardo.core.domain

import kotlinx.coroutines.flow.Flow

interface SupporterRepository {
    fun observeEntitlement(): Flow<SupporterEntitlement>
    suspend fun refreshEntitlement(isUserInitiated: Boolean): SupporterRefreshOutcome
    suspend fun setDebugSupporterOverride(enabled: Boolean)
    fun clearError()
}
