package io.github.aedev.flow.ui.pixel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Draws the 8-bit effects for real and looks at the pixels that matter. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h720dp-xhdpi")
class PixelFxRenderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val navy = Color(0xFF0B0B16)
    private val behind = Color(0xFF00FF00)
    private val scheme =
        darkColorScheme(
            primary = Color(0xFFFF9F1C),
            secondary = Color(0xFFA78BFA),
            background = navy,
            onBackground = Color(0xFFF4F1FF),
            onSurface = Color(0xFFF4F1FF),
            error = Color(0xFFFF5D5D),
        )

    private fun show(content: @Composable () -> Unit) =
        rule.setContent { MaterialTheme(scheme) { Box(Modifier.fillMaxSize().background(behind)) { content() } } }

    private fun shot(): Bitmap {
        rule.waitForIdle()
        val root = rule.activity.findViewById<android.view.View>(android.R.id.content)
        return Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
    }

    private fun Bitmap.count(
        color: Color,
        rows: IntRange = 0 until height,
    ): Int = rows.sumOf { y -> (0 until width).count { x -> getPixel(x, y) == color.toArgb() } }

    @Test
    fun `boot covers the app, builds the block, then clears away`() {
        var t by mutableStateOf(0f)
        show { PixelBootFrame({ t }) }
        val start = shot()
        assertThat(start.count(behind)).isEqualTo(0)
        assertThat(start.count(scheme.error)).isEqualTo(0)
        t = 0.62f
        val middle = shot()
        assertThat(middle.count(scheme.error)).isGreaterThan(1_000)
        assertThat(middle.count(scheme.primary)).isGreaterThan(100)
        assertThat(middle.count(behind)).isEqualTo(0)
        t = 0.9f
        assertThat(shot().count(behind)).isGreaterThan(10_000)
        t = 1f
        assertThat(shot().count(navy)).isEqualTo(0)
    }

    @Test
    fun `celebration stays between the top bar and the replay button`() {
        var t by mutableStateOf(0.2f)
        show { PixelCelebrationFrame({ t }, topClear = 48.dp, aboveCard = false, modifier = Modifier.size(360.dp, 203.dp)) }
        val shot = shot()
        val drawn = (0 until shot.height).filter { y -> (0 until shot.width).any { shot.getPixel(it, y) != behind.toArgb() } }
        assertThat(shot.count(scheme.primary)).isGreaterThan(500)
        assertThat(drawn.first()).isAtLeast(2 * 48)
        assertThat(drawn.last()).isAtMost(2 * (101 - 31))
        t = 1f
        assertThat(shot().count(scheme.primary)).isEqualTo(0)
    }

    @Test
    fun `stars drift from one tick to a later one`() {
        var tick by mutableIntStateOf(0)
        show { PixelStars({ tick }, bright = true) }
        val before = shot()
        assertThat(before.count(behind)).isLessThan(before.width * before.height)
        tick = 40
        assertThat(shot().sameAs(before)).isFalse()
    }

    @Test
    fun `only a tap a control used is answered`() {
        var answered = 0
        show {
            Box(Modifier.fillMaxSize().testTag("all").onControlTap { answered++ }) {
                Box(Modifier.size(80.dp).testTag("button").clickable {})
            }
        }
        rule.onNodeWithTag("all").performClick()
        rule.onNodeWithTag("button").performTouchInput { swipeDown() }
        assertThat(answered).isEqualTo(0)
        rule.onNodeWithTag("button").performClick()
        assertThat(answered).isEqualTo(1)
    }
}
