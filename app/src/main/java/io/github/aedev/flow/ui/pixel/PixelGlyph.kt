package io.github.aedev.flow.ui.pixel

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.roundToInt

/** A one-colour bitmap: [cells] holds [rows] rows of [columns] cells, true where the glyph is filled. */
internal class PixelGlyph(
    val columns: Int,
    val rows: Int,
    private val cells: BooleanArray,
) {
    init {
        require(columns > 0 && rows > 0 && cells.size == columns * rows)
    }

    /** Whether a cell is filled. Cells outside the bitmap are empty. */
    operator fun get(
        row: Int,
        column: Int,
    ): Boolean = row in 0 until rows && column in 0 until columns && cells[row * columns + column]

    val filledCells: Int get() = cells.count { it }

    fun mirrored() = transformed { row, column -> this[row, columns - 1 - column] }

    fun upsideDown() = transformed { row, column -> this[rows - 1 - row, column] }

    /** A quarter turn clockwise, for square glyphs. */
    fun turned() = transformed { row, column -> this[rows - 1 - column, row] }

    /** Only the filled cells that touch an empty one. */
    fun hollow() =
        transformed { row, column ->
            this[row, column] &&
                !(this[row - 1, column] && this[row + 1, column] && this[row, column - 1] && this[row, column + 1])
        }

    /** Struck through from the top left corner, with a clear edge along the stroke. */
    fun struckThrough() = transformed { row, column -> row == column || (this[row, column] && column != row + 1) }

    /** Adds the cells of [mark], placed in the middle. */
    fun with(mark: PixelGlyph) = transformed { row, column -> this[row, column] || mark.centred(this, row, column) }

    /** Punches the cells of [mark] out of the middle. */
    fun without(mark: PixelGlyph) = transformed { row, column -> this[row, column] && !mark.centred(this, row, column) }

    /**
     * Adds the filled cells to [path], scaled to [width] by [height] pixels. Every edge lands on a whole pixel, and
     * equal runs in neighbouring rows become one rectangle.
     */
    fun addTo(
        path: Path,
        width: Float,
        height: Float,
        mirror: Boolean,
    ) {
        for (row in 0 until rows) {
            var start = 0
            while (start < columns) {
                if (!this[row, start]) {
                    start++
                    continue
                }
                val end = runEnd(row, start)
                if (!hasRun(row - 1, start, end)) {
                    var bottom = row + 1
                    while (hasRun(bottom, start, end)) bottom++
                    val left = if (mirror) columns - end else start
                    val right = if (mirror) columns - start else end
                    path.addRect(
                        Rect(
                            left = snap(left, columns, width),
                            top = snap(row, rows, height),
                            right = snap(right, columns, width),
                            bottom = snap(bottom, rows, height),
                        ),
                    )
                }
                start = end
            }
        }
    }

    override fun toString(): String =
        (0 until rows).joinToString("\n") { row ->
            (0 until columns).joinToString("") { column -> if (this[row, column]) "#" else "." }
        }

    private fun runEnd(
        row: Int,
        start: Int,
    ): Int {
        var end = start
        while (this[row, end]) end++
        return end
    }

    /** Whether a run in [row] covers exactly the columns from [start] until [end]. */
    private fun hasRun(
        row: Int,
        start: Int,
        end: Int,
    ): Boolean = this[row, start] && !this[row, start - 1] && runEnd(row, start) == end

    private fun centred(
        base: PixelGlyph,
        row: Int,
        column: Int,
    ): Boolean = this[row - (base.rows - rows) / 2, column - (base.columns - columns) / 2]

    private inline fun transformed(filled: (row: Int, column: Int) -> Boolean) =
        PixelGlyph(columns, rows, BooleanArray(cells.size) { filled(it / columns, it % columns) })

    companion object {
        /** Reads rows of `#` (filled) and `.` (empty). */
        fun parse(art: String): PixelGlyph {
            val lines = art.trim().lines().map(String::trim)
            val columns = lines.first().length
            require(lines.all { it.length == columns }) { "Uneven rows in:\n$art" }
            return PixelGlyph(columns, lines.size, BooleanArray(columns * lines.size) { lines[it / columns][it % columns] == '#' })
        }

        private fun snap(
            cell: Int,
            cells: Int,
            pixels: Float,
        ): Float = (cell * pixels / cells).roundToInt().toFloat()
    }
}
