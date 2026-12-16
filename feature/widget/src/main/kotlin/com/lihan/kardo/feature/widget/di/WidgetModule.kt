package com.lihan.kardo.feature.widget.di

import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier
import com.lihan.kardo.feature.widget.NoOpWidgetSyncNotifier
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val widgetModule = module {
    singleOf(::NoOpWidgetSyncNotifier) bind WidgetSyncNotifier::class
}
