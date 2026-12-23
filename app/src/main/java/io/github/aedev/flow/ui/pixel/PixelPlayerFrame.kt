package io.github.aedev.flow.ui.pixel

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** One block of the frame. */
private val FrameBlock = 4.dp
private const val LIGHT_MIX = 0.45f
private const val DARK_MIX = 0.55f

/**
 * An arcade-cabinet frame in shades of [accent]: stepped corners, a bevel lit from the top left, a
 * rivet in each corner and a hard shadow one block down and right.
 *
 * It is painted over the outer edge of the content, shadow included, so the content keeps its size and
 * place and nothing around it moves. It never animates.
 */
internal fun Modifier.pixelFrame(accent: Color): Modifier =
    drawWithCache {
        val block = FrameBlock.toPx()
        val light = lerp(accent, Color.White, LIGHT_MIX)
        val dark = lerp(accent, Color.Black, DARK_MIX)
        val frame = Size((size.width - block).coerceAtLeast(0f), (size.height - block).coerceAtLeast(0f))
        val silhouette = steppedBox(frame, block)
        onDrawWithContent {
            if (frame.minDimension < block * 8) {
                drawContent()
                return@onDrawWithContent
            }
            translate(block, block) { drawPath(silhouette, dark) }
            clipPath(silhouette) { this@onDrawWithContent.drawContent() }
            drawFrame(frame, block, accent, light, dark)
        }
    }

private fun DrawScope.drawFrame(
    frame: Size,
    block: Float,
    accent: Color,
    light: Color,
    dark: Color,
) {
    val right = frame.width
    val bottom = frame.height
    val inner = block * 2
    val across = Size(right - 2 * inner, block)
    val down = Size(block, bottom - 2 * inner)
    drawRect(accent, Offset(inner, 0f), across)
    drawRect(accent, Offset(inner, bottom - block), across)
    drawRect(accent, Offset(0f, inner), down)
    drawRect(accent, Offset(right - block, inner), down)

    val bevel = block / 2f
    drawRect(light, Offset(inner, block), across.copy(height = bevel))
    drawRect(light, Offset(block, inner), down.copy(width = bevel))
    drawRect(dark, Offset(inner, bottom - block - bevel), across.copy(height = bevel))
    drawRect(dark, Offset(right - block - bevel, inner), down.copy(width = bevel))

    val square = Size(block, block)
    for (corner in 0 until 4) {
        val onRight = corner % 2 == 1
        val onBottom = corner >= 2
        // The block that joins two sides across the stepped corner, then the rivet just inside it.
        drawRect(accent, Offset(if (onRight) right - inner else block, if (onBottom) bottom - inner else block), square)
        drawRect(
            light,
            Offset(if (onRight) right - inner - block else inner, if (onBottom) bottom - inner - block else inner),
            square,
        )
    }
}

/** A box whose corners climb in two steps of [block]. */
private fun steppedBox(
    size: Size,
    block: Float,
): Path {
    val right = size.width
    val bottom = size.height
    val two = block * 2
    return Path().apply {
        moveTo(two, 0f)
        lineTo(right - two, 0f)
        lineTo(right - two, block)
        lineTo(right - block, block)
        lineTo(right - block, two)
        lineTo(right, two)
        lineTo(right, bottom - two)
        lineTo(right - block, bottom - two)
        lineTo(right - block, bottom - block)
        lineTo(right - two, bottom - block)
        lineTo(right - two, bottom)
        lineTo(two, bottom)
        lineTo(two, bottom - block)
        lineTo(block, bottom - block)
        lineTo(block, bottom - two)
        lineTo(0f, bottom - two)
        lineTo(0f, two)
        lineTo(block, two)
        lineTo(block, block)
        lineTo(two, block)
        close()
    }
}
