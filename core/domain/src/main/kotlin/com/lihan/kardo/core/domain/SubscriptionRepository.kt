package com.lihan.kardo.core.domain

import kotlinx.coroutines.flow.Flow

interface SubscriptionRepository {
    fun observePlan(): Flow<SubscriptionPlan>
}
