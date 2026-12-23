package io.github.aedev.flow.ui.pixel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelReducedMotionTest {
    @get:Rule
    val rule =
        createComposeRule(
            object : MotionDurationScale {
                override val scaleFactor = 0f
            },
        )

    @Test
    fun `loaders stand still when the system turns animations off`() {
        var last = -1
        rule.mainClock.autoAdvance = false
        lateinit var view: View
        rule.setContent {
            view = LocalView.current
            Spacer(Modifier.size(20.dp).stepped { last = it })
        }
        repeat(10) {
            rule.runOnIdle { view.draw(Canvas(Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888))) }
            rule.mainClock.advanceTimeBy(100)
        }
        assertThat(last).isEqualTo(0)
    }
}
