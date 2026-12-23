package io.github.aedev.flow.ui.pixel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** One stripe of a Pixflow bar; two of them, light then dark, make the pattern. */
internal val PixelBlockWidth = 10.dp

/** Width of one column of a stepped wave. */
private val PixelWaveColumn = 5.dp

/** A wave moves up and down in jumps this tall. */
private val PixelWaveStep = 1.5.dp

private const val SHADE = 0.84f

/** The darker of a bar's two stripes. Alpha is kept, so a translucent bar stays as translucent. */
internal fun Color.pixelShade(): Color = Color(red * SHADE, green * SHADE, blue * SHADE, alpha)

/** Fills [left]..[right] with alternating stripes, counted from the left edge so they stay put as the fill grows. */
internal fun DrawScope.drawPixelBlocks(
    color: Color,
    top: Float,
    height: Float,
    right: Float,
    left: Float = 0f,
) {
    if (right <= left || height <= 0f) return
    val block = PixelBlockWidth.toPx().roundToInt().coerceAtLeast(1)
    val shade = color.pixelShade()
    var index = (left / block).toInt()
    var x = left
    while (x < right) {
        val end = minOf((index + 1f) * block, right)
        drawRect(if (index % 2 == 0) color else shade, Offset(x, top), Size(end - x, height))
        x = end
        index++
    }
}

/** A square with one [PixelUnit] bitten out of each corner. The parts never overlap, so translucent colours stay even. */
internal fun DrawScope.drawNotchedRect(
    color: Color,
    topLeft: Offset,
    size: Size,
) {
    val notch = minOf(PixelUnit.toPx(), size.minDimension / 4f)
    val inner = Size(size.width - 2 * notch, notch)
    drawRect(color, Offset(topLeft.x + notch, topLeft.y), inner)
    drawRect(color, Offset(topLeft.x, topLeft.y + notch), Size(size.width, size.height - 2 * notch))
    drawRect(color, Offset(topLeft.x + notch, topLeft.y + size.height - notch), inner)
}

/** The square seek thumb: an [accent] frame round a [fill] centre, on a pale square while [highlighted]. */
internal fun DrawScope.drawPixelThumb(
    center: Offset,
    size: Float,
    fill: Color,
    accent: Color,
    highlighted: Boolean,
) {
    if (highlighted) {
        val halo = size + 4 * PixelUnit.toPx()
        drawNotchedRect(accent.copy(alpha = 0.24f), center - Offset(halo / 2f, halo / 2f), Size(halo, halo))
    }
    drawNotchedRect(accent, center - Offset(size / 2f, size / 2f), Size(size, size))
    val inside = size - 2 * minOf(PixelUnit.toPx(), size / 4f)
    drawRect(fill, center - Offset(inside / 2f, inside / 2f), Size(inside, inside))
}

/** [offset] moved to the nearest whole [step], which is what turns a smooth wave into stairs. */
internal fun pixelStep(
    offset: Float,
    step: Float,
): Float = if (step <= 0f) offset else (offset / step).roundToInt() * step

/** A wave from [start] to [end] built from square columns; flat stripes once [amplitude] is 0. */
internal fun DrawScope.drawPixelWave(
    color: Color,
    start: Float,
    end: Float,
    centerY: Float,
    thickness: Float,
    amplitude: Float,
    wavelength: Float,
    shift: Float,
) {
    val column = PixelWaveColumn.toPx().roundToInt().coerceAtLeast(1)
    val step = PixelWaveStep.toPx()
    val shade = color.pixelShade()
    var index = 0
    var x = start
    while (x < end) {
        val right = minOf(x + column, end)
        val offset = pixelStep(amplitude * sin((x + column / 2f) / wavelength * 2f * PI.toFloat() - shift), step)
        drawRect(
            color = if (index / 2 % 2 == 0) color else shade,
            topLeft = Offset(x, centerY + offset - thickness / 2f),
            size = Size(right - x, thickness),
        )
        x = right
        index++
    }
}

/** The outline of a notched box, [inset] inside [width] by [height], clockwise from its top centre. */
internal fun pixelOutline(
    width: Float,
    height: Float,
    inset: Float,
    notch: Float,
): Path {
    val right = width - inset
    val bottom = height - inset
    return Path().apply {
        moveTo(width / 2f, inset)
        lineTo(right - notch, inset)
        lineTo(right - notch, inset + notch)
        lineTo(right, inset + notch)
        lineTo(right, bottom - notch)
        lineTo(right - notch, bottom - notch)
        lineTo(right - notch, bottom)
        lineTo(inset + notch, bottom)
        lineTo(inset + notch, bottom - notch)
        lineTo(inset, bottom - notch)
        lineTo(inset, inset + notch)
        lineTo(inset + notch, inset + notch)
        lineTo(inset + notch, inset)
        close()
    }
}
