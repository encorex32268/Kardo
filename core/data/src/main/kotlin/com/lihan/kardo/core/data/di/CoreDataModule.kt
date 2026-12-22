package com.lihan.kardo.core.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.lihan.kardo.core.data.billing.GooglePlayBillingGateway
import com.lihan.kardo.core.data.billing.PlayBillingGateway
import com.lihan.kardo.core.data.billing.PlayBillingSupporterRepository
import com.lihan.kardo.core.data.repository.DataStoreThemePreferencesRepository
import com.lihan.kardo.core.data.repository.DataStoreWidgetAppearancePreferencesRepository
import com.lihan.kardo.core.data.repository.LocalSubscriptionRepository
import com.lihan.kardo.core.domain.SubscriptionRepository
import com.lihan.kardo.core.domain.SupporterRepository
import com.lihan.kardo.core.domain.ThemePreferencesRepository
import com.lihan.kardo.core.domain.WidgetAppearancePreferencesRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

private val THEME_PREFS_DATA_STORE = named("theme_prefs_data_store")
private val SUPPORTER_PREFS_DATA_STORE = named("supporter_prefs_data_store")

val coreDataModule = module {
    single<DataStore<Preferences>>(THEME_PREFS_DATA_STORE) {
        PreferenceDataStoreFactory.create(
            produceFile = { androidContext().filesDir.resolve("kardo_theme_prefs.preferences_pb") }
        )
    }
    single<DataStore<Preferences>>(SUPPORTER_PREFS_DATA_STORE) {
        PreferenceDataStoreFactory.create(
            produceFile = { androidContext().filesDir.resolve("kardo_supporter_prefs.preferences_pb") }
        )
    }
    single<ThemePreferencesRepository> {
        DataStoreThemePreferencesRepository(get(THEME_PREFS_DATA_STORE))
    }
    single<WidgetAppearancePreferencesRepository> {
        DataStoreWidgetAppearancePreferencesRepository(get(THEME_PREFS_DATA_STORE))
    }
    single<PlayBillingGateway> {
        GooglePlayBillingGateway(androidContext())
    }
    single {
        PlayBillingSupporterRepository(
            dataStore = get(SUPPORTER_PREFS_DATA_STORE),
            billingGateway = get(),
            themePreferencesRepository = get(),
            widgetAppearancePreferencesRepository = get(),
            appIconRepository = get(),
            appBuildInfo = get()
        )
    } bind SupporterRepository::class
    single<SubscriptionRepository> {
        LocalSubscriptionRepository()
    }
}
