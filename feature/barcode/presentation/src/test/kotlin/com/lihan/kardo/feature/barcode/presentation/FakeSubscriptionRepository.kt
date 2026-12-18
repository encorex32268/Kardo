package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.core.domain.SubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSubscriptionRepository(
    initialPlan: SubscriptionPlan = SubscriptionPlan.FREE
) : SubscriptionRepository {
    private val planFlow = MutableStateFlow(initialPlan)

    override fun observePlan(): Flow<SubscriptionPlan> = planFlow.asStateFlow()

    fun setPlan(plan: SubscriptionPlan) {
        planFlow.value = plan
    }
}
