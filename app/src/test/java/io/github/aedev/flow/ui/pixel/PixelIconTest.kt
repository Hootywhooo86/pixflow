package io.github.aedev.flow.ui.pixel

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelIconTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun handDrawnGlyphsAreTwelveCellsSquareAndNamedAfterRealIcons() {
        for (name in handDrawnNames) {
            for (family in listOf("Rounded", "Outlined")) {
                val glyph = checkNotNull(handDrawnGlyph("$family.$name"))
                assertWithMessage(name).that(glyph.rows to glyph.columns).isEqualTo(12 to 12)
                assertWithMessage(name).that(glyph.filledCells).isGreaterThan(0)
            }
            val exists =
                listOf("rounded", "automirrored.rounded").any {
                    runCatching { Class.forName("androidx.compose.material.icons.$it.${name}Kt") }.isSuccess
                }
            assertWithMessage("$name is a Material icon").that(exists).isTrue()
        }
    }

    @Test
    fun everyStyleFamilyFindsItsGlyphButOtherVectorsDoNot() {
        assertThat(handDrawnGlyph(Icons.Rounded.PlayArrow.name)).isNotNull()
        assertThat(handDrawnGlyph(Icons.AutoMirrored.Rounded.ArrowBack.name)).isNotNull()
        assertThat(handDrawnGlyph("PlayArrow")).isNull()
        assertThat(handDrawnGlyph("")).isNull()
        assertThat(handDrawnGlyph(Icons.Outlined.Tune.name)).isNull()
        assertThat(pixelVector(Icons.Outlined.Tune).glyph?.columns).isEqualTo(RASTER_CELLS)
    }

    @Test
    fun onAndOffIconsLookDifferent() {
        val pairs =
            listOf(
                Icons.Filled.ThumbUp to Icons.Outlined.ThumbUp,
                Icons.Rounded.Favorite to Icons.Rounded.FavoriteBorder,
                Icons.Filled.Bookmark to Icons.Outlined.BookmarkBorder,
                Icons.Rounded.Notifications to Icons.Outlined.Notifications,
            )
        for ((on, off) in pairs) {
            assertWithMessage(on.name).that(filled(on)).isGreaterThan(filled(off))
        }
    }

    @Test
    fun rasterizeKeepsFillsHolesAndStrokes() {
        val frame =
            vector {
                path(fill = SolidColor(Color.Red), pathFillType = PathFillType.EvenOdd) {
                    moveTo(0f, 0f)
                    lineTo(16f, 0f)
                    lineTo(16f, 16f)
                    lineTo(0f, 16f)
                    close()
                    moveTo(1f, 1f)
                    lineTo(15f, 1f)
                    lineTo(15f, 15f)
                    lineTo(1f, 15f)
                    close()
                }
            }
        val line =
            vector {
                path(stroke = SolidColor(Color.Red), strokeLineWidth = 1f) {
                    moveTo(0f, 8f)
                    lineTo(16f, 8f)
                }
            }

        assertThat(checkNotNull(frame.rasterize()).filledCells).isEqualTo(60)
        // The stroke straddles two rows. Moving the grid by half a cell keeps it one row thick.
        assertThat(checkNotNull(line.rasterize()).filledCells).isEqualTo(16)
        assertThat(vector { }.rasterize()).isNull()
    }

    @Test
    fun onlyVectorsWithOneColourReportIt() {
        val square: ImageVector.Builder.(Color) -> Unit = { color ->
            path(fill = SolidColor(color)) {
                lineTo(16f, 0f)
                lineTo(16f, 16f)
                close()
            }
        }
        assertThat(pixelVector(vector { square(Color.Red) }).ownColor).isEqualTo(Color.Red)
        val twoColours =
            vector {
                square(Color.Red)
                square(Color.Blue)
            }
        assertThat(pixelVector(twoColours).ownColor).isEqualTo(Color.Unspecified)
    }

    @Test
    fun edgesAreCrispAtAnySizeAndRtlMirrorsOnlyAutoMirroredIcons() {
        val glyph = checkNotNull(handDrawnGlyph("Rounded.ArrowBack"))
        for (side in listOf(17, 32, 63, 100)) {
            val ltr = render(glyph, side, autoMirror = true, LayoutDirection.Ltr)
            val rtl = render(glyph, side, autoMirror = true, LayoutDirection.Rtl)
            assertThat(ltr.flatten().toSet()).containsExactly(0f, 1f)
            assertThat(rtl.flatten().toSet()).containsExactly(0f, 1f)
            assertThat(rtl).isNotEqualTo(ltr)
            assertThat(render(glyph, side, autoMirror = false, LayoutDirection.Rtl)).isEqualTo(ltr)
        }
    }

    @Test
    fun keepsMaterialSizeAndSemantics() {
        rule.setContent {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play")
            Box { Icon(Icons.Outlined.Tune, contentDescription = "Tune", modifier = Modifier.size(40.dp)) }
        }

        rule
            .onNodeWithContentDescription("Play")
            .assertContentDescriptionEquals("Play")
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)
        rule.onNodeWithContentDescription("Tune").assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
    }

    private fun filled(image: ImageVector) = checkNotNull(pixelVector(image).glyph).filledCells

    private fun vector(content: ImageVector.Builder.() -> Unit) =
        ImageVector
            .Builder(defaultWidth = 16.dp, defaultHeight = 16.dp, viewportWidth = 16f, viewportHeight = 16f)
            .apply(content)
            .build()

    /** The alpha of every pixel, by row. */
    private fun render(
        glyph: PixelGlyph,
        side: Int,
        autoMirror: Boolean,
        direction: LayoutDirection,
    ): List<List<Float>> {
        val bitmap = ImageBitmap(side, side)
        val size = Size(side.toFloat(), side.toFloat())
        val painter = PixelPainter(glyph, size, Color.Black, autoMirror)
        CanvasDrawScope().draw(Density(1f), direction, Canvas(bitmap), size) {
            with(painter) { draw(size, colorFilter = ColorFilter.tint(Color.White)) }
        }
        val pixels = bitmap.toPixelMap()
        return List(side) { y -> List(side) { x -> pixels[x, y].alpha } }
    }
}
