package com.lihan.kardo.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test

class SubscriptionPlanTest {

    @Test
    fun `FREE plan has limit 5 and checks selection capacity accurately`() {
        val plan = SubscriptionPlan.FREE
        assertThat(plan.maxSelectedBarcodes).isEqualTo(5)

        assertThat(plan.canSelectMore(-1)).isTrue()
        assertThat(plan.canSelectMore(0)).isTrue()
        assertThat(plan.canSelectMore(4)).isTrue()
        assertThat(plan.canSelectMore(5)).isFalse()
        assertThat(plan.canSelectMore(6)).isFalse()

        assertThat(plan.isSelectionLimitReached(4)).isFalse()
        assertThat(plan.isSelectionLimitReached(5)).isTrue()
        assertThat(plan.isSelectionLimitReached(6)).isTrue()
    }

    @Test
    fun `PRO plan has no limit and always allows selecting more`() {
        val plan = SubscriptionPlan.PRO
        assertThat(plan.maxSelectedBarcodes).isNull()

        assertThat(plan.canSelectMore(-1)).isTrue()
        assertThat(plan.canSelectMore(0)).isTrue()
        assertThat(plan.canSelectMore(5)).isTrue()
        assertThat(plan.canSelectMore(100)).isTrue()

        assertThat(plan.isSelectionLimitReached(5)).isFalse()
        assertThat(plan.isSelectionLimitReached(100)).isFalse()
    }
}
