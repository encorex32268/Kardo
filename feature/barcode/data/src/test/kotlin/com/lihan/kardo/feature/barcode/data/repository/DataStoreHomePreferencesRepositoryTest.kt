package com.lihan.kardo.feature.barcode.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertFailsWith

private class FakeHomePreferencesDataStore(
    initial: Preferences = emptyPreferences(),
    private val readFailure: Throwable? = null
) : DataStore<Preferences> {

    private val state = MutableStateFlow(initial)

    override val data: Flow<Preferences> = if (readFailure != null) {
        flow { throw readFailure }
    } else {
        state
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

class DataStoreHomePreferencesRepositoryTest {

    @Test
    fun `default isPreviewNoteDismissed is false when nothing stored`() = runTest {
        val repository = DataStoreHomePreferencesRepository(FakeHomePreferencesDataStore())
        assertThat(repository.observeIsPreviewNoteDismissed().first()).isFalse()
    }

    @Test
    fun `dismissPreviewNote persists true and is idempotent when called twice`() = runTest {
        val repository = DataStoreHomePreferencesRepository(FakeHomePreferencesDataStore())

        repository.dismissPreviewNote()
        assertThat(repository.observeIsPreviewNoteDismissed().first()).isTrue()

        repository.dismissPreviewNote()
        assertThat(repository.observeIsPreviewNoteDismissed().first()).isTrue()
    }

    @Test
    fun `IOException on read falls back to false`() = runTest {
        val repository = DataStoreHomePreferencesRepository(
            FakeHomePreferencesDataStore(readFailure = IOException("Simulated read error"))
        )
        assertThat(repository.observeIsPreviewNoteDismissed().first()).isFalse()
    }

    @Test
    fun `non-IOException on read is rethrown`() = runTest {
        val repository = DataStoreHomePreferencesRepository(
            FakeHomePreferencesDataStore(readFailure = IllegalStateException("Unexpected error"))
        )
        assertFailsWith<IllegalStateException> {
            repository.observeIsPreviewNoteDismissed().first()
        }
    }
}
