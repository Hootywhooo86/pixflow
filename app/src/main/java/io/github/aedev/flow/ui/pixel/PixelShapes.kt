package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** One "pixel" of the Pixflow look: the bite taken out of a corner, and the unit chunky borders use. */
val PixelUnit = 3.dp

/** A notch never eats more than this share of the shorter side, so dots and thin bars keep their body. */
private const val MAX_NOTCH_FRACTION = 0.25f

/** Any rounded corner, however large, becomes one square pixel cut from that corner. */
private class NotchCornerSize(
    val source: CornerSize,
) : CornerSize {
    override fun toPx(
        shapeSize: Size,
        density: Density,
    ): Float =
        minOf(
            source.toPx(shapeSize, density),
            with(density) { PixelUnit.toPx() },
            shapeSize.minDimension * MAX_NOTCH_FRACTION,
        ).coerceAtLeast(0f)

    override fun equals(other: Any?): Boolean = other is NotchCornerSize && other.source == source

    override fun hashCode(): Int = source.hashCode()
}

private fun CornerSize.notched(): CornerSize = this as? NotchCornerSize ?: NotchCornerSize(this)

/**
 * Drop-in for `androidx.compose.foundation.shape.RoundedCornerShape`. It has the same name and the same
 * constructors, so `scripts/pixel/pixelize.py` turns a file pixel by changing one import.
 */
class RoundedCornerShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
) : CornerBasedShape(topStart.notched(), topEnd.notched(), bottomEnd.notched(), bottomStart.notched()) {
    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): RoundedCornerShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        val ltr = layoutDirection == LayoutDirection.Ltr
        val topLeft = if (ltr) topStart else topEnd
        val topRight = if (ltr) topEnd else topStart
        val bottomRight = if (ltr) bottomEnd else bottomStart
        val bottomLeft = if (ltr) bottomStart else bottomEnd
        val path =
            Path().apply {
                moveTo(topLeft, 0f)
                lineTo(size.width - topRight, 0f)
                lineTo(size.width - topRight, topRight)
                lineTo(size.width, topRight)
                lineTo(size.width, size.height - bottomRight)
                lineTo(size.width - bottomRight, size.height - bottomRight)
                lineTo(size.width - bottomRight, size.height)
                lineTo(bottomLeft, size.height)
                lineTo(bottomLeft, size.height - bottomLeft)
                lineTo(0f, size.height - bottomLeft)
                lineTo(0f, topLeft)
                lineTo(topLeft, topLeft)
                close()
            }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        this === other ||
            (
                other is RoundedCornerShape &&
                    topStart == other.topStart &&
                    topEnd == other.topEnd &&
                    bottomEnd == other.bottomEnd &&
                    bottomStart == other.bottomStart
            )

    override fun hashCode(): Int =
        31 * (31 * (31 * topStart.hashCode() + topEnd.hashCode()) + bottomEnd.hashCode()) + bottomStart.hashCode()
}

fun RoundedCornerShape(corner: CornerSize) = RoundedCornerShape(corner, corner, corner, corner)

fun RoundedCornerShape(size: Dp) = RoundedCornerShape(CornerSize(size))

fun RoundedCornerShape(size: Float) = RoundedCornerShape(CornerSize(size))

fun RoundedCornerShape(percent: Int) = RoundedCornerShape(CornerSize(percent))

fun RoundedCornerShape(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp,
) = RoundedCornerShape(CornerSize(topStart), CornerSize(topEnd), CornerSize(bottomEnd), CornerSize(bottomStart))

fun RoundedCornerShape(
    topStartPercent: Int = 0,
    topEndPercent: Int = 0,
    bottomEndPercent: Int = 0,
    bottomStartPercent: Int = 0,
) = RoundedCornerShape(
    CornerSize(topStartPercent),
    CornerSize(topEndPercent),
    CornerSize(bottomEndPercent),
    CornerSize(bottomStartPercent),
)

/** Drop-in for `androidx.compose.foundation.shape.CircleShape`: pixel art has no circles, only notched squares. */
val CircleShape = RoundedCornerShape(percent = 50)

/** Every theme shape as a notched square. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val PixelShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(28.dp),
        largeIncreased = RoundedCornerShape(20.dp),
        extraLargeIncreased = RoundedCornerShape(32.dp),
        extraExtraLarge = RoundedCornerShape(48.dp),
    )
