package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * Drop-ins for the Material 3 controls whose shape is a "full" corner token, which no theme shape can
 * reach. They keep Material's names and parameters, so scripts/pixel/pixelize.py swaps only the import.
 * This file holds what they share; PixelControlsButtons, -Selection, -Progress and -Shapes hold them.
 */

/** The light strip along the top of a button face, and the dark one along its bottom. */
private const val FACE_LIGHT = 0.22f
private const val FACE_SHADE = 0.3f

/** The same as a [RoundedCornerShape] of ours wherever Material hands over a rounded or cut one. */
internal fun Shape.pixel(): Shape =
    when (this) {
        is RoundedCornerShape, is HardShape, RectangleShape -> this
        is CornerBasedShape -> RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
        else -> this
    }

/**
 * Hides from Material that a shape is corner based. Material springs between corner-based states;
 * between any others it switches at once, which is the look here and costs no frames.
 */
private data class HardShape(
    val shape: Shape,
) : Shape by shape

/** This shape as a pixel one that a control's `shapes` can switch to without a morph. */
internal fun Shape.pixelState(): Shape = this as? HardShape ?: HardShape(pixel())

/**
 * Runs [control] with a modifier that gives its container the arcade button face: a light strip along the
 * top and a dark one along the bottom, both between the notches. Pressing pushes the face in. The strips
 * are only paint, so the control measures exactly as it does in Material.
 *
 * Material pads a small control out to its touch target inside the modifier it is given, so the
 * padding is done here instead, and the strips are drawn between it and the container.
 */
@Composable
internal fun WithButtonFace(
    modifier: Modifier,
    container: Color,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    control: @Composable (Modifier, MutableInteractionSource, @Composable (@Composable () -> Unit) -> Unit) -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed = source.collectIsPressedAsState()
    val touchTarget = LocalMinimumInteractiveComponentSize.current
    val strength = if (enabled) container.alpha else 0f
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        control(modifier.touchTarget(touchTarget).buttonFace(strength, pressed), source) { content ->
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides touchTarget, content = content)
        }
    }
}

private fun Modifier.touchTarget(size: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val min = if (size.value > 0f) size.roundToPx() else 0
        val width = maxOf(placeable.width, min)
        val height = maxOf(placeable.height, min)
        layout(width, height) {
            placeable.place(((width - placeable.width) / 2f).roundToInt(), ((height - placeable.height) / 2f).roundToInt())
        }
    }

/** The same face, for a container that no drop-in here draws. Not for one Material pads to a touch target. */
fun Modifier.pixelFace(): Modifier =
    drawWithContent {
        drawContent()
        drawFace(strength = 1f, pushedIn = false)
    }

private fun Modifier.buttonFace(
    strength: Float,
    pressed: State<Boolean>,
): Modifier =
    if (strength <= 0f) {
        this
    } else {
        drawWithContent {
            drawContent()
            drawFace(strength, pushedIn = pressed.value)
        }
    }

internal fun DrawScope.drawFace(
    strength: Float,
    pushedIn: Boolean,
) {
    val block = minOf(PixelUnit.toPx(), size.minDimension / 4f)
    val strip = Size(size.width - block * 2, block)
    if (pushedIn) {
        drawRect(Color.Black, Offset(block, 0f), strip, alpha = FACE_SHADE * strength)
    } else {
        drawRect(Color.White, Offset(block, 0f), strip, alpha = FACE_LIGHT * strength)
        drawRect(Color.Black, Offset(block, size.height - block), strip, alpha = FACE_SHADE * strength)
    }
}
