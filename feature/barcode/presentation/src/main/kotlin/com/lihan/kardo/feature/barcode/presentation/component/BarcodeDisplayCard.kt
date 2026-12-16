package com.lihan.kardo.feature.barcode.presentation.component

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lihan.kardo.core.designsystem.component.KardoCard
import com.lihan.kardo.core.designsystem.component.KardoCardVariant
import com.lihan.kardo.core.designsystem.theme.KardoTheme

/**
 * Renders 1D barcode modules on a scan-first pure white surface using dark ink bars.
 */
@Composable
fun BarcodeCanvas(
    modules: BooleanArray,
    modifier: Modifier = Modifier,
    barHeight: Dp = 64.dp
) {
    val barColor = KardoTheme.colors.textBarcode
    val backgroundColor = KardoTheme.colors.surfaceBarcode

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
    ) {
        drawRect(color = backgroundColor)
        if (modules.isEmpty()) return@Canvas

        val moduleWidth = size.width / modules.size.toFloat()
        var index = 0
        while (index < modules.size) {
            if (modules[index]) {
                val start = index
                while (index < modules.size && modules[index]) {
                    index++
                }
                val runLength = index - start
                drawRect(
                    color = barColor,
                    topLeft = Offset(x = start * moduleWidth, y = 0f),
                    size = Size(width = runLength * moduleWidth + 0.5f, height = size.height)
                )
            } else {
                index++
            }
        }
    }
}

/**
 * Scan-first barcode card with 1D barcode bars on top, title at bottom-left,
 * and barcode string at bottom-right. Never displays a carrier/member category tag.
 */
@Composable
fun BarcodeDisplayCard(
    title: String,
    code: String,
    modules: BooleanArray,
    modifier: Modifier = Modifier,
    barcodeHeight: Dp = 64.dp,
    onClick: (() -> Unit)? = null
) {
    val colors = KardoTheme.colors
    val typography = KardoTheme.typography
    val spacing = KardoTheme.spacing

    KardoCard(
        variant = KardoCardVariant.BarcodeBox,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        BarcodeCanvas(
            modules = modules,
            barHeight = barcodeHeight
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = typography.cardLabel,
                color = colors.textBarcode,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = spacing.md)
            )
            Text(
                text = code,
                style = typography.monoTop,
                color = colors.textBarcode,
                maxLines = 1
            )
        }
    }
}

private val SampleBarcodeModules = booleanArrayOf(
    true, false, true, true, false, false, true, false, true, true, true, false,
    true, false, false, true, true, false, true, false, true, true, false, true,
    false, false, true, true, false, true, false, true, true, false, false, true,
    true, false, true, false, true, true, false, false, true, false, true, true
)

@Preview(name = "BarcodeDisplayCard Light", showBackground = true)
@Composable
private fun BarcodeDisplayCardLightPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfacePage) {
            Column(modifier = Modifier.padding(12.dp)) {
                BarcodeDisplayCard(
                    title = "手機條碼",
                    code = "/7K9P2M8",
                    modules = SampleBarcodeModules
                )
            }
        }
    }
}

@Preview(name = "BarcodeDisplayCard Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun BarcodeDisplayCardDarkPreview() {
    KardoTheme(darkTheme = true) {
        Surface(color = KardoTheme.colors.surfacePage) {
            Column(modifier = Modifier.padding(12.dp)) {
                BarcodeDisplayCard(
                    title = "7-ELEVEN 會員",
                    code = "OP98210473",
                    modules = SampleBarcodeModules
                )
            }
        }
    }
}

@Preview(name = "BarcodeDisplayCard Enlarged Light", showBackground = true)
@Composable
private fun BarcodeDisplayCardEnlargedPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfacePage) {
            Column(modifier = Modifier.padding(12.dp)) {
                BarcodeDisplayCard(
                    title = "手機條碼",
                    code = "/7K9P2M8",
                    modules = SampleBarcodeModules,
                    barcodeHeight = 120.dp,
                    onClick = {}
                )
            }
        }
    }
}
