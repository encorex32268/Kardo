package com.lihan.kardo.feature.widget

import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier

internal class NoOpWidgetSyncNotifier : WidgetSyncNotifier {
    override suspend fun notifyWidgetDataChanged() = Unit
}
