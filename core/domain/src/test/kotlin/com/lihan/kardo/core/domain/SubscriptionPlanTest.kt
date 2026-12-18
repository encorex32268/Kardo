package com.lihan.kardo.core.domain

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test

class SubscriptionPlanTest {

    @Test
    fun `FREE plan has no selection limit and allows unlimited barcodes`() {
        val plan = SubscriptionPlan.FREE
        assertThat(plan.maxSelectedBarcodes).isNull()

        assertThat(plan.canSelectMore(-1)).isTrue()
        assertThat(plan.canSelectMore(0)).isTrue()
        assertThat(plan.canSelectMore(5)).isTrue()
        assertThat(plan.canSelectMore(100)).isTrue()

        assertThat(plan.isSelectionLimitReached(5)).isFalse()
        assertThat(plan.isSelectionLimitReached(100)).isFalse()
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
