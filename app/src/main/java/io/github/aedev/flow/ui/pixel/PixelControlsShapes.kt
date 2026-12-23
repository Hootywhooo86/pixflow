@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.pixel

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.MaterialShapes as RoundShapes
import androidx.compose.material3.toPath as toMaterialPath
import androidx.compose.material3.toShape as toMaterialShape

private const val NOTCH = 1f / 8f

/** The unit square with a notch out of each corner, for the places that need a polygon and not a [Shape]. */
val NotchedSquare: RoundedPolygon by lazy {
    val near = NOTCH
    val far = 1f - NOTCH
    val top = floatArrayOf(near, 0f, far, 0f, far, near, 1f, near)
    val bottom = floatArrayOf(1f, far, far, far, far, 1f, near, 1f)
    val left = floatArrayOf(near, far, 0f, far, 0f, near, near, near)
    RoundedPolygon(top + bottom + left)
}

/**
 * Drop-in for Material's MaterialShapes. The purely decorative cookies, clovers, bursts and flowers are
 * all the notched square; a shape that says something, such as a heart, is redrawn in blocks.
 */
object MaterialShapes {
    val Circle get() = NotchedSquare
    val Square get() = NotchedSquare
    val Cookie4Sided get() = NotchedSquare
    val Cookie6Sided get() = NotchedSquare
    val Cookie7Sided get() = NotchedSquare
    val Cookie9Sided get() = NotchedSquare
    val Cookie12Sided get() = NotchedSquare
    val Clover4Leaf get() = NotchedSquare
    val Clover8Leaf get() = NotchedSquare
    val Sunny get() = NotchedSquare
    val VerySunny get() = NotchedSquare
    val Burst get() = NotchedSquare
    val SoftBurst get() = NotchedSquare
    val Boom get() = NotchedSquare
    val SoftBoom get() = NotchedSquare
    val Flower get() = NotchedSquare
    val Puffy get() = NotchedSquare
    val PixelCircle get() = NotchedSquare

    val Slanted by blocky { RoundShapes.Slanted }
    val Arch by blocky { RoundShapes.Arch }
    val Fan by blocky { RoundShapes.Fan }
    val Arrow by blocky { RoundShapes.Arrow }
    val SemiCircle by blocky { RoundShapes.SemiCircle }
    val Oval by blocky { RoundShapes.Oval }
    val Pill by blocky { RoundShapes.Pill }
    val Triangle by blocky { RoundShapes.Triangle }
    val Diamond by blocky { RoundShapes.Diamond }
    val ClamShell by blocky { RoundShapes.ClamShell }
    val Pentagon by blocky { RoundShapes.Pentagon }
    val Gem by blocky { RoundShapes.Gem }
    val Ghostish by blocky { RoundShapes.Ghostish }
    val PuffyDiamond by blocky { RoundShapes.PuffyDiamond }
    val PixelTriangle by blocky { RoundShapes.PixelTriangle }
    val Bun by blocky { RoundShapes.Bun }
    val Heart by blocky { RoundShapes.Heart }

    private fun blocky(shape: () -> RoundedPolygon) = lazy { shape().pixelated() }
}

/** Drop-in for Material's `RoundedPolygon.toShape()`, with a [PixelUnit] notch at any size for the square. */
@Composable
fun RoundedPolygon.toShape(startAngle: Int = 0): Shape = if (this == NotchedSquare) CircleShape else toMaterialShape(startAngle)

/** Drop-in for Material's `Morph.toPath()` that jumps from one shape to the other halfway through. */
fun Morph.toPath(
    progress: Float,
    path: Path = Path(),
    startAngle: Int = 0,
): Path = toMaterialPath(if (progress < 0.5f) 0f else 1f, path, startAngle)

private const val GRID = 16
private const val CURVE_POINTS = 8

/** This shape traced round the cells of a [grid] by [grid] raster, as one outline of right angles. */
fun RoundedPolygon.pixelated(grid: Int = GRID): RoundedPolygon {
    val outline = normalized().cubics.flatMap { curve -> List(CURVE_POINTS) { curve.at(it / CURVE_POINTS.toFloat()) } }
    val cells = BooleanArray(grid * grid) { outline.surround((it % grid + 0.5f) / grid, (it / grid + 0.5f) / grid) }

    fun filled(
        x: Int,
        y: Int,
    ) = x in 0 until grid && y in 0 until grid && cells[y * grid + x]

    val start = cells.indexOf(true)
    if (start < 0) return NotchedSquare
    val vertices = ArrayList<Float>()
    var x = start % grid
    var y = start / grid
    var dx = 1
    var dy = 0
    // Clockwise with the shape on the right hand, turning wherever the cells ahead say the edge does.
    do {
        x += dx
        y += dy
        val left = filled(x + (dx + dy - 1) / 2, y + (dy - dx - 1) / 2)
        val right = filled(x + (dx - dy - 1) / 2, y + (dy + dx - 1) / 2)
        if (left || !right) {
            vertices += x / grid.toFloat()
            vertices += y / grid.toFloat()
            val turned = if (left) dy to -dx else -dy to dx
            dx = turned.first
            dy = turned.second
        }
    } while (x != start % grid || y != start / grid || dx != 1)
    return RoundedPolygon(vertices.toFloatArray()).normalized()
}

private fun Cubic.at(t: Float): Pair<Float, Float> {
    val u = 1f - t
    val a = u * u * u
    val b = 3f * t * u * u
    val c = 3f * t * t * u
    val d = t * t * t
    return Pair(
        a * anchor0X + b * control0X + c * control1X + d * anchor1X,
        a * anchor0Y + b * control0Y + c * control1Y + d * anchor1Y,
    )
}

/** Even-odd test of whether the closed outline goes round the point. */
private fun List<Pair<Float, Float>>.surround(
    x: Float,
    y: Float,
): Boolean {
    var inside = false
    var from = last()
    for (to in this) {
        if ((to.second > y) != (from.second > y) &&
            x < (from.first - to.first) * (y - to.second) / (from.second - to.second) + to.first
        ) {
            inside = !inside
        }
        from = to
    }
    return inside
}
