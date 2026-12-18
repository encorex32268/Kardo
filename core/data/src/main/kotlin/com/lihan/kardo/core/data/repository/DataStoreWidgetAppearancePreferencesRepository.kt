package com.lihan.kardo.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lihan.kardo.core.domain.WidgetAppearancePreferencesRepository
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreWidgetAppearancePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : WidgetAppearancePreferencesRepository {

    private val showBrandPillKey = booleanPreferencesKey("show_brand_pill")
    private val brandPillTextKey = stringPreferencesKey("brand_pill_text")

    override fun observeBrandPillConfig(): Flow<WidgetBrandPillConfig> {
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                WidgetBrandPillConfig(
                    showBrandPill = prefs[showBrandPillKey] ?: true,
                    customText = WidgetBrandPillConfig.sanitize(prefs[brandPillTextKey].orEmpty())
                )
            }
    }

    override suspend fun setShowBrandPill(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[showBrandPillKey] = show
        }
    }

    override suspend fun setBrandPillText(text: String) {
        val sanitized = WidgetBrandPillConfig.sanitize(text)
        dataStore.edit { prefs ->
            prefs[brandPillTextKey] = sanitized
        }
    }

    override suspend fun resetToDefault() {
        dataStore.edit { prefs ->
            prefs[showBrandPillKey] = true
            prefs[brandPillTextKey] = ""
        }
    }
}
