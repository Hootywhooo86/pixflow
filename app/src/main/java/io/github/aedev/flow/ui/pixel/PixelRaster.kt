package io.github.aedev.flow.ui.pixel

import androidx.collection.LruCache
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import kotlin.math.abs
import kotlin.math.roundToInt

/** Cells along the longer side of an automatically pixelated icon. */
internal const val RASTER_CELLS = 16

/** Samples per cell and side when measuring how much of the cell the vector covers. */
private const val SAMPLES = 4

/** Share of a cell that must be covered for it to be filled. */
private const val COVERAGE_THRESHOLD = 0.42f

/** What moving the grid by one sample must gain, so icons stay where Material puts them unless it helps. */
private const val SHIFT_COST = 0.11f

/** Grid offsets to try, in samples, nearest first. */
private val SHIFTS = intArrayOf(0, 1, -1, 2, -2)

private const val CACHE_SIZE = 512

/**
 * A vector as pixel art.
 *
 * @property glyph null when nothing of the vector survives, so the caller has to draw the vector itself.
 * @property ownColor the only colour the vector uses, or [Color.Unspecified] when it has several.
 */
internal class PixelVector(
    val glyph: PixelGlyph?,
    val ownColor: Color,
)

private val cache =
    object : LruCache<ImageVector, PixelVector>(CACHE_SIZE) {
        override fun create(key: ImageVector) = PixelVector(handDrawnGlyph(key.name) ?: key.rasterize(), key.onlyColor())
    }

internal fun pixelVector(image: ImageVector): PixelVector = checkNotNull(cache[image])

/** The bitmap that fits the vector best on a [RASTER_CELLS] grid, or null if it comes out empty. */
internal fun ImageVector.rasterize(): PixelGlyph? {
    val longest = maxOf(viewportWidth, viewportHeight)
    val columns = (RASTER_CELLS * viewportWidth / longest).roundToInt().coerceAtLeast(1)
    val rows = (RASTER_CELLS * viewportHeight / longest).roundToInt().coerceAtLeast(1)
    val bitmap = ImageBitmap(columns * SAMPLES, rows * SAMPLES)
    Canvas(bitmap).apply {
        scale(bitmap.width / viewportWidth, bitmap.height / viewportHeight)
        drawGroup(root, Paint())
    }
    return Coverage(bitmap).bestGlyph(columns, rows)
}

/** `rememberVectorPainter` only works inside composition, so the silhouette is drawn from the vector's nodes here. */
private fun Canvas.drawGroup(
    group: VectorGroup,
    paint: Paint,
) {
    save()
    translate(group.translationX + group.pivotX, group.translationY + group.pivotY)
    rotate(group.rotation)
    scale(group.scaleX, group.scaleY)
    translate(-group.pivotX, -group.pivotY)
    if (group.clipPathData.isNotEmpty()) clipPath(group.clipPathData.toPath())
    for (node in group) {
        when (node) {
            is VectorGroup -> drawGroup(node, paint)
            is VectorPath -> drawNode(node, paint)
        }
    }
    restore()
}

private fun Canvas.drawNode(
    node: VectorPath,
    paint: Paint,
) {
    val path = node.pathData.toPath(Path())
    path.fillType = node.pathFillType
    node.fill?.let { fill ->
        paint.style = PaintingStyle.Fill
        paint.color = Color.Black.copy(alpha = node.fillAlpha * ((fill as? SolidColor)?.value?.alpha ?: 1f))
        drawPath(path, paint)
    }
    node.stroke?.let { stroke ->
        paint.style = PaintingStyle.Stroke
        paint.color = Color.Black.copy(alpha = node.strokeAlpha * ((stroke as? SolidColor)?.value?.alpha ?: 1f))
        paint.strokeWidth = node.strokeLineWidth
        paint.strokeCap = node.strokeLineCap
        paint.strokeJoin = node.strokeLineJoin
        paint.strokeMiterLimit = node.strokeLineMiter
        drawPath(path, paint)
    }
}

/** The bitmap's alpha as a summed-area table, so the ink in any cell takes four lookups. */
private class Coverage(
    bitmap: ImageBitmap,
) {
    private val width = bitmap.width
    private val height = bitmap.height
    private val sums = IntArray((width + 1) * (height + 1))

    init {
        val pixels = IntArray(width * height)
        bitmap.readPixels(pixels)
        for (y in 0 until height) {
            var line = 0
            for (x in 0 until width) {
                line += pixels[y * width + x] ushr 24
                sums[(y + 1) * (width + 1) + x + 1] = sums[y * (width + 1) + x + 1] + line
            }
        }
    }

    /** How much of the cell at ([row], [column]) is covered, 0 to 1, with the grid moved by a shift. */
    private fun cell(
        row: Int,
        column: Int,
        shiftX: Int,
        shiftY: Int,
    ): Float {
        val left = (column * SAMPLES - shiftX).coerceIn(0, width)
        val right = ((column + 1) * SAMPLES - shiftX).coerceIn(0, width)
        val top = (row * SAMPLES - shiftY).coerceIn(0, height)
        val bottom = ((row + 1) * SAMPLES - shiftY).coerceIn(0, height)
        val stride = width + 1
        val ink = sums[bottom * stride + right] - sums[top * stride + right] - sums[bottom * stride + left] + sums[top * stride + left]
        return ink / (255f * SAMPLES * SAMPLES)
    }

    /**
     * Tries a few grid offsets and keeps the one where cells are closest to fully covered or fully empty. That is
     * what keeps thin strokes one cell wide instead of smearing them over two half-covered ones.
     */
    fun bestGlyph(
        columns: Int,
        rows: Int,
    ): PixelGlyph? {
        val total = sums.last() / (255f * SAMPLES * SAMPLES)
        var bestScore = Float.NEGATIVE_INFINITY
        var bestX = 0
        var bestY = 0
        for (shiftY in SHIFTS) {
            for (shiftX in SHIFTS) {
                var contrast = 0f
                var kept = 0f
                for (row in 0 until rows) {
                    for (column in 0 until columns) {
                        val covered = cell(row, column, shiftX, shiftY)
                        contrast += abs(covered - 0.5f)
                        kept += covered
                    }
                }
                val score = contrast - 2 * (total - kept) - SHIFT_COST * (abs(shiftX) + abs(shiftY))
                if (score > bestScore) {
                    bestScore = score
                    bestX = shiftX
                    bestY = shiftY
                }
            }
        }
        val cells = BooleanArray(columns * rows) { cell(it / columns, it % columns, bestX, bestY) >= COVERAGE_THRESHOLD }
        return if (cells.any { it }) PixelGlyph(columns, rows, cells) else null
    }
}

/** The colour the vector would show without a tint, or [Color.Unspecified] if it has more than one. */
private fun ImageVector.onlyColor(): Color {
    if (tintColor.isSpecified) return tintColor
    val colors = mutableSetOf<Color>()
    root.collectColors(colors)
    return colors.singleOrNull() ?: Color.Unspecified
}

private fun VectorGroup.collectColors(into: MutableSet<Color>) {
    for (node in this) {
        when (node) {
            is VectorGroup -> {
                node.collectColors(into)
            }

            is VectorPath -> {
                for (brush in listOfNotNull(node.fill, node.stroke)) {
                    val color = (brush as? SolidColor)?.value ?: Color.Unspecified
                    if (color.alpha > 0f || brush !is SolidColor) into += color
                }
            }
        }
    }
}
