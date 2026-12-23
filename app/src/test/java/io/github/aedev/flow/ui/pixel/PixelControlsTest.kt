@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.pixel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.MaterialShapes as RoundShapes

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelControlsTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var view: View

    private fun show(content: @Composable () -> Unit) =
        rule.setContent {
            view = LocalView.current
            MaterialTheme(content = content)
        }

    private fun pixels(): Bitmap =
        rule.runOnIdle {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }

    @Test
    fun `a bar is only full when the job is done`() {
        assertThat(litBlocks(0f, 20)).isEqualTo(0)
        assertThat(litBlocks(0.001f, 20)).isEqualTo(1)
        assertThat(litBlocks(0.5f, 20)).isEqualTo(10)
        assertThat(litBlocks(0.999f, 20)).isEqualTo(19)
        assertThat(litBlocks(1f, 20)).isEqualTo(20)
        assertThat(litBlocks(Float.NaN, 20)).isEqualTo(0)
        assertThat(litBlocks(0.5f, 1)).isEqualTo(0)
    }

    @Test
    fun `pixelated shapes keep to right angles and stay distinct`() {
        val heart = RoundShapes.Heart.pixelated()
        val burst = RoundShapes.Burst.pixelated()
        for (edge in heart.cubics + burst.cubics) {
            assertThat(minOf(abs(edge.anchor0X - edge.anchor1X), abs(edge.anchor0Y - edge.anchor1Y))).isLessThan(0.001f)
        }
        assertThat(heart).isNotEqualTo(burst)
        assertThat(heart.cubics.size).isGreaterThan(NotchedSquare.cubics.size)
    }

    @Test
    fun `a button measures as Material's does, with either kind of shape`() {
        val sizes = arrayOfNulls<IntSize>(4)
        show {
            Column {
                MaterialButton(onClick = {}, modifier = Modifier.onSizeChanged { sizes[0] = it }) { Text("Play") }
                Button(onClick = {}, modifier = Modifier.onSizeChanged { sizes[1] = it }) { Text("Play") }
                val shapes = ButtonDefaults.shapes()
                MaterialButton(onClick = {}, shapes = shapes, modifier = Modifier.onSizeChanged { sizes[2] = it }) { Text("Play") }
                Button(onClick = {}, shapes = shapes, modifier = Modifier.onSizeChanged { sizes[3] = it }) { Text("Play") }
            }
        }
        rule.waitForIdle()
        assertThat(sizes[1]).isEqualTo(sizes[0])
        assertThat(sizes[3]).isEqualTo(sizes[2])
    }

    @Test
    fun `a button has cut corners, a light top and a dark bottom`() {
        show {
            Box(Modifier.background(Color.Black)) {
                Button(onClick = {}, shapes = ButtonDefaults.shapes(), modifier = Modifier.size(80.dp, 48.dp), colors = red()) {}
            }
        }
        val image = pixels()
        assertThat(image.getPixel(1, 1)).isEqualTo(Color.Black.toArgb())
        assertThat(image.getPixel(78, 46)).isEqualTo(Color.Black.toArgb())
        assertThat(image.getPixel(40, 24)).isEqualTo(Face.toArgb())
        assertThat(android.graphics.Color.red(image.getPixel(40, 1))).isGreaterThan(android.graphics.Color.red(Face.toArgb()))
        assertThat(android.graphics.Color.red(image.getPixel(40, 46))).isLessThan(android.graphics.Color.red(Face.toArgb()))
    }

    @Composable
    private fun red() = ButtonDefaults.buttonColors(containerColor = Face)

    @Test
    fun `switch and checkbox toggle and say so`() {
        var on by mutableStateOf(false)
        show {
            Column {
                Switch(on, { on = it }, Modifier.testTag("switch"))
                Checkbox(on, { on = it }, Modifier.testTag("checkbox"))
            }
        }
        rule
            .onNodeWithTag("switch")
            .assertIsOff()
            .performClick()
            .assertIsOn()
        rule
            .onNodeWithTag("checkbox")
            .assertIsOn()
            .performClick()
            .assertIsOff()
    }

    @Test
    fun `the loader hops`() {
        rule.mainClock.autoAdvance = false
        show { CircularProgressIndicator(color = Face) }
        rule.mainClock.advanceTimeByFrame()
        val still = pixels()
        rule.mainClock.advanceTimeBy(160)
        assertThat(pixels().sameAs(still)).isFalse()
    }

    @Test
    fun `an animation runs on screen and rests off it`() {
        var shown = 0
        var hidden = 0
        rule.mainClock.autoAdvance = false
        show {
            Box {
                Spacer(Modifier.size(20.dp).stepped { shown = it })
                Spacer(Modifier.offset(y = 9000.dp).size(20.dp).stepped { hidden = it })
            }
        }
        repeat(10) {
            pixels()
            rule.mainClock.advanceTimeBy(100)
        }
        assertThat(shown).isGreaterThan(5)
        assertThat(hidden).isLessThan(2)
    }

    private companion object {
        val Face = Color(0xFFC04040)
    }
}
