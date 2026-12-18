package com.lihan.kardo.core.data.repository

import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.core.domain.SubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocalSubscriptionRepository : SubscriptionRepository {

    private val planFlow = MutableStateFlow(SubscriptionPlan.FREE)

    override fun observePlan(): Flow<SubscriptionPlan> = planFlow.asStateFlow()
}
