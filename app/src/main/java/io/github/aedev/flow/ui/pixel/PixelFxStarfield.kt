package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/** Six steps a second: enough for pixels that move one at a time, and far below the frame rate. */
private const val TICK_MS = 166L
private const val STARS = 36

/**
 * Drifting, twinkling pixels behind the full music player. [running] must be false whenever the player
 * is collapsed, covered or paused: the stars then hold still, dimmed, and cost nothing.
 */
@Composable
internal fun PixelStarfield(
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    val store = rememberPixelFxStore()
    val on by remember(store) { store.isOn(PixelFx.STARFIELD) }.collectAsStateWithLifecycle(initialValue = false)
    if (!on) return
    val moving = running && rememberPixelMotionAllowed()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(moving, lifecycle) {
        if (!moving) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(TICK_MS)
                tick++
            }
        }
    }
    PixelStars(tick = { tick }, bright = moving, modifier = modifier)
}

/** The stars at one [tick], which is read while drawing so a step never recomposes anything. */
@Composable
internal fun PixelStars(
    tick: () -> Int,
    bright: Boolean,
    modifier: Modifier = Modifier,
) {
    val plain = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    // Its own layer, so a step redraws the stars and not the backdrop under them.
    Spacer(
        modifier.fillMaxSize().graphicsLayer {}.drawBehind {
            val now = tick()
            val pixel = 2.dp.roundToPx()
            val rows = (size.height / pixel).toInt().coerceAtLeast(1)
            val cols = (size.width / pixel).toInt().coerceAtLeast(1)
            for (i in 0 until STARS) {
                val near = i % 5 == 0
                val drift = if (near) now / 2 else now / 4
                val col = (i * 97 % 101) * cols / 101
                val row = ((i * 61 % 89) * rows / 89 + drift) % rows
                val side = if (near) pixel * 2f else pixel * 1f
                drawRect(
                    color = if (i % 4 == 0) accent else plain,
                    topLeft = Offset(col * pixel * 1f, row * pixel * 1f),
                    size = Size(side, side),
                    alpha = if (bright) twinkle(now + i * 5) else 0.3f,
                )
            }
        },
    )
}

/** Four seconds from dim to bright and back, in steps. */
private fun twinkle(phase: Int): Float =
    when (phase % 24) {
        in 0..7 -> 0.3f
        in 8..11, in 20..23 -> 0.6f
        else -> 0.95f
    }
