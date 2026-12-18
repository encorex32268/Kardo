package com.lihan.kardo.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.domain.ThemePreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : ThemePreferencesRepository {

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val themePackKey = stringPreferencesKey("theme_pack")

    override fun observeThemeMode(): Flow<ThemeMode> {
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs -> ThemeMode.fromStorageValue(prefs[themeModeKey]) }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    override fun observeThemePack(): Flow<AppThemePack> {
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs -> AppThemePack.fromStorageValue(prefs[themePackKey]) }
    }

    override suspend fun setThemePack(pack: AppThemePack) {
        dataStore.edit { prefs ->
            prefs[themePackKey] = pack.name
        }
    }
}
