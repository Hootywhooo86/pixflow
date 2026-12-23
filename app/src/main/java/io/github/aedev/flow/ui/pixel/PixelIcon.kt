package io.github.aedev.flow.ui.pixel

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.Icon as MaterialIcon

/**
 * Drop-in for `androidx.compose.material3.Icon` that draws every glyph as pixel art. Material still does the layout,
 * tint and semantics; only the painter differs. Vectors with several colours stay as they are when untinted.
 */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val painter = rememberPixelPainter(imageVector)
    if (painter == null || (tint.isUnspecified && painter.color.isUnspecified)) {
        MaterialIcon(imageVector, contentDescription, modifier, tint)
    } else {
        MaterialIcon(painter, contentDescription, modifier, tint)
    }
}

@Composable
private fun rememberPixelPainter(image: ImageVector): PixelPainter? {
    val density = LocalDensity.current
    return remember(image, density.density) {
        val pixels = pixelVector(image)
        pixels.glyph?.let { glyph ->
            val size = with(density) { Size(image.defaultWidth.toPx(), image.defaultHeight.toPx()) }
            PixelPainter(glyph, size, pixels.ownColor, image.autoMirror)
        }
    }
}

/** Fills the cells of [glyph] with [color], which a tint replaces. The path is only rebuilt when the size changes. */
internal class PixelPainter(
    private val glyph: PixelGlyph,
    override val intrinsicSize: Size,
    val color: Color,
    private val autoMirror: Boolean,
) : Painter() {
    private val path = Path()
    private var pathSize = Size.Unspecified
    private var pathMirrored = false
    private var alpha = 1f
    private var colorFilter: ColorFilter? = null

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        this.colorFilter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val mirrored = autoMirror && layoutDirection == LayoutDirection.Rtl
        if (size != pathSize || mirrored != pathMirrored) {
            path.rewind()
            glyph.addTo(path, size.width, size.height, mirrored)
            pathSize = size
            pathMirrored = mirrored
        }
        drawPath(path, color.takeOrElse { Color.Black }, alpha, colorFilter = colorFilter)
    }
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) = MaterialIcon(painter, contentDescription, modifier, tint)

@Composable
fun Icon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) = MaterialIcon(bitmap, contentDescription, modifier, tint)
