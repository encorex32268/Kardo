package com.lihan.kardo.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test

private class FakeWidgetPrefsDataStore(
    initial: Preferences = emptyPreferences(),
    private val throwIoOnRead: Boolean = false
) : DataStore<Preferences> {

    private val state = MutableStateFlow(initial)

    override val data: Flow<Preferences> = if (throwIoOnRead) {
        flow { throw IOException("Simulated read error") }
    } else {
        state
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

class DataStoreWidgetAppearancePreferencesRepositoryTest {

    @Test
    fun `default brand pill config shows pill with empty customText`() = runTest {
        val repository = DataStoreWidgetAppearancePreferencesRepository(FakeWidgetPrefsDataStore())
        val config = repository.observeBrandPillConfig().first()
        assertThat(config.showBrandPill).isTrue()
        assertThat(config.customText).isEqualTo("")
        assertThat(config.resolvedText()).isEqualTo("KARDO")
    }

    @Test
    fun `setShowBrandPill and setBrandPillText persist and sanitize values`() = runTest {
        val repository = DataStoreWidgetAppearancePreferencesRepository(FakeWidgetPrefsDataStore())

        repository.setShowBrandPill(false)
        repository.setBrandPillText("MY\nCARD 123456789012345")

        val config = repository.observeBrandPillConfig().first()
        assertThat(config.showBrandPill).isFalse()
        assertThat(config.customText).isEqualTo("MY CARD 12345678")
        assertThat(config.customText.length).isEqualTo(WidgetBrandPillConfig.MAX_LENGTH)
    }

    @Test
    fun `resetToDefault restores showBrandPill true and empty customText`() = runTest {
        val repository = DataStoreWidgetAppearancePreferencesRepository(
            FakeWidgetPrefsDataStore(
                initial = preferencesOf(
                    booleanPreferencesKey("show_brand_pill") to false,
                    stringPreferencesKey("brand_pill_text") to "CUSTOM"
                )
            )
        )

        repository.resetToDefault()
        val config = repository.observeBrandPillConfig().first()
        assertThat(config.showBrandPill).isTrue()
        assertThat(config.customText).isEqualTo("")
    }

    @Test
    fun `IOException on read falls back to default config`() = runTest {
        val repository = DataStoreWidgetAppearancePreferencesRepository(
            FakeWidgetPrefsDataStore(throwIoOnRead = true)
        )
        val config = repository.observeBrandPillConfig().first()
        assertThat(config).isEqualTo(WidgetBrandPillConfig())
    }
}
