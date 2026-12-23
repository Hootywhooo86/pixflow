package io.github.aedev.flow.ui.components.videoplayer.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.shared.FlowSpinner
import io.github.aedev.flow.ui.components.shared.pressScale
import io.github.aedev.flow.ui.pixel.CircleShape
import io.github.aedev.flow.ui.pixel.FilledIconButton
import io.github.aedev.flow.ui.pixel.IconButton
import io.github.aedev.flow.ui.pixel.PixelPlayerGlyph
import io.github.aedev.flow.ui.pixel.PixelIconButtonShapes
import io.github.aedev.flow.ui.pixel.PixelKeyContent
import io.github.aedev.flow.ui.pixel.PixelKeyNavy
import io.github.aedev.flow.ui.pixel.PixelKeyNavyEdge
import io.github.aedev.flow.ui.pixel.PixelPlayRed
import io.github.aedev.flow.ui.pixel.PixelPlayRedEdge
import io.github.aedev.flow.ui.pixel.PixelPlayerIcon
import io.github.aedev.flow.ui.pixel.pixelKeyFace
import io.github.aedev.flow.ui.theme.PlayerScrimContent
import io.github.aedev.flow.ui.theme.PlayerScrimContentDisabled

private enum class TransportIcon { Buffering, Replay, Pause, Play }

private val PlayPauseButtonSize = 62.dp
private val PlayPauseIconSize = 54.dp
private val BufferingIndicatorSlot = 48.dp
private val SkipButtonSize = 48.dp
private val SkipIconSize = 36.dp

/** Breathing room kept at each end, so the outer button never touches the player edge. */
private val TransportEdgeInset = 8.dp

/**
 * Previous / play-pause / next.
 *
 * [showSkipButtons] is false when the setting hides them, and during the initial load, when the
 * queue is not yet known well enough for skipping to mean anything. The play button always stays,
 * so the loading spinner has a home.
 *
 * [isLayerVisible] gates the buffering indicator: the controls stay composed behind the video while
 * hidden, and a morphing indicator nobody can see still costs a frame every frame.
 */
@Composable
internal fun PlayerTransportControls(
    isPlaying: Boolean,
    hasEnded: Boolean,
    showBufferingSpinner: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    showSkipButtons: Boolean,
    showFrameStep: Boolean,
    actions: PlayerControlActions,
    modifier: Modifier = Modifier,
    isLayerVisible: () -> Boolean = { true },
    playPauseModifier: Modifier = Modifier,
) {
    val showIndicator by remember(showBufferingSpinner, isLayerVisible) {
        derivedStateOf { showBufferingSpinner && isLayerVisible() }
    }
    val haptics = LocalHapticFeedback.current
    val iconSwapSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val buttonCount = 1 + (if (showSkipButtons) 2 else 0) + (if (showFrameStep) 2 else 0)
        val rowLayout =
            transportRowLayout(
                availableWidth = maxWidth - TransportEdgeInset * 2,
                contentWidth = PlayPauseButtonSize + SkipButtonSize * (buttonCount - 1),
                gaps = buttonCount - 1,
            )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(rowLayout.spacing),
            modifier =
                Modifier.graphicsLayer {
                    scaleX = rowLayout.scale
                    scaleY = rowLayout.scale
                },
        ) {
            if (showSkipButtons) {
                SkipButton(
                    onClick = actions.onPrevious,
                    enabled = hasPrevious,
                    icon = PixelPlayerGlyph.PREVIOUS,
                    contentDescription = stringResource(R.string.previous_video),
                )
            }

            if (showFrameStep) {
                SkipButton(
                    onClick = { actions.onStepFrame(false) },
                    enabled = true,
                    icon = PixelPlayerGlyph.STEP_BACK,
                    contentDescription = stringResource(R.string.previous_frame),
                )
            }

            val playPauseInteractionSource = remember { MutableInteractionSource() }
            FilledIconButton(
                onClick = {
                    haptics.performHapticFeedback(
                        if (isPlaying) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                    )
                    actions.onPlayPause()
                },
                shapes = PixelIconButtonShapes,
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PixelKeyContent,
                    ),
                interactionSource = playPauseInteractionSource,
                modifier =
                    playPauseModifier
                        .size(PlayPauseButtonSize)
                        .pressScale(playPauseInteractionSource, pressedScale = 0.88f)
                        .pixelKeyFace(PixelPlayRed, PixelPlayRedEdge),
            ) {
                val transportIcon =
                    when {
                        showIndicator -> TransportIcon.Buffering
                        hasEnded -> TransportIcon.Replay
                        isPlaying -> TransportIcon.Pause
                        else -> TransportIcon.Play
                    }
                AnimatedContent(
                    targetState = transportIcon,
                    transitionSpec = {
                        (scaleIn(iconSwapSpec, initialScale = 0.7f) + fadeIn(iconSwapSpec)) togetherWith
                            (scaleOut(iconSwapSpec, targetScale = 0.7f) + fadeOut(iconSwapSpec))
                    },
                    label = "transportIcon",
                ) { icon ->
                    if (icon == TransportIcon.Buffering) {
                        FlowSpinner(modifier = Modifier.size(BufferingIndicatorSlot), color = PixelKeyContent)
                    } else {
                        PixelPlayerIcon(
                            glyph =
                                when (icon) {
                                    TransportIcon.Replay -> PixelPlayerGlyph.REPLAY
                                    TransportIcon.Pause -> PixelPlayerGlyph.PAUSE
                                    else -> PixelPlayerGlyph.PLAY
                                },
                            contentDescription =
                                when (icon) {
                                    TransportIcon.Replay -> stringResource(R.string.player_replay)
                                    TransportIcon.Pause -> stringResource(R.string.pause)
                                    else -> stringResource(R.string.play)
                                },
                            modifier = Modifier.size(PlayPauseIconSize),
                        )
                    }
                }
            }

            if (showFrameStep) {
                SkipButton(
                    onClick = { actions.onStepFrame(true) },
                    enabled = true,
                    icon = PixelPlayerGlyph.STEP_FORWARD,
                    contentDescription = stringResource(R.string.next_frame),
                )
            }

            if (showSkipButtons) {
                SkipButton(
                    onClick = actions.onNext,
                    enabled = hasNext,
                    icon = PixelPlayerGlyph.NEXT,
                    contentDescription = stringResource(R.string.next_video),
                )
            }
        }
    }
}

@Composable
private fun SkipButton(
    onClick: () -> Unit,
    enabled: Boolean,
    icon: PixelPlayerGlyph,
    contentDescription: String,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        enabled = enabled,
        shapes = PixelIconButtonShapes,
        modifier =
            Modifier
                .size(SkipButtonSize)
                .pressScale(interactionSource, pressedScale = 0.82f)
                .pixelKeyFace(PixelKeyNavy, PixelKeyNavyEdge),
        interactionSource = interactionSource,
    ) {
        PixelPlayerIcon(
            glyph = icon,
            contentDescription = contentDescription,
            tint = if (enabled) PlayerScrimContent else PlayerScrimContentDisabled,
            modifier = Modifier.size(SkipIconSize),
        )
    }
}
