package com.lihan.kardo.core.domain

import kotlinx.coroutines.flow.Flow

interface AppIconRepository {
    fun observeAppIcon(): Flow<AppIcon>
    suspend fun setAppIcon(icon: AppIcon)
    suspend fun resetToDefault()
}
