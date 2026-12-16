package com.lihan.kardo.feature.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import kotlin.math.max

/**
 * Zero-argument [ActionCallback] that selects a barcode slot and immediately updates the widget.
 */
class SelectBarcodeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val barcodeId = parameters[KEY_BARCODE_ID] ?: return
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[KardoWidget.KEY_SELECTED_BARCODE_ID] = barcodeId
        }
        KardoWidget().update(context, glanceId)
    }

    companion object {
        val KEY_BARCODE_ID = ActionParameters.Key<String>("barcode_id")
    }
}

/**
 * Zero-argument [ActionCallback] that paginates the bottom slot strip and updates the widget.
 */
class ChangePageAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[KEY_PAGE_DELTA] ?: return
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[KardoWidget.KEY_PAGE_INDEX] ?: 0
            prefs[KardoWidget.KEY_PAGE_INDEX] = max(0, current + delta)
        }
        KardoWidget().update(context, glanceId)
    }

    companion object {
        val KEY_PAGE_DELTA = ActionParameters.Key<Int>("page_delta")
    }
}
