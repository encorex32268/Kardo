package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.WidgetAppearancePreferencesRepository
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeWidgetAppearancePreferencesRepository(
    initial: WidgetBrandPillConfig = WidgetBrandPillConfig()
) : WidgetAppearancePreferencesRepository {

    private val state = MutableStateFlow(initial)

    override fun observeBrandPillConfig(): Flow<WidgetBrandPillConfig> = state

    override suspend fun setShowBrandPill(show: Boolean) {
        state.value = state.value.copy(showBrandPill = show)
    }

    override suspend fun setBrandPillText(text: String) {
        state.value = state.value.copy(customText = WidgetBrandPillConfig.sanitize(text))
    }

    override suspend fun resetToDefault() {
        state.value = WidgetBrandPillConfig()
    }
}
