package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppIconRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAppIconRepository(
    initialIcon: AppIcon = AppIcon.DEFAULT
) : AppIconRepository {
    private val state = MutableStateFlow(initialIcon)
    var setAppIconCallCount: Int = 0
        private set

    override fun observeAppIcon(): Flow<AppIcon> = state.asStateFlow()

    override suspend fun setAppIcon(icon: AppIcon) {
        setAppIconCallCount++
        state.value = icon
    }

    override suspend fun resetToDefault() {
        setAppIcon(AppIcon.DEFAULT)
    }
}
