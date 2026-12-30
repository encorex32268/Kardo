package com.lihan.kardo.core.designsystem.modifier

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a solid bordered surface by filling the outer [shape] with [borderColor]
 * and insetting a concentric inner shape by [borderWidth] filled with [containerColor].
 * This prevents anti-aliasing color bleed from [containerColor] outside the border.
 */
fun Modifier.tactileBorderedSurface(
    containerColor: Color,
    borderColor: Color,
    borderWidth: Dp,
    shape: Shape
): Modifier = drawWithCache {
    val outerOutline = shape.createOutline(size, layoutDirection, this)
    val strokePx = borderWidth.toPx()
    val innerWidth = (size.width - strokePx * 2f).coerceAtLeast(0f)
    val innerHeight = (size.height - strokePx * 2f).coerceAtLeast(0f)
    val innerOutline = if (innerWidth > 0f && innerHeight > 0f) {
        val innerSize = Size(innerWidth, innerHeight)
        val innerShape = if (shape is CornerBasedShape) {
            RoundedCornerShape(
                topStart = (shape.topStart.toPx(size, this) - strokePx).coerceAtLeast(0f),
                topEnd = (shape.topEnd.toPx(size, this) - strokePx).coerceAtLeast(0f),
                bottomEnd = (shape.bottomEnd.toPx(size, this) - strokePx).coerceAtLeast(0f),
                bottomStart = (shape.bottomStart.toPx(size, this) - strokePx).coerceAtLeast(0f)
            )
        } else {
            shape
        }
        innerShape.createOutline(innerSize, layoutDirection, this)
    } else {
        null
    }

    onDrawBehind {
        drawOutline(outline = outerOutline, color = borderColor)
        if (innerOutline != null) {
            translate(left = strokePx, top = strokePx) {
                drawOutline(outline = innerOutline, color = containerColor)
            }
        }
    }
}

/**
 * Draws a zero-blur solid hard offset shadow behind the component using [shape].
 */
fun Modifier.tactileShadow(
    offset: Dp,
    shape: Shape,
    color: Color
): Modifier = drawWithCache {
    val offsetPx = offset.toPx()
    val outline = if (offsetPx > 0f) {
        shape.createOutline(size, layoutDirection, this)
    } else {
        null
    }

    onDrawBehind {
        if (outline != null) {
            translate(left = offsetPx, top = offsetPx) {
                drawOutline(outline = outline, color = color)
            }
        }
    }
}

/**
 * Draws a dashed border matching [shape] without blur or solid background assumptions.
 */
fun Modifier.dashedBorder(
    width: Dp,
    color: Color,
    shape: Shape,
    dashLength: Dp = 6.dp,
    gapLength: Dp = 4.dp
): Modifier = drawWithCache {
    val strokeWidthPx = width.toPx()
    val outline = if (strokeWidthPx > 0f) {
        shape.createOutline(size, layoutDirection, this)
    } else {
        null
    }
    val stroke = if (strokeWidthPx > 0f) {
        Stroke(
            width = strokeWidthPx,
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(dashLength.toPx(), gapLength.toPx()),
                phase = 0f
            )
        )
    } else {
        null
    }

    onDrawWithContent {
        drawContent()
        if (outline != null && stroke != null) {
            drawOutline(
                outline = outline,
                color = color,
                style = stroke
            )
        }
    }
}

/**
 * Applies deferred tactile press translation and dynamic hard shadow offset.
 * Both [translationProvider] and [shadowOffsetProvider] are read inside draw/graphics phases
 * to avoid per-frame recomposition during press animations.
 */
fun Modifier.tactilePressEffect(
    translationXProvider: () -> Dp,
    translationYProvider: () -> Dp = translationXProvider,
    shadowOffsetProvider: () -> Dp,
    shape: Shape,
    shadowColor: Color
): Modifier = this
    .graphicsLayer {
        translationX = translationXProvider().toPx()
        translationY = translationYProvider().toPx()
    }
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawBehind {
            val offsetPx = shadowOffsetProvider().toPx()
            if (offsetPx > 0f) {
                translate(left = offsetPx, top = offsetPx) {
                    drawOutline(outline = outline, color = shadowColor)
                }
            }
        }
    }
