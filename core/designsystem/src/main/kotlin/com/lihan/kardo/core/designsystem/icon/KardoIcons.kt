package com.lihan.kardo.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import com.lihan.kardo.core.designsystem.R

/**
 * Centralized icon accessor for the Kardo design system.
 */
object KardoIcons {
    val Add: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_add)

    val Check: Painter
        @Composable get() = painterResource(R.drawable.ic_check)

    val Delete: Painter
        @Composable get() = painterResource(R.drawable.ic_delete)

    val ArrowBack: Painter
        @Composable get() = painterResource(R.drawable.ic_arrow_back)

    val Edit: Painter
        @Composable get() = painterResource(R.drawable.ic_edit)

    val Close: Painter
        @Composable get() = painterResource(R.drawable.ic_close)

    val Sync: Painter
        @Composable get() = painterResource(R.drawable.ic_sync)

    val Invoice: Painter
        @Composable get() = painterResource(R.drawable.ic_card_invoice)

    val SevenEleven: Painter
        @Composable get() = painterResource(R.drawable.ic_card_seven_eleven)

    val FamilyMart: Painter
        @Composable get() = painterResource(R.drawable.ic_card_family_mart)

    val PxMart: Painter
        @Composable get() = painterResource(R.drawable.ic_card_px_mart)

    val Coffee: Painter
        @Composable get() = painterResource(R.drawable.ic_card_coffee)

    val Fuel: Painter
        @Composable get() = painterResource(R.drawable.ic_card_fuel)
}

/**
 * Built-in monochrome card icon shapes, decoupled from [com.lihan.kardo.core.designsystem.theme.KardoCardTone].
 */
enum class KardoCardIcon(
    @param:DrawableRes val drawableRes: Int,
    @param:StringRes val labelRes: Int
) {
    Invoice(
        drawableRes = R.drawable.ic_card_invoice,
        labelRes = R.string.card_icon_invoice
    ),
    SevenEleven(
        drawableRes = R.drawable.ic_card_seven_eleven,
        labelRes = R.string.card_icon_seven_eleven
    ),
    FamilyMart(
        drawableRes = R.drawable.ic_card_family_mart,
        labelRes = R.string.card_icon_family_mart
    ),
    PxMart(
        drawableRes = R.drawable.ic_card_px_mart,
        labelRes = R.string.card_icon_px_mart
    ),
    Coffee(
        drawableRes = R.drawable.ic_card_coffee,
        labelRes = R.string.card_icon_coffee
    ),
    Fuel(
        drawableRes = R.drawable.ic_card_fuel,
        labelRes = R.string.card_icon_fuel
    )
}
