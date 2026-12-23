package io.github.aedev.flow.ui.pixel

import androidx.compose.material3.IconButtonShapes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/*
 * The transport keys. They sit on video and on cover art, so like the player's scrim colours they are
 * the same in every theme.
 */

/** The big play button and its dark bottom edge. */
val PixelPlayRed = Color(0xFFFF5D5D)
val PixelPlayRedEdge = Color(0xFF991B1B)

/** Every other transport key and its dark bottom edge. */
val PixelKeyNavy = Color(0xFF1F1F3A)
val PixelKeyNavyEdge = Color(0xFF151528)

/** What is drawn on either key. */
val PixelKeyContent = Color.White

/** Square at rest and square while pressed: Material's icon buttons otherwise morph from a circle. */
val PixelIconButtonShapes = IconButtonShapes(shape = CircleShape, pressedShape = CircleShape)

private const val TOP_LIGHT_ALPHA = 0.22f

/** A key cap, lit from above: [fill] with a block cut from each corner, a light top edge and an [edge] bottom one. */
fun Modifier.pixelKeyFace(
    fill: Color,
    edge: Color,
): Modifier =
    drawBehind {
        drawNotchedRect(fill, Offset.Zero, size)
        val block = PixelUnit.toPx()
        val strip = Size(size.width - 2 * block, block)
        drawRect(Color.White, Offset(block, 0f), strip, alpha = TOP_LIGHT_ALPHA)
        drawRect(edge, Offset(block, size.height - block), strip)
    }
