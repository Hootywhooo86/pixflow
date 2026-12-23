package io.github.aedev.flow.ui.pixel

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.player.EnhancedPlayerManager
import io.github.aedev.flow.ui.components.videoplayer.controls.playerTopBarClearance
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val CELEBRATION_MS = 1_800f

/**
 * "VIDEO COMPLETE!" over the open player when [video] plays to its natural end. It is drawing only:
 * nothing here takes a touch, and the next video starts underneath exactly when it would have. Compose
 * it only while the player is open and not in picture-in-picture.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun PixelVideoComplete(
    video: Video,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val store = rememberPixelFxStore()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val motionAllowed by rememberUpdatedState(rememberPixelMotionAllowed())
    val current by rememberUpdatedState(video)
    var shown by remember { mutableStateOf(false) }
    var aboveCard by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(store, lifecycle) {
        val manager = EnhancedPlayerManager.getInstance()
        var lastSeekAt: Long? = null
        launch { manager.seekEvent.collect { lastSeekAt = SystemClock.elapsedRealtime() } }
        manager.playbackCompletedEvent.collectLatest { finished ->
            // Read before suspending: autoplay may seek the next video while the setting loads.
            val sinceSeek = lastSeekAt?.let { SystemClock.elapsedRealtime() - it }
            val looping = manager.playerState.value.isLooping
            val end =
                VideoEnd(
                    enabled = store.isOn(PixelFx.VIDEO_COMPLETE).first(),
                    motionAllowed = motionAllowed,
                    visible = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED),
                    isLooping = looping,
                    isShort = current.id == finished.videoId && current.isShort,
                    sinceSeekMs = sinceSeek,
                )
            if (!shouldCelebrate(end)) return@collectLatest
            progress = 0f
            aboveCard = manager.autoplayCountdown.value.isActive
            shown = true
            try {
                val start = withFrameNanos { it }
                while (progress < 1f) progress = withFrameNanos { (it - start) / 1_000_000f / CELEBRATION_MS }
            } finally {
                shown = false
            }
        }
    }
    if (shown) {
        PixelCelebrationFrame(
            progress = { progress },
            topClear = playerTopBarClearance(isFullscreen),
            aboveCard = aboveCard,
            modifier = modifier,
        )
    }
}

/**
 * One frame of the celebration. The banner and the burst stay in the strip between the player's top bar,
 * [topClear] tall, and its replay button; with [aboveCard], the "up next" card fills the middle and they move to the top edge.
 */
@Composable
internal fun PixelCelebrationFrame(
    progress: () -> Float,
    topClear: Dp,
    aboveCard: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val message = stringResource(R.string.pixel_video_complete)
    Spacer(
        modifier.drawWithCache {
            val stripTop = if (aboveCard) 0f else topClear.toPx()
            val stripBottom = if (aboveCard) CardClear.toPx() else size.height / 2 - ReplayClear.toPx()
            val strip = (stripBottom - stripTop).coerceAtLeast(0f)
            // Sized to the picture, not the reading size: the strip doesn't grow with it.
            val fontPx = (if (strip > RoomyStrip.toPx()) 26.dp else 14.dp).toPx()
            val style =
                TextStyle(fontFamily = PixelFontFamily, fontWeight = FontWeight.Bold, fontSize = fontPx.toSp(), color = colors.primary)
            val text = measurer.measure(message, style, softWrap = false, maxLines = 1)
            val unit = floor((if (strip > RoomyStrip.toPx()) 4.dp else 3.dp).toPx())
            val capHeight = fontPx * CAP_HEIGHT
            val fits = strip >= capHeight + unit * 2 && size.width > text.size.width + unit * 12
            val bannerWidth = text.size.width + unit * 8
            val bannerHeight = minOf(strip, capHeight + unit * 5)
            val left = floor((size.width - bannerWidth) / 2)
            val top = floor(stripTop + (strip - bannerHeight) / 2)
            onDrawBehind {
                if (!fits) return@onDrawBehind
                val t = progress()
                drawBurst(t, colors.primary, colors.secondary, unit, stripTop, strip)
                // Opens and shuts in three steps, like a sprite rather than a fade.
                val open =
                    when {
                        t < 0.03f -> 0.35f
                        t < 0.06f -> 0.7f
                        t < 0.90f -> 1f
                        t < 0.94f -> 0.6f
                        t < 0.97f -> 0.25f
                        else -> return@onDrawBehind
                    }
                val width = floor(bannerWidth * open)
                drawBanner(colors.background, colors.primary, unit, floor((size.width - width) / 2), top, Size(width, bannerHeight))
                if (open == 1f) {
                    val textTop = top + (bannerHeight + capHeight) / 2 - text.firstBaseline
                    drawText(text, topLeft = Offset(floor((size.width - text.size.width) / 2), floor(textTop)))
                    val arm = if ((t * 12).toInt() % 3 == 0) 2 else 1
                    drawPixelSparkle(colors.secondary, unit, left - unit * 5, top + bannerHeight / 2 - unit / 2, arm)
                    drawPixelSparkle(colors.secondary, unit, left + bannerWidth + unit * 4, top + bannerHeight / 2 - unit / 2, 3 - arm)
                }
            }
        },
    )
}

/** Room for half the replay button, and the strip above the "up next" card. */
private val ReplayClear = 34.dp
private val CardClear = 44.dp

/** Fullscreen has room for bigger letters. */
private val RoomyStrip = 60.dp

/** How tall Pixelify Sans capitals are, as a part of the font size. */
private const val CAP_HEIGHT = 0.62f

private const val BURST_BLOCKS = 22
private const val BURST_ENDS = 0.5f

private fun DrawScope.drawBurst(
    t: Float,
    first: Color,
    second: Color,
    unit: Float,
    stripTop: Float,
    strip: Float,
) {
    if (t >= BURST_ENDS) return
    val age = t / BURST_ENDS
    val out = 1f - (1f - age) * (1f - age) * (1f - age)
    for (i in 0 until BURST_BLOCKS) {
        // Far blocks go first, so it thins out instead of stopping.
        if (age > 0.65f + pixelJitter(i) * 0.35f) continue
        val angle = i * 2f * PI.toFloat() / BURST_BLOCKS
        val reach = 0.7f + pixelJitter(i * 3 + 1) * 0.3f
        val block = if (i % 3 == 0) unit * 2 else unit
        val x = size.width / 2 + cos(angle) * out * reach * size.width * 0.46f
        val y = stripTop + strip / 2 + sin(angle) * out * reach * (strip - block) / 2
        val color =
            when (i % 3) {
                0 -> first
                1 -> Color.White
                else -> second
            }
        drawRect(color, Offset(floor(x / unit) * unit, y.coerceIn(stripTop, stripTop + strip - block)), Size(block, block))
    }
}

/** A box with one pixel notched out of each corner and a one-pixel edge. */
private fun DrawScope.drawBanner(
    fill: Color,
    edge: Color,
    unit: Float,
    left: Float,
    top: Float,
    box: Size,
) {
    drawRect(edge, Offset(left + unit, top), Size(box.width - unit * 2, box.height))
    drawRect(edge, Offset(left, top + unit), Size(box.width, box.height - unit * 2))
    val line = unit / 2
    drawRect(fill, Offset(left + unit, top + line), Size(box.width - unit * 2, box.height - line * 2))
    drawRect(fill, Offset(left + line, top + unit), Size(box.width - line * 2, box.height - unit * 2))
}
