package com.lihan.kardo.core.domain

import kotlinx.coroutines.flow.Flow

interface WidgetAppearancePreferencesRepository {
    fun observeBrandPillConfig(): Flow<WidgetBrandPillConfig>
    suspend fun setShowBrandPill(show: Boolean)
    suspend fun setBrandPillText(text: String)
    suspend fun resetToDefault()
}
