package com.lihan.kardo.feature.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as SingleColorProvider
import com.lihan.kardo.core.designsystem.R as DesignSystemR
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.designsystem.theme.KardoPalette
import com.lihan.kardo.core.designsystem.theme.KardoThemeStyle
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey

@Composable
internal fun KardoWidgetContent(
    context: Context,
    resolved: WidgetResolvedState,
    layoutConfig: WidgetLayoutConfig,
    barcodeBitmap: Bitmap?,
    barcodeModuleCount: Int = 0,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePack: AppThemePack = AppThemePack.CLASSIC,
    brandPillConfig: WidgetBrandPillConfig = WidgetBrandPillConfig()
) {
    val theme = WidgetThemeTokens.resolve(themeMode = themeMode, themePack = themePack)
    val listDeepLinkAction = createListDeepLinkAction(context)
    val barcodeDeepLinkAction = resolved.activeItem?.let { item ->
        createBarcodeDeepLinkAction(context, item.id)
    }

    if (layoutConfig.showBarcodeText) {
        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(theme.containerBorder)
                    .cornerRadius(theme.containerRadius)
                    .padding(theme.containerBorderWidth)
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .background(theme.containerSurface)
                        .cornerRadius(theme.innerContainerRadius)
                        .padding(start = 10.dp, top = 10.dp, end = 12.dp, bottom = 11.dp)
                ) {
                    BarcodeSection(
                        context = context,
                        activeItem = resolved.activeItem,
                        barcodeBitmap = barcodeBitmap,
                        barcodeModuleCount = barcodeModuleCount,
                        barcodeAvailableWidthDp = layoutConfig.barcodeAvailableWidthDp,
                        barcodeHeightDp = layoutConfig.barcodeHeightDp,
                        showBarcodeText = true,
                        brandPillConfig = brandPillConfig,
                        theme = theme,
                        onBarcodeClick = barcodeDeepLinkAction,
                        onEmptyClick = listDeepLinkAction,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    )

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    BottomSlotStrip(
                        context = context,
                        resolved = resolved,
                        layoutConfig = layoutConfig,
                        theme = theme,
                        onEditListClick = listDeepLinkAction
                    )
                }
            }
        }
    } else {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(theme.containerBorder)
                .cornerRadius(theme.containerRadius)
                .padding(theme.containerBorderWidth)
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(theme.containerSurface)
                    .cornerRadius(theme.innerContainerRadius)
                    .padding(start = 10.dp, top = 10.dp, end = 12.dp, bottom = 8.dp)
            ) {
                BarcodeSection(
                    context = context,
                    activeItem = resolved.activeItem,
                    barcodeBitmap = barcodeBitmap,
                    barcodeModuleCount = barcodeModuleCount,
                    barcodeAvailableWidthDp = layoutConfig.barcodeAvailableWidthDp,
                    barcodeHeightDp = layoutConfig.barcodeHeightDp,
                    showBarcodeText = false,
                    brandPillConfig = brandPillConfig,
                    theme = theme,
                    onBarcodeClick = barcodeDeepLinkAction,
                    onEmptyClick = listDeepLinkAction,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                BottomSlotStrip(
                    context = context,
                    resolved = resolved,
                    layoutConfig = layoutConfig,
                    theme = theme,
                    onEditListClick = listDeepLinkAction
                )
            }
        }
    }
}

@Composable
private fun BarcodeSection(
    context: Context,
    activeItem: BarcodeItem?,
    barcodeBitmap: Bitmap?,
    barcodeModuleCount: Int,
    barcodeAvailableWidthDp: Float,
    barcodeHeightDp: Int,
    showBarcodeText: Boolean,
    brandPillConfig: WidgetBrandPillConfig = WidgetBrandPillConfig(),
    theme: WidgetThemeTokens,
    onBarcodeClick: Action?,
    onEmptyClick: Action?,
    modifier: GlanceModifier = GlanceModifier
) {
    val clickAction = if (activeItem != null) onBarcodeClick else onEmptyClick
    val outerModifier = modifier
        .background(SingleColorProvider(KardoPalette.Zinc900))
        .cornerRadius(theme.barcodeBoxRadius)
        .padding(theme.containerBorderWidth)
        .let { base ->
            if (clickAction != null) base.clickable(clickAction) else base
        }
    val innerBaseModifier = (if (showBarcodeText) {
        GlanceModifier.fillMaxWidth().wrapContentHeight()
    } else {
        GlanceModifier.fillMaxSize()
    })
        .background(SingleColorProvider(KardoPalette.White))
        .cornerRadius(theme.innerBarcodeBoxRadius)
        .let { base ->
            if (showBarcodeText) {
                base.padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 10.dp)
            } else {
                base.padding(horizontal = 16.dp, vertical = 6.dp)
            }
        }
    val barcodeDisplayWidthDp = WidgetBitmapUtils.calculateBarcodeDisplayWidthDp(
        availableWidthDp = barcodeAvailableWidthDp,
        moduleCount = barcodeModuleCount
    )

    if (activeItem != null) {
        if (showBarcodeText) {
            Box(modifier = outerModifier) {
                Column(
                    modifier = innerBaseModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (brandPillConfig.showBrandPill) {
                        KardoBrandPill(
                            brandName = brandPillConfig.resolvedText(
                                context.getString(R.string.kardo_widget_brand_name)
                            ),
                            brandPillBg = theme.brandPillBg,
                            fontFamily = theme.titleFontFamily
                        )
                        Spacer(modifier = GlanceModifier.height(8.dp))
                    }
                    if (barcodeBitmap != null) {
                        Image(
                            provider = ImageProvider(barcodeBitmap),
                            contentDescription = context.getString(
                                R.string.kardo_widget_barcode_content_description,
                                activeItem.title
                            ),
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier
                                .width(barcodeDisplayWidthDp.dp)
                                .height(barcodeHeightDp.dp)
                        )
                    } else {
                        Spacer(modifier = GlanceModifier.height(barcodeHeightDp.dp))
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    Row(
                        modifier = GlanceModifier.width(barcodeDisplayWidthDp.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeItem.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = SingleColorProvider(KardoPalette.Zinc900),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = theme.titleFontFamily
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = activeItem.code,
                            maxLines = 1,
                            style = TextStyle(
                                color = SingleColorProvider(KardoPalette.Zinc900),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = theme.codeFontFamily
                            )
                        )
                    }
                }
            }
        } else {
            Box(modifier = outerModifier) {
                Box(
                    modifier = innerBaseModifier,
                    contentAlignment = Alignment.Center
                ) {
                    if (barcodeBitmap != null) {
                        Image(
                            provider = ImageProvider(barcodeBitmap),
                            contentDescription = context.getString(
                                R.string.kardo_widget_barcode_content_description,
                                activeItem.title
                            ),
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier
                                .width(barcodeDisplayWidthDp.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    } else {
        Box(modifier = outerModifier) {
            Box(
                modifier = if (showBarcodeText) innerBaseModifier.height(84.dp) else innerBaseModifier,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.kardo_widget_empty_hint),
                    style = TextStyle(
                        color = SingleColorProvider(KardoPalette.Zinc900),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = theme.titleFontFamily,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

@Composable
private fun KardoBrandPill(
    brandName: String,
    brandPillBg: SingleColorProvider,
    fontFamily: FontFamily
) {
    Box(
        modifier = GlanceModifier
            .background(SingleColorProvider(KardoPalette.Zinc900))
            .cornerRadius(999.dp)
            .padding(1.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .background(brandPillBg)
                .cornerRadius(999.dp)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = brandName,
                maxLines = 1,
                style = TextStyle(
                    color = SingleColorProvider(KardoPalette.Zinc900),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            )
        }
    }
}

@Composable
private fun BottomSlotStrip(
    context: Context,
    resolved: WidgetResolvedState,
    layoutConfig: WidgetLayoutConfig,
    theme: WidgetThemeTokens,
    onEditListClick: Action
) {
    val slotSize = layoutConfig.slotSizeDp.dp
    val paginationWidth = layoutConfig.paginationWidthDp.dp
    val slotGap = layoutConfig.slotGapDp.dp
    val paginationGap = layoutConfig.paginationGapDp.dp
    val dividerGap = layoutConfig.dividerGapDp.dp
    val dividerHeight = if (layoutConfig.isCompactSlot) 20.dp else 24.dp
    val cornerRadius = if (layoutConfig.isCompactSlot) theme.compactSlotRadius else theme.regularSlotRadius
    val innerCornerRadius = (cornerRadius - 2.dp).coerceAtLeast(2.dp)
    val iconSize = if (layoutConfig.isCompactSlot) 18.dp else 20.dp

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val pinnedCarrier = resolved.pinnedCarrier
        if (pinnedCarrier != null) {
            SlotItem(
                item = pinnedCarrier,
                isSelected = pinnedCarrier.id == resolved.activeItem?.id,
                slotSize = slotSize,
                cornerRadius = cornerRadius,
                innerCornerRadius = innerCornerRadius,
                iconSize = iconSize,
                theme = theme,
                onClick = actionRunCallback<SelectBarcodeAction>(
                    actionParametersOf(
                        SelectBarcodeAction.KEY_BARCODE_ID to pinnedCarrier.id
                    )
                )
            )
            if (resolved.visibleItems.isNotEmpty()) {
                ZoneDivider(
                    gapDp = dividerGap,
                    heightDp = dividerHeight,
                    dividerColor = theme.divider
                )
            }
        }

        Row(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            resolved.visibleItems.forEachIndexed { index, item ->
                val isSelected = item.id == resolved.activeItem?.id
                val selectAction = actionRunCallback<SelectBarcodeAction>(
                    actionParametersOf(
                        SelectBarcodeAction.KEY_BARCODE_ID to item.id
                    )
                )
                Box(
                    modifier = if (index < resolved.visibleItems.lastIndex) {
                        GlanceModifier.padding(end = slotGap)
                    } else {
                        GlanceModifier
                    }
                ) {
                    SlotItem(
                        item = item,
                        isSelected = isSelected,
                        slotSize = slotSize,
                        cornerRadius = cornerRadius,
                        innerCornerRadius = innerCornerRadius,
                        iconSize = iconSize,
                        theme = theme,
                        onClick = selectAction
                    )
                }
            }

            if (resolved.activeItem == null) {
                AddSlotButton(
                    contentDescription = context.getString(R.string.kardo_widget_add_content_description),
                    slotSize = slotSize,
                    cornerRadius = cornerRadius,
                    innerCornerRadius = innerCornerRadius,
                    iconSize = iconSize,
                    theme = theme,
                    onClick = onEditListClick
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            if (resolved.totalPages > 1) {
                val nextTargetPage = (resolved.currentPage + 1) % resolved.totalPages
                Box(modifier = GlanceModifier.padding(start = paginationGap)) {
                    CyclicPaginationButton(
                        contentDescription = context.getString(R.string.kardo_widget_next_page_content_description),
                        widthDp = paginationWidth,
                        heightDp = slotSize,
                        cornerRadius = cornerRadius,
                        innerCornerRadius = innerCornerRadius,
                        currentPage = resolved.currentPage,
                        totalPages = resolved.totalPages,
                        isCompact = layoutConfig.isCompactSlot,
                        theme = theme,
                        onClick = actionParametersOf(
                            ChangePageAction.KEY_TARGET_PAGE to nextTargetPage
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneDivider(
    gapDp: Dp,
    heightDp: Dp,
    dividerColor: SingleColorProvider
) {
    Box(
        modifier = GlanceModifier.padding(horizontal = gapDp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .width(1.dp)
                .height(heightDp)
                .background(dividerColor)
        ) {}
    }
}

@Composable
private fun SlotItem(
    item: BarcodeItem,
    isSelected: Boolean,
    slotSize: Dp,
    cornerRadius: Dp,
    innerCornerRadius: Dp,
    iconSize: Dp,
    theme: WidgetThemeTokens,
    onClick: Action
) {
    val iconRes = item.icon.toDrawableRes()
    val toneColor = item.tone.toColor()

    if (isSelected) {
        Box(
            modifier = GlanceModifier
                .size(slotSize)
                .background(theme.containerBorder)
                .cornerRadius(cornerRadius)
                .padding(2.dp)
                .clickable(onClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(SingleColorProvider(toneColor))
                    .cornerRadius(innerCornerRadius),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = item.title,
                    colorFilter = ColorFilter.tint(SingleColorProvider(KardoPalette.Zinc900)),
                    modifier = GlanceModifier.size(iconSize)
                )
            }
        }
    } else {
        Box(
            modifier = GlanceModifier
                .size(slotSize)
                .background(theme.containerBorder)
                .cornerRadius(cornerRadius)
                .padding(1.5.dp)
                .clickable(onClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(theme.slotSurface)
                    .cornerRadius(innerCornerRadius),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = item.title,
                    colorFilter = ColorFilter.tint(theme.slotIcon),
                    modifier = GlanceModifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
private fun AddSlotButton(
    contentDescription: String,
    slotSize: Dp,
    cornerRadius: Dp,
    innerCornerRadius: Dp,
    iconSize: Dp,
    theme: WidgetThemeTokens,
    onClick: Action?
) {
    val modifier = GlanceModifier
        .size(slotSize)
        .background(theme.containerBorder)
        .cornerRadius(cornerRadius)
        .padding(1.5.dp)
        .let { base -> if (onClick != null) base.clickable(onClick) else base }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(theme.slotSurface)
                .cornerRadius(innerCornerRadius),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(DesignSystemR.drawable.ic_add),
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(theme.slotIcon),
                modifier = GlanceModifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun CyclicPaginationButton(
    contentDescription: String,
    widthDp: Dp,
    heightDp: Dp,
    cornerRadius: Dp,
    innerCornerRadius: Dp,
    currentPage: Int,
    totalPages: Int,
    isCompact: Boolean,
    theme: WidgetThemeTokens,
    onClick: androidx.glance.action.ActionParameters
) {
    Box(
        modifier = GlanceModifier
            .width(widthDp)
            .height(heightDp)
            .background(theme.containerBorder)
            .cornerRadius(cornerRadius)
            .padding(1.5.dp)
            .clickable(actionRunCallback<ChangePageAction>(onClick)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(theme.slotSurface)
                .cornerRadius(innerCornerRadius),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron_right),
                    contentDescription = contentDescription,
                    colorFilter = ColorFilter.tint(theme.slotIcon),
                    modifier = GlanceModifier.size(if (isCompact) 14.dp else 16.dp)
                )
                Text(
                    text = "${currentPage + 1}/$totalPages",
                    maxLines = 1,
                    style = TextStyle(
                        color = theme.secondaryText,
                        fontSize = if (isCompact) 8.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = theme.titleFontFamily
                    )
                )
            }
        }
    }
}

private data class WidgetThemeTokens(
    val containerSurface: SingleColorProvider,
    val containerBorder: SingleColorProvider,
    val slotSurface: SingleColorProvider,
    val slotIcon: SingleColorProvider,
    val secondaryText: SingleColorProvider,
    val divider: SingleColorProvider,
    val brandPillBg: SingleColorProvider,
    val titleFontFamily: FontFamily,
    val codeFontFamily: FontFamily,
    val containerRadius: Dp,
    val innerContainerRadius: Dp,
    val barcodeBoxRadius: Dp,
    val innerBarcodeBoxRadius: Dp,
    val containerBorderWidth: Dp,
    val compactSlotRadius: Dp,
    val regularSlotRadius: Dp
) {
    companion object {
        fun resolve(themeMode: ThemeMode, themePack: AppThemePack): WidgetThemeTokens {
            val style = themePack.toThemeStyle()
            val day = style.colorsFor(darkTheme = false)
            val night = style.colorsFor(darkTheme = true)
            val containerBorderWidth = 2.dp
            val containerRadius = 22.dp
            val barcodeBoxRadius = 16.dp
            val compactSlotRadius = 11.dp
            val regularSlotRadius = 14.dp
            val titleFontFamily = when (style) {
                KardoThemeStyle.Classic,
                KardoThemeStyle.CyberPop,
                KardoThemeStyle.BerrySoda -> FontFamily.SansSerif
                KardoThemeStyle.RetroReceipt, KardoThemeStyle.PocketConsole -> FontFamily.Monospace
                KardoThemeStyle.MatchaPaper -> FontFamily.Serif
            }
            val codeFontFamily = when (style) {
                KardoThemeStyle.MatchaPaper -> FontFamily.Serif
                KardoThemeStyle.Classic,
                KardoThemeStyle.RetroReceipt,
                KardoThemeStyle.PocketConsole,
                KardoThemeStyle.CyberPop,
                KardoThemeStyle.BerrySoda -> FontFamily.Monospace
            }

            return WidgetThemeTokens(
                containerSurface = resolveColor(themeMode, day.surfaceCanvas, night.surfaceCanvas),
                containerBorder = resolveColor(themeMode, day.border, night.border),
                slotSurface = resolveColor(themeMode, day.surfaceElevated, night.surfaceElevated),
                slotIcon = resolveColor(themeMode, day.textPrimary, night.textPrimary),
                secondaryText = resolveColor(themeMode, day.textSecondary, night.textSecondary),
                divider = resolveColor(themeMode, day.textMuted, night.textMuted),
                brandPillBg = SingleColorProvider(day.accentPrimary),
                titleFontFamily = titleFontFamily,
                codeFontFamily = codeFontFamily,
                containerRadius = containerRadius,
                innerContainerRadius = (containerRadius - containerBorderWidth).coerceAtLeast(4.dp),
                barcodeBoxRadius = barcodeBoxRadius,
                innerBarcodeBoxRadius = (barcodeBoxRadius - containerBorderWidth).coerceAtLeast(2.dp),
                containerBorderWidth = containerBorderWidth,
                compactSlotRadius = compactSlotRadius,
                regularSlotRadius = regularSlotRadius
            )
        }

        private fun resolveColor(
            themeMode: ThemeMode,
            day: Color,
            night: Color
        ): SingleColorProvider {
            return when (themeMode) {
                ThemeMode.SYSTEM -> ColorProvider(day = day, night = night)
                ThemeMode.LIGHT -> SingleColorProvider(day)
                ThemeMode.DARK -> SingleColorProvider(night)
            }
        }

        private fun AppThemePack.toThemeStyle(): KardoThemeStyle {
            return when (this) {
                AppThemePack.CLASSIC -> KardoThemeStyle.Classic
                AppThemePack.RETRO_RECEIPT -> KardoThemeStyle.RetroReceipt
                AppThemePack.POCKET_CONSOLE -> KardoThemeStyle.PocketConsole
                AppThemePack.MATCHA_PAPER -> KardoThemeStyle.MatchaPaper
                AppThemePack.CYBER_POP -> KardoThemeStyle.CyberPop
                AppThemePack.BERRY_SODA -> KardoThemeStyle.BerrySoda
            }
        }
    }
}

private fun createBarcodeDeepLinkAction(context: Context, barcodeId: String): Action {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("kardo://barcode/${Uri.encode(barcodeId)}?boostBrightness=true")
    )
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    return actionStartActivity(intent)
}

private fun createListDeepLinkAction(context: Context): Action {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("kardo://list")
    )
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    return actionStartActivity(intent)
}

@DrawableRes
private fun BarcodeIconKey.toDrawableRes(): Int {
    return when (this) {
        BarcodeIconKey.INVOICE -> KardoCardIcon.Invoice.drawableRes
        BarcodeIconKey.SEVEN_ELEVEN -> KardoCardIcon.SevenEleven.drawableRes
        BarcodeIconKey.FAMILY_MART -> KardoCardIcon.FamilyMart.drawableRes
        BarcodeIconKey.PX_MART -> KardoCardIcon.PxMart.drawableRes
        BarcodeIconKey.COFFEE -> KardoCardIcon.Coffee.drawableRes
        BarcodeIconKey.FUEL -> KardoCardIcon.Fuel.drawableRes
        BarcodeIconKey.SHOPPING_BAG -> KardoCardIcon.ShoppingBag.drawableRes
        BarcodeIconKey.SUPERMARKET -> KardoCardIcon.Supermarket.drawableRes
        BarcodeIconKey.STORE -> KardoCardIcon.Store.drawableRes
        BarcodeIconKey.TAG -> KardoCardIcon.Tag.drawableRes
        BarcodeIconKey.UTENSILS -> KardoCardIcon.Utensils.drawableRes
        BarcodeIconKey.CUP_SODA -> KardoCardIcon.CupSoda.drawableRes
        BarcodeIconKey.CAKE -> KardoCardIcon.Cake.drawableRes
        BarcodeIconKey.CAR -> KardoCardIcon.Car.drawableRes
        BarcodeIconKey.TRAIN -> KardoCardIcon.Train.drawableRes
        BarcodeIconKey.BIKE -> KardoCardIcon.Bike.drawableRes
        BarcodeIconKey.PILL -> KardoCardIcon.Pill.drawableRes
        BarcodeIconKey.HEART -> KardoCardIcon.Heart.drawableRes
        BarcodeIconKey.DUMBBELL -> KardoCardIcon.Dumbbell.drawableRes
        BarcodeIconKey.PAW_PRINT -> KardoCardIcon.PawPrint.drawableRes
        BarcodeIconKey.FILM -> KardoCardIcon.Film.drawableRes
        BarcodeIconKey.BOOK_OPEN -> KardoCardIcon.BookOpen.drawableRes
        BarcodeIconKey.GAMEPAD -> KardoCardIcon.Gamepad.drawableRes
        BarcodeIconKey.GIFT -> KardoCardIcon.Gift.drawableRes
    }
}

private fun BarcodeToneKey.toColor(): Color {
    return when (this) {
        BarcodeToneKey.YELLOW -> KardoCardTone.Yellow.color
        BarcodeToneKey.PEACH -> KardoCardTone.Peach.color
        BarcodeToneKey.CORAL -> KardoCardTone.Coral.color
        BarcodeToneKey.PINK -> KardoCardTone.Pink.color
        BarcodeToneKey.LILAC -> KardoCardTone.Lilac.color
        BarcodeToneKey.SKY -> KardoCardTone.Sky.color
        BarcodeToneKey.AQUA -> KardoCardTone.Aqua.color
        BarcodeToneKey.MINT -> KardoCardTone.Mint.color
        BarcodeToneKey.LIME -> KardoCardTone.Lime.color
        BarcodeToneKey.CLOUD -> KardoCardTone.Cloud.color
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@MediumWidgetPreview
@Composable
private fun KardoWidgetEmptyPreview() {
    val context = LocalContext.current
    KardoWidgetContent(
        context = context,
        resolved = WidgetResolvedState(
            activeItem = null,
            pinnedCarrier = null,
            visibleItems = emptyList(),
            currentPage = 0,
            totalPages = 0,
            hasPrevPage = false,
            hasNextPage = false
        ),
        layoutConfig = WidgetLayoutConfig.fromSize(widthDp = 360f, heightDp = 224f),
        barcodeBitmap = null
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@MediumWidgetPreview
@LargeWidgetPreview
@Composable
private fun KardoWidgetPopulatedPreview() {
    val context = LocalContext.current
    val sampleItems = listOf(
        BarcodeItem(
            id = "1",
            title = "手機條碼",
            code = "/7K9P2M8",
            icon = BarcodeIconKey.INVOICE,
            tone = BarcodeToneKey.CORAL,
            isSelectedForWidget = true,
            createdAtEpochMillis = 1000L
        ),
        BarcodeItem(
            id = "2",
            title = "7-ELEVEN",
            code = "OP98210473",
            icon = BarcodeIconKey.SEVEN_ELEVEN,
            tone = BarcodeToneKey.YELLOW,
            isSelectedForWidget = true,
            createdAtEpochMillis = 2000L
        ),
        BarcodeItem(
            id = "3",
            title = "全家",
            code = "FM20485910",
            icon = BarcodeIconKey.FAMILY_MART,
            tone = BarcodeToneKey.MINT,
            isSelectedForWidget = true,
            createdAtEpochMillis = 3000L
        )
    )
    val previewBitmap = Bitmap.createBitmap(120, 32, Bitmap.Config.RGB_565).apply {
        eraseColor(AndroidColor.WHITE)
    }
    KardoWidgetContent(
        context = context,
        resolved = WidgetStateResolver.resolve(
            items = sampleItems,
            savedSelectedId = "1",
            savedPageIndex = 0,
            maxVisibleSlots = 4
        ),
        layoutConfig = WidgetLayoutConfig.fromSize(
            widthDp = 360f,
            heightDp = 224f,
            hasPinnedCarrier = true
        ),
        barcodeBitmap = previewBitmap,
        barcodeModuleCount = 129
    )
}
