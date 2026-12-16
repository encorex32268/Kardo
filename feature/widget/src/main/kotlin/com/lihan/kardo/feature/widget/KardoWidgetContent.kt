package com.lihan.kardo.feature.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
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
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey

@Composable
internal fun KardoWidgetContent(
    context: Context,
    resolved: WidgetResolvedState,
    layoutConfig: WidgetLayoutConfig,
    barcodeBitmap: Bitmap?
) {
    val listDeepLinkAction = createListDeepLinkAction(context)
    val barcodeDeepLinkAction = resolved.activeItem?.let { item ->
        createBarcodeDeepLinkAction(context, item.id)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.bg_kardo_widget_container))
            .padding(start = 10.dp, top = 10.dp, end = 12.dp, bottom = 12.dp)
    ) {
        BarcodeSection(
            context = context,
            activeItem = resolved.activeItem,
            barcodeBitmap = barcodeBitmap,
            showBarcodeText = layoutConfig.showBarcodeText,
            onBarcodeClick = barcodeDeepLinkAction,
            onEmptyClick = listDeepLinkAction,
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        BottomSlotStrip(
            context = context,
            resolved = resolved,
            layoutConfig = layoutConfig,
            onEditListClick = listDeepLinkAction
        )
    }
}

@Composable
private fun BarcodeSection(
    context: Context,
    activeItem: BarcodeItem?,
    barcodeBitmap: Bitmap?,
    showBarcodeText: Boolean,
    onBarcodeClick: Action?,
    onEmptyClick: Action?,
    modifier: GlanceModifier = GlanceModifier
) {
    val clickAction = if (activeItem != null) onBarcodeClick else onEmptyClick
    val boxModifier = modifier
        .background(ImageProvider(R.drawable.bg_kardo_widget_barcode_box))
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .let { base ->
            if (clickAction != null) base.clickable(clickAction) else base
        }

    Column(modifier = boxModifier) {
        if (activeItem != null) {
            if (barcodeBitmap != null) {
                Image(
                    provider = ImageProvider(barcodeBitmap),
                    contentDescription = context.getString(
                        R.string.kardo_widget_barcode_content_description,
                        activeItem.title
                    ),
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                )
            } else {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }

            if (showBarcodeText) {
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeItem.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = SingleColorProvider(KardoPalette.Zinc900),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = activeItem.code,
                        maxLines = 1,
                        style = TextStyle(
                            color = SingleColorProvider(KardoPalette.Zinc900),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }
        } else {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.kardo_widget_empty_hint),
                    style = TextStyle(
                        color = SingleColorProvider(KardoPalette.Zinc900),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

@Composable
private fun BottomSlotStrip(
    context: Context,
    resolved: WidgetResolvedState,
    layoutConfig: WidgetLayoutConfig,
    onEditListClick: Action
) {
    val slotSize = layoutConfig.slotSizeDp.dp
    val cornerRadius = if (layoutConfig.isCompactSlot) 11.dp else 14.dp
    val innerCornerRadius = if (layoutConfig.isCompactSlot) 9.dp else 12.dp
    val iconSize = if (layoutConfig.isCompactSlot) 18.dp else 20.dp

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (resolved.hasPrevPage) {
            PaginationButton(
                iconRes = R.drawable.ic_widget_chevron_left,
                contentDescription = context.getString(R.string.kardo_widget_prev_page_content_description),
                sizeDp = slotSize,
                onClick = actionParametersOf(
                    ChangePageAction.KEY_PAGE_DELTA to -1
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
        }

        resolved.visibleItems.forEachIndexed { index, item ->
            if (index > 0) {
                Spacer(modifier = GlanceModifier.width(8.dp))
            }
            val isSelected = item.id == resolved.activeItem?.id
            val selectAction = actionRunCallback<SelectBarcodeAction>(
                actionParametersOf(
                    SelectBarcodeAction.KEY_BARCODE_ID to item.id
                )
            )
            SlotItem(
                item = item,
                isSelected = isSelected,
                slotSize = slotSize,
                cornerRadius = cornerRadius,
                innerCornerRadius = innerCornerRadius,
                iconSize = iconSize,
                onClick = selectAction
            )
        }

        if (resolved.activeItem == null) {
            AddSlotButton(
                contentDescription = context.getString(R.string.kardo_widget_add_content_description),
                slotSize = slotSize,
                iconSize = iconSize,
                onClick = onEditListClick
            )
        }

        if (resolved.hasNextPage) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            PaginationButton(
                iconRes = R.drawable.ic_widget_chevron_right,
                contentDescription = context.getString(R.string.kardo_widget_next_page_content_description),
                sizeDp = slotSize,
                onClick = actionParametersOf(
                    ChangePageAction.KEY_PAGE_DELTA to 1
                )
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Spacer(modifier = GlanceModifier.width(8.dp))

        EditSlotButton(
            contentDescription = context.getString(R.string.kardo_widget_edit_content_description),
            slotSize = slotSize,
            iconSize = iconSize,
            onClick = onEditListClick
        )
    }
}

@Composable
private fun SlotItem(
    item: BarcodeItem,
    isSelected: Boolean,
    slotSize: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    innerCornerRadius: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: Action
) {
    val iconRes = item.icon.toDrawableRes()
    val toneColor = item.tone.toColor()

    if (isSelected) {
        Box(
            modifier = GlanceModifier
                .size(slotSize)
                .background(
                    ColorProvider(
                        day = KardoPalette.Zinc900,
                        night = KardoPalette.DarkTextPrimary
                    )
                )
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
                .background(ImageProvider(R.drawable.bg_kardo_widget_slot_unselected))
                .clickable(onClick),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = item.title,
                colorFilter = ColorFilter.tint(
                    ColorProvider(
                        day = KardoPalette.Zinc900,
                        night = KardoPalette.DarkTextPrimary
                    )
                ),
                modifier = GlanceModifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun AddSlotButton(
    contentDescription: String,
    slotSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: Action?
) {
    val modifier = GlanceModifier
        .size(slotSize)
        .background(ImageProvider(R.drawable.bg_kardo_widget_slot_add))
        .let { base -> if (onClick != null) base.clickable(onClick) else base }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(DesignSystemR.drawable.ic_add),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(
                ColorProvider(
                    day = KardoPalette.Zinc900,
                    night = KardoPalette.DarkTextPrimary
                )
            ),
            modifier = GlanceModifier.size(iconSize)
        )
    }
}

@Composable
private fun PaginationButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    sizeDp: androidx.compose.ui.unit.Dp,
    onClick: androidx.glance.action.ActionParameters
) {
    Box(
        modifier = GlanceModifier
            .width(32.dp)
            .height(sizeDp)
            .background(ImageProvider(R.drawable.bg_kardo_widget_slot_unselected))
            .clickable(actionRunCallback<ChangePageAction>(onClick)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(
                ColorProvider(
                    day = KardoPalette.Zinc900,
                    night = KardoPalette.DarkTextPrimary
                )
            ),
            modifier = GlanceModifier.size(18.dp)
        )
    }
}

@Composable
private fun EditSlotButton(
    contentDescription: String,
    slotSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: Action
) {
    Box(
        modifier = GlanceModifier
            .size(slotSize)
            .background(ImageProvider(R.drawable.bg_kardo_widget_slot_unselected))
            .clickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(DesignSystemR.drawable.ic_edit),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(
                ColorProvider(
                    day = KardoPalette.Zinc900,
                    night = KardoPalette.DarkTextPrimary
                )
            ),
            modifier = GlanceModifier.size(iconSize)
        )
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
        layoutConfig = WidgetLayoutConfig.fromSize(widthDp = 360f, heightDp = 224f),
        barcodeBitmap = previewBitmap
    )
}
