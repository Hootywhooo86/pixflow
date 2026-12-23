package io.github.aedev.flow.ui.components.musicplayer.mini

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.data.local.MiniBarProgress
import io.github.aedev.flow.ui.pixel.PixelProgressBar
import io.github.aedev.flow.ui.pixel.PixelSteppedLine
import io.github.aedev.flow.ui.pixel.PixelUnit
import io.github.aedev.flow.ui.pixel.pixelOutline
import io.github.aedev.flow.ui.pixel.pixelProgressFill

private const val FILL_ALPHA = 0.22f
private const val TRACK_ALPHA = 0.12f
private val EdgeStroke = 3.dp

private val LineStroke = 6.dp
private val WavyLineHeight = 8.dp

/**
 * The part of a mini bar's progress drawn behind its content: a tonal [MiniBarProgress.FILL] that
 * grows from the start edge, or an [MiniBarProgress.EDGE] line that runs round the bar from its top
 * centre. Both read [progress] in draw, so a step repaints the bar without recomposing it.
 */
internal fun Modifier.miniBarProgress(
    style: MiniBarProgress,
    progress: () -> Float,
    color: Color,
    trackColor: Color,
): Modifier =
    when (style) {
        MiniBarProgress.FILL -> {
            pixelProgressFill(progress, color.copy(alpha = FILL_ALPHA))
        }

        MiniBarProgress.EDGE -> {
            drawWithCache {
                val strokePx = EdgeStroke.toPx()
                val outline = pixelOutline(size.width, size.height, strokePx / 2f, notch = PixelUnit.toPx())
                val measure = PathMeasure().apply { setPath(outline, false) }
                val played = Path()
                val stroke = Stroke(width = strokePx)
                val track = trackColor.copy(alpha = TRACK_ALPHA)
                onDrawBehind {
                    // Clockwise from the top centre, or anticlockwise where text runs right to left.
                    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                        drawPath(outline, track, style = stroke)
                        played.rewind()
                        measure.getSegment(0f, measure.length * progress().coerceIn(0f, 1f), played, true)
                        drawPath(played, color, style = stroke)
                    }
                }
            }
        }

        else -> {
            this
        }
    }

/**
 * The line styles, under the song's title and artist: a striped bar, or a stepped wave
 * which moves only while music plays and the bar is shown.
 */
@Composable
internal fun MiniBarProgressLine(
    style: MiniBarProgress,
    progress: () -> Float,
    isPlaying: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = TRACK_ALPHA)
    val line = modifier.fillMaxWidth().clearAndSetSemantics {}
    when (style) {
        MiniBarProgress.LINE -> {
            PixelProgressBar(progress = progress, modifier = line.height(LineStroke), color = color, trackColor = trackColor)
        }

        MiniBarProgress.WAVY_LINE -> {
            PixelSteppedLine(
                progress = progress,
                moving = isPlaying && animationsEnabled,
                color = color,
                trackColor = trackColor,
                modifier = line.height(WavyLineHeight),
            )
        }

        else -> {
            Unit
        }
    }
}

/** Whether [style] draws its line over the bar's content rather than behind it. */
internal fun MiniBarProgress.isLine(): Boolean = this == MiniBarProgress.LINE || this == MiniBarProgress.WAVY_LINE
