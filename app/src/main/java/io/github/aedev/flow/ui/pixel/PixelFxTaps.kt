package io.github.aedev.flow.ui.pixel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R

/** Loud enough to hear, quiet enough to sit under everything else. */
private const val TAP_VOLUME = 0.5f

/**
 * The optional 8-bit click and buzz for every control under this node. Both are off unless chosen on the
 * Fun page, and neither answers while anything is playing.
 */
@Composable
internal fun Modifier.pixelTapFeedback(): Modifier {
    val store = rememberPixelFxStore()
    val sounds by remember(store) { store.isOn(PixelFx.TAP_SOUNDS) }.collectAsStateWithLifecycle(initialValue = false)
    val buzz by remember(store) { store.isOn(PixelFx.TAP_BUZZ) }.collectAsStateWithLifecycle(initialValue = false)
    if (!sounds && !buzz) return this
    val context = LocalContext.current.applicationContext
    val haptics = LocalHapticFeedback.current
    val click = if (sounds) rememberTapSound(context) else null
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val power = remember(context) { context.getSystemService(PowerManager::class.java) }
    val answer =
        remember(click, buzz, haptics) {
            var last = 0L
            {
                val now = SystemClock.uptimeMillis()
                if (shouldAnswerTap(audio.isMusicActive, power.isPowerSaveMode, now - last)) {
                    last = now
                    click?.play()
                    if (buzz) haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                }
            }
        }
    return onControlTap(answer)
}

/**
 * Calls [onTap] after a tap that a control below used. It only watches: a control marks the release it
 * acts on as consumed, so a tap on empty space, a scroll and a long press all pass by.
 */
internal fun Modifier.onControlTap(onTap: () -> Unit): Modifier =
    pointerInput(onTap) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                if (change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis) break
                if (change.changedToUpIgnoreConsumed()) {
                    if (change.isConsumed) onTap()
                    break
                }
            }
        }
    }

private class TapSound(
    context: Context,
) {
    // Sonification plays on the system stream: it follows silent mode and never takes audio focus.
    private val pool =
        SoundPool
            .Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            ).build()
    private val sound = pool.load(context, R.raw.pix_tap, 1)

    fun play() {
        pool.play(sound, TAP_VOLUME, TAP_VOLUME, 0, 0, 1f)
    }

    fun release() = pool.release()
}

@Composable
private fun rememberTapSound(context: Context): TapSound {
    val sound = remember(context) { TapSound(context) }
    DisposableEffect(sound) { onDispose(sound::release) }
    return sound
}
