package io.github.aedev.flow.ui.pixel

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelPlayerTest {
    @get:Rule
    val rule = createComposeRule()

    private fun pixels(tag: String): PixelMap = rule.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun PixelMap.argb(
        x: Int,
        y: Int,
    ): Int = this[x, y].toArgb()

    @Test
    fun `a wave only ever sits on whole steps`() {
        assertThat(pixelStep(2.9f, 1.5f)).isEqualTo(3f)
        assertThat(pixelStep(-0.6f, 1.5f)).isWithin(0f).of(0f)
        assertThat(pixelStep(-1f, 1.5f)).isEqualTo(-1.5f)
    }

    @Test
    fun `the darker stripe keeps the bar's transparency`() {
        val shade = Color(1f, 0.5f, 0f, 0.5f).pixelShade()

        assertThat(shade.alpha).isWithin(0.01f).of(0.5f)
        assertThat(shade.red).isLessThan(1f)
    }

    @Test
    fun `every glyph fills its grid`() {
        PixelPlayerGlyph.entries.forEach { glyph ->
            assertThat(glyph.rows).hasLength(PIXEL_GLYPH_GRID)
            glyph.rows.forEach { assertThat(it).hasLength(PIXEL_GLYPH_GRID) }
        }
    }

    @Test
    fun `the played part is striped and the rest is plain`() {
        rule.setContent {
            PixelProgressBar(
                progress = { 0.5f },
                color = Color.Red,
                trackColor = Color.Blue,
                modifier = Modifier.size(80.dp, 8.dp).testTag("bar"),
            )
        }
        val bar = pixels("bar")

        assertThat(bar.argb(0, 0)).isEqualTo(Color.Red.toArgb())
        assertThat(bar.argb(15, 4)).isEqualTo(Color.Red.pixelShade().toArgb())
        assertThat(bar.argb(25, 4)).isEqualTo(Color.Red.toArgb())
        assertThat(bar.argb(45, 4)).isEqualTo(Color.Blue.toArgb())
        rule.onNodeWithTag("bar").assertRangeInfoEquals(ProgressBarRangeInfo(0.5f, 0f..1f))
    }

    @Test
    fun `a key is lit on top, dark below and cut at the corners`() {
        rule.setContent {
            Box(
                Modifier
                    .size(48.dp)
                    .testTag("key")
                    .background(Color.Green)
                    .pixelKeyFace(PixelPlayRed, PixelPlayRedEdge),
            )
        }
        val key = pixels("key")

        assertThat(key.argb(24, 24)).isEqualTo(PixelPlayRed.toArgb())
        assertThat(key[24, 1].green).isGreaterThan(PixelPlayRed.green)
        assertThat(key.argb(24, 46)).isEqualTo(PixelPlayRedEdge.toArgb())
        assertThat(key.argb(1, 1)).isEqualTo(Color.Green.toArgb())
    }

    @Test
    fun `the frame is painted inside the content's own size`() {
        rule.setContent {
            Box(Modifier.background(Color.Green)) {
                Box(
                    Modifier
                        .size(100.dp)
                        .testTag("art")
                        .pixelFrame(Color.Red)
                        .background(Color.Blue),
                )
            }
        }
        val art = pixels("art")

        rule.onNodeWithTag("art").assertHeightIsEqualTo(100.dp)
        assertThat(art.argb(50, 50)).isEqualTo(Color.Blue.toArgb())
        assertThat(art.argb(50, 1)).isEqualTo(Color.Red.toArgb())
        // The stepped corner shows what is behind the artwork, and the shadow runs down the far edge.
        assertThat(art.argb(1, 1)).isEqualTo(Color.Green.toArgb())
        assertThat(art.argb(98, 50)).isEqualTo(lerp(Color.Red, Color.Black, 0.55f).toArgb())
    }

    @Test
    fun `a rail item is one selectable tab of full touch size`() {
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                WideNavigationRailItem(
                    selected = true,
                    onClick = { clicks++ },
                    icon = {},
                    label = { Text("Home") },
                    railExpanded = true,
                )
            }
        }

        rule
            .onNodeWithText("Home")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertThat(clicks).isEqualTo(1)
    }
}
