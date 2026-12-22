package com.lihan.kardo.di

import com.lihan.kardo.BuildConfig
import com.lihan.kardo.core.data.billing.PlayBillingSupporterRepository
import com.lihan.kardo.core.domain.AppBuildInfo
import com.lihan.kardo.core.domain.AppIconRepository
import com.lihan.kardo.core.presentation.SupporterPurchaseLauncher
import com.lihan.kardo.icon.AndroidAppIconRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single {
        AppBuildInfo(
            versionName = BuildConfig.VERSION_NAME,
            isDebug = BuildConfig.DEBUG
        )
    }
    single<AppIconRepository> {
        AndroidAppIconRepository(androidContext())
    }
    single<SupporterPurchaseLauncher> {
        SupporterPurchaseLauncher { activity ->
            get<PlayBillingSupporterRepository>().launchPurchase(activity)
        }
    }
}
