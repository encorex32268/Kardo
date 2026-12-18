package com.lihan.kardo.core.domain

import kotlinx.coroutines.flow.Flow

interface ThemePreferencesRepository {
    fun observeThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
    fun observeThemePack(): Flow<AppThemePack>
    suspend fun setThemePack(pack: AppThemePack)
}
