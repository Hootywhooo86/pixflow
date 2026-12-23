package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.floor

/** Blocks along each side of a [PixelPlayerGlyph]. */
internal const val PIXEL_GLYPH_GRID = 12

/** The transport marks, drawn by hand on a 12 by 12 grid. */
internal enum class PixelPlayerGlyph(
    vararg val rows: String,
) {
    PLAY(
        "............",
        "...##.......",
        "...###......",
        "...####.....",
        "...#####....",
        "...######...",
        "...#####....",
        "...####.....",
        "...###......",
        "...##.......",
        "............",
        "............",
    ),
    PAUSE(
        "............",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "..###..###..",
        "............",
        "............",
    ),
    NEXT(
        "............",
        "..#.....##..",
        "..##....##..",
        "..###...##..",
        "..####..##..",
        "..#####.##..",
        "..####..##..",
        "..###...##..",
        "..##....##..",
        "..#.....##..",
        "............",
        "............",
    ),
    PREVIOUS(
        "............",
        "..##.....#..",
        "..##....##..",
        "..##...###..",
        "..##..####..",
        "..##.#####..",
        "..##..####..",
        "..##...###..",
        "..##....##..",
        "..##.....#..",
        "............",
        "............",
    ),
    STEP_FORWARD(
        "............",
        "............",
        "....##......",
        ".....##.....",
        "......##....",
        ".......##...",
        "......##....",
        ".....##.....",
        "....##......",
        "............",
        "............",
        "............",
    ),
    STEP_BACK(
        "............",
        "............",
        "......##....",
        ".....##.....",
        "....##......",
        "...##.......",
        "....##......",
        ".....##.....",
        "......##....",
        "............",
        "............",
        "............",
    ),
    REPLAY(
        "............",
        ".#..#####...",
        ".##.....##..",
        ".###.....#..",
        ".####.....#.",
        "..........#.",
        ".#........#.",
        ".#........#.",
        "..#......#..",
        "..##....##..",
        "....####....",
        "............",
    ),
}

/**
 * Draws [glyph] with every block a whole number of screen pixels, so its steps stay sharp at any size.
 * Announces [contentDescription] the way Material's `Icon` does.
 */
@Composable
internal fun PixelPlayerIcon(
    glyph: PixelPlayerGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val semantics =
        if (contentDescription == null) {
            Modifier
        } else {
            Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        }
    Canvas(modifier.then(semantics).defaultMinSize(24.dp, 24.dp)) {
        val block = floor(size.minDimension / PIXEL_GLYPH_GRID).coerceAtLeast(1f)
        // The marks fill rows 1 to 9 of 12, so half a block down centres them.
        val left = floor((size.width - block * PIXEL_GLYPH_GRID) / 2f)
        val top = floor((size.height - block * PIXEL_GLYPH_GRID) / 2f + block / 2f)
        for (y in glyph.rows.indices) {
            val row = glyph.rows[y]
            var x = 0
            while (x < row.length) {
                val start = x
                while (x < row.length && row[x] == '#') x++
                if (x > start) drawRect(tint, Offset(left + start * block, top + y * block), Size((x - start) * block, block)) else x++
            }
        }
    }
}
