package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI

private val StepLineThickness = 3.dp

/** How long a stepped line holds each pose: a few frames a second, like a sprite. */
private const val STEP_MILLIS = 140L
private const val STEP_POSES = 4

/**
 * A slider's track in stripes. [fraction] is read in draw, so a position tick repaints without
 * recomposing. Runs from the start edge, like Material's own.
 */
@Composable
internal fun PixelSeekTrack(
    fraction: () -> Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxWidth()) {
        fromStart {
            val played = size.width * fraction().coerceIn(0f, 1f)
            drawRect(inactiveColor, Offset(played, 0f), Size(size.width - played, size.height))
            drawPixelBlocks(activeColor, top = 0f, height = size.height, right = played)
        }
    }
}

/** The square slider thumb, lit up while it is pressed, dragged or focused by a remote. */
@Composable
internal fun PixelSeekThumb(
    size: Dp,
    interactionSource: InteractionSource,
    modifier: Modifier = Modifier,
    fill: Color = MaterialTheme.colorScheme.surface,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val dragged by interactionSource.collectIsDraggedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val highlighted = pressed || dragged || focused
    Canvas(modifier.size(size)) {
        drawPixelThumb(center, this.size.minDimension, fill, accent, highlighted)
    }
}

/** Material's determinate `LinearProgressIndicator` in stripes, with the same semantics. */
@Composable
fun PixelProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    PixelSeekTrack(
        fraction = { progress().orZero() },
        activeColor = color,
        inactiveColor = trackColor,
        modifier =
            modifier.semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(progress().orZero().coerceIn(0f, 1f), 0f..1f)
            },
    )
}

/**
 * The mini bar's wavy line as stairs that shuffle along while [moving], and a flat line otherwise. It
 * changes pose a few times a second instead of on every frame, and not at all once [moving] is false.
 */
@Composable
internal fun PixelSteppedLine(
    progress: () -> Float,
    moving: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val pose = remember { mutableIntStateOf(0) }
    LaunchedEffect(moving) {
        while (moving) {
            delay(STEP_MILLIS)
            pose.intValue = (pose.intValue + 1) % STEP_POSES
        }
    }
    Canvas(modifier.fillMaxWidth()) {
        val thickness = StepLineThickness.toPx()
        fromStart {
            val played = size.width * progress().orZero().coerceIn(0f, 1f)
            drawRect(trackColor, Offset(played, center.y - thickness / 2f), Size(size.width - played, thickness))
            drawPixelWave(
                color = color,
                start = 0f,
                end = played,
                centerY = center.y,
                thickness = thickness,
                amplitude = if (moving) (size.height - thickness) / 2f else 0f,
                wavelength = 4 * PixelBlockWidth.toPx(),
                shift = pose.intValue * 2f * PI.toFloat() / STEP_POSES,
            )
        }
    }
}

/** Draws [block] as if left were the start edge, whichever way the text runs. */
private inline fun DrawScope.fromStart(crossinline block: DrawScope.() -> Unit) {
    scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) { block() }
}

private fun Float.orZero(): Float = if (isNaN()) 0f else this

/** Fills the box behind its content from the start edge, in stripes. */
internal fun Modifier.pixelProgressFill(
    progress: () -> Float,
    color: Color,
): Modifier =
    drawBehind {
        fromStart {
            drawPixelBlocks(color, top = 0f, height = size.height, right = size.width * progress().orZero().coerceIn(0f, 1f))
        }
    }
