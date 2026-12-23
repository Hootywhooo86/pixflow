@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults as MaterialPullToRefreshDefaults

private val LinearWidth = 240.dp
private val LinearHeight = 4.dp
private val WavyHeight = 10.dp
private val BlockWidth = 8.dp
private val BlockGap = 2.dp
private val CircularSize = 40.dp
private val LoadingSize = 48.dp

/** From this height a lit block has room for the light strip a sprite gets along its top. */
private val ShineHeight = 8.dp
private const val SHINE = 0.35f

/** Blocks lit at once while the length of the work is unknown. */
private const val RUN = 3
private const val STEP_MS = 75L
private const val IDLE_ALPHA = 0.25f

/** Drop-in for Material's LinearProgressIndicator: a row of blocks that light up one at a time. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.linearColor,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
    strokeCap: StrokeCap = StrokeCap.Butt,
    gapSize: Dp = BlockGap,
    drawStopIndicator: DrawScope.() -> Unit = {},
) {
    Spacer(
        modifier.tallSemantics().determinate(progress).size(LinearWidth, LinearHeight).drawBehind {
            blocks(color, trackColor) { index, count -> index < litBlocks(progress(), count) }
        },
    )
}

/** Three lit blocks run along the bar while the length of the work is unknown. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.linearColor,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
    strokeCap: StrokeCap = StrokeCap.Butt,
    gapSize: Dp = BlockGap,
) {
    Spacer(
        modifier.tallSemantics().progressSemantics().size(LinearWidth, LinearHeight).stepped { step ->
            blocks(color, trackColor) { index, count -> (index - step).mod(count) < RUN }
        },
    )
}

/** Drop-in for Material's CircularProgressIndicator: a square ring of blocks, filled clockwise from the top. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun CircularProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.circularColor,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
    trackColor: Color = ProgressIndicatorDefaults.circularDeterminateTrackColor,
    strokeCap: StrokeCap = StrokeCap.Butt,
    gapSize: Dp = BlockGap,
) {
    Spacer(modifier.determinate(progress).size(CircularSize).drawBehind { ring(progress(), strokeWidth.toPx(), color, trackColor) })
}

/** Three blocks hopping in turn while the length of the work is unknown. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.circularColor,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
    trackColor: Color = Color.Transparent,
    strokeCap: StrokeCap = StrokeCap.Butt,
    gapSize: Dp = BlockGap,
) {
    Spacer(modifier.progressSemantics().size(CircularSize).stepped { hoppers(it, color) })
}

/** Drop-in for Material's wavy bar. Pixels do not wave: it is the block bar, in the wave's slot. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LinearWavyProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    stroke: Stroke = WavyProgressIndicatorDefaults.linearIndicatorStroke,
    trackStroke: Stroke = stroke,
    gapSize: Dp = BlockGap,
    stopSize: Dp = 0.dp,
    amplitude: (progress: Float) -> Float = { 0f },
    wavelength: Dp = 0.dp,
    waveSpeed: Dp = 0.dp,
) {
    Spacer(
        modifier.tallSemantics().determinate(progress).size(LinearWidth, WavyHeight).drawBehind {
            blocks(color, trackColor, stroke.width.coerceAtMost(size.height)) { index, count -> index < litBlocks(progress(), count) }
        },
    )
}

/** Drop-in for Material's shape-morphing LoadingIndicator: the hopping blocks in the same 48 dp slot. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = LoadingIndicatorDefaults.indicatorColor,
    polygons: List<RoundedPolygon> = emptyList(),
) {
    Spacer(modifier.progressSemantics().size(LoadingSize).stepped { hoppers(it, color) })
}

/** Drop-in for the pull-to-refresh indicators: a notched tile whose blocks light with the pull, then hop. */
object PullToRefreshDefaults {
    val indicatorShape: Shape = CircleShape
    val PositionalThreshold: Dp = MaterialPullToRefreshDefaults.PositionalThreshold
    val IndicatorMaxDistance: Dp = MaterialPullToRefreshDefaults.IndicatorMaxDistance
    val indicatorContainerColor: Color
        @Composable get() = MaterialPullToRefreshDefaults.indicatorContainerColor
    val indicatorColor: Color
        @Composable get() = MaterialPullToRefreshDefaults.indicatorColor
    val loadingIndicatorContainerColor: Color
        @Composable get() = MaterialPullToRefreshDefaults.loadingIndicatorContainerColor
    val loadingIndicatorColor: Color
        @Composable get() = MaterialPullToRefreshDefaults.loadingIndicatorColor

    @Composable
    fun Indicator(
        state: PullToRefreshState,
        isRefreshing: Boolean,
        modifier: Modifier = Modifier,
        containerColor: Color = indicatorContainerColor,
        color: Color = indicatorColor,
        maxDistance: Dp = IndicatorMaxDistance,
    ) = LoadingIndicator(state, isRefreshing, modifier, containerColor, color, MaterialPullToRefreshDefaults.Elevation, maxDistance)

    @Composable
    fun LoadingIndicator(
        state: PullToRefreshState,
        isRefreshing: Boolean,
        modifier: Modifier = Modifier,
        containerColor: Color = loadingIndicatorContainerColor,
        color: Color = loadingIndicatorColor,
        elevation: Dp = MaterialPullToRefreshDefaults.LoadingIndicatorElevation,
        maxDistance: Dp = IndicatorMaxDistance,
    ) {
        MaterialPullToRefreshDefaults.IndicatorBox(
            state = state,
            isRefreshing = isRefreshing,
            modifier = modifier.size(LoadingSize),
            maxDistance = maxDistance,
            shape = indicatorShape,
            containerColor = containerColor,
            elevation = elevation,
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(color = color)
            } else {
                Spacer(
                    Modifier.determinate { state.distanceFraction }.size(CircularSize).drawBehind {
                        hoppers(step = 0, color = color, lit = litBlocks(state.distanceFraction, HOPPERS))
                    },
                )
            }
        }
    }
}

/** Blocks lit for [progress]: any progress lights the first, and only a finished job lights the last. */
internal fun litBlocks(
    progress: Float,
    count: Int,
): Int =
    when {
        progress.isNaN() || progress <= 0f -> 0
        progress >= 1f -> count
        else -> (progress * count).roundToInt().coerceIn(minOf(1, count - 1), count - 1)
    }

private inline fun DrawScope.blocks(
    color: Color,
    trackColor: Color,
    height: Float = size.height,
    isLit: (index: Int, count: Int) -> Boolean,
) {
    val gap = BlockGap.toPx()
    val count = floor((size.width + gap) / (maxOf(height, BlockWidth.toPx()) + gap)).toInt().coerceAtLeast(1)
    val pitch = (size.width + gap) / count
    val top = ((size.height - height) / 2f).roundToInt().toFloat()
    val shine = if (height >= ShineHeight.toPx()) height / 4f else 0f
    for (index in 0 until count) {
        val slot = if (layoutDirection == LayoutDirection.Ltr) index else count - 1 - index
        val left = (slot * pitch).roundToInt().toFloat()
        val width = (slot * pitch + pitch - gap).roundToInt() - left
        val lit = isLit(index, count)
        drawRect(if (lit) color else trackColor, Offset(left, top), Size(width, height))
        if (lit && shine > 0f) drawRect(Color.White, Offset(left, top), Size(width, shine), alpha = SHINE * color.alpha)
    }
}

/** Square blocks about [stroke] thick round the edge of the largest centred square, lit from the top middle. */
private fun DrawScope.ring(
    progress: Float,
    stroke: Float,
    color: Color,
    trackColor: Color,
) {
    val extent = size.minDimension
    val side = floor(extent / (maxOf(stroke, 2.dp.toPx()) * 1.35f)).toInt().coerceIn(4, 12)
    val pitch = extent / (side - 0.25f)
    val block = (pitch * 0.75f).roundToInt().coerceAtLeast(1).toFloat()
    val originX = (size.width - extent) / 2f
    val originY = (size.height - extent) / 2f
    val last = side - 1
    val count = 4 * last
    val lit = litBlocks(progress, count)
    for (index in 0 until count) {
        val at = (index + side / 2) % count
        val along = at % last
        val column =
            when (at / last) {
                0 -> along
                1 -> last
                2 -> last - along
                else -> 0
            }
        val row =
            when (at / last) {
                0 -> 0
                1 -> along
                2 -> last
                else -> last - along
            }
        val x = (originX + column * pitch).roundToInt().toFloat()
        val y = (originY + row * pitch).roundToInt().toFloat()
        drawRect(if (index < lit) color else trackColor, Offset(x, y), Size(block, block))
    }
}

private const val HOPPERS = 3

/** How far off the ground a hopping block is at each step of its turn, in quarters of its own size. */
private val Hop = intArrayOf(0, 3, 6, 3)

/** Three blocks on a floor, each hopping in its own third of the loop; at step 0 all stand still. */
private fun DrawScope.hoppers(
    step: Int,
    color: Color,
    lit: Int = HOPPERS,
) {
    val block = (size.minDimension / 5f).roundToInt().coerceAtLeast(1).toFloat()
    val pitch = (block * 1.5f).roundToInt()
    val left = ((size.width - pitch * 2 - block) / 2f).roundToInt().toFloat()
    val floor = (size.height / 2f + block * 0.25f).roundToInt().toFloat()
    val phase = step % (HOPPERS * Hop.size)
    for (index in 0 until HOPPERS) {
        val lift = if (phase / Hop.size == index) (block * Hop[phase % Hop.size] / 4f).roundToInt() else 0
        drawRect(color, Offset(left + index * pitch, floor - lift), Size(block, block), alpha = if (index < lit) 1f else IDLE_ALPHA)
    }
}

private fun Modifier.determinate(progress: () -> Float): Modifier =
    semantics(mergeDescendants = true) {
        progressBarRangeInfo = ProgressBarRangeInfo(progress().takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0f, 0f..1f)
    }

private val SemanticsPadding = 10.dp

/** Material's own trick: a thin bar gets taller bounds for a screen reader, but measures and draws thin. */
private fun Modifier.tallSemantics(): Modifier =
    layout { measurable, constraints ->
        val padding = SemanticsPadding.roundToPx()
        val placeable = measurable.measure(constraints.offset(0, padding * 2))
        layout(placeable.width, placeable.height - padding * 2) { placeable.place(0, -padding) }
    }.semantics(mergeDescendants = true) {}
        .padding(vertical = SemanticsPadding)

/**
 * Draws one frame of a pixel animation per [STEP_MS]. Each drawn frame asks for the next, so nothing is
 * scheduled once the node leaves the window or the window stops drawing. With animations turned off in
 * the system settings it stays on step 0.
 */
internal fun Modifier.stepped(onDraw: DrawScope.(step: Int) -> Unit): Modifier = this then SteppedElement(onDraw)

private data class SteppedElement(
    val onDraw: DrawScope.(Int) -> Unit,
) : ModifierNodeElement<SteppedNode>() {
    override fun create() = SteppedNode(onDraw)

    override fun update(node: SteppedNode) {
        node.onDraw = onDraw
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "stepped"
    }
}

private class SteppedNode(
    var onDraw: DrawScope.(Int) -> Unit,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {
    private var step = 0
    private var next: Job? = null
    private var onScreen = true

    override fun ContentDrawScope.draw() {
        val still = coroutineScope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        if (still) step = 0
        onDraw(step)
        drawContent()
        if (!still && onScreen && next == null) scheduleNext()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val visible = coordinates.isAttached && !coordinates.boundsInWindow().isEmpty
        if (visible == onScreen) return
        onScreen = visible
        if (visible) {
            invalidateDraw()
        } else {
            next?.cancel()
            next = null
        }
    }

    override fun onDetach() {
        next = null
        onScreen = true
    }

    private fun scheduleNext() {
        next =
            coroutineScope.launch {
                delay(STEP_MS)
                next = null
                step = (step + 1) and Int.MAX_VALUE
                invalidateDraw()
            }
    }
}
