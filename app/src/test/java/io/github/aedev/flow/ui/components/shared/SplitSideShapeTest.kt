package io.github.aedev.flow.ui.components.shared

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.ui.pixel.PixelUnit
import org.junit.Test

class SplitSideShapeTest {
    private val density = Density(1f)
    private val size = Size(120f, 68f)

    @Test
    fun `every corner of either side is one pixel notch, pressed or not`() {
        listOf(true, false).forEach { leading ->
            listOf(0f, 0.5f, 1f).forEach { pressed ->
                val shape = splitSideShape(leading = leading, pressedFraction = pressed)
                listOf(shape.topStart, shape.topEnd, shape.bottomEnd, shape.bottomStart).forEach {
                    assertThat(it.toPx(size, density)).isEqualTo(PixelUnit.value)
                }
            }
        }
    }

    @Test
    fun `the spring's undershoot never makes a corner negative`() {
        val shape = splitSideShape(leading = false, pressedFraction = -2f)

        assertThat(shape.topStart.toPx(size, density)).isEqualTo(0f)
    }
}
