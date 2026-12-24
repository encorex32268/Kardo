package com.lihan.kardo.core.data.repository

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.lihan.kardo.core.domain.SubscriptionPlan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class LocalSubscriptionRepositoryTest {

    @Test
    fun `observePlan emits FREE by default`() = runTest {
        val repository = LocalSubscriptionRepository()
        assertThat(repository.observePlan().first()).isEqualTo(SubscriptionPlan.FREE)
    }
}
