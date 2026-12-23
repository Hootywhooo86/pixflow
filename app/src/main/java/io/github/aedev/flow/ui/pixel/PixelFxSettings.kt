package io.github.aedev.flow.ui.pixel

import android.animation.ValueAnimator
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.LifecycleStartEffect
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.devicePreferencesDataStore
import io.github.aedev.flow.ui.utils.rememberPowerSaveMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** One switch on the Fun page. */
enum class PixelFx(
    internal val storageKey: String,
    internal val default: Boolean,
) {
    BOOT("pixel_fx_boot", true),
    VIDEO_COMPLETE("pixel_fx_video_complete", true),
    STARFIELD("pixel_fx_starfield", true),
    TAP_SOUNDS("pixel_fx_tap_sounds", false),
    TAP_BUZZ("pixel_fx_tap_buzz", false),
}

/** Which of the 8-bit effects are on, under their own keys in the device's settings, which Android backs up. */
class PixelFxStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.applicationContext.devicePreferencesDataStore

        fun isOn(fx: PixelFx): Flow<Boolean> =
            store.data.map { it[booleanPreferencesKey(fx.storageKey)] ?: fx.default }.distinctUntilChanged()

        suspend fun set(
            fx: PixelFx,
            on: Boolean,
        ) {
            store.edit { it[booleanPreferencesKey(fx.storageKey)] = on }
        }
    }

@Composable
internal fun rememberPixelFxStore(): PixelFxStore {
    val context = LocalContext.current
    return remember(context) { PixelFxStore(context) }
}

/** False with the system's "Remove animations" or Battery Saver on: effects then hold still or stay away. */
@Composable
internal fun rememberPixelMotionAllowed(): Boolean {
    val saving = rememberPowerSaveMode()
    var animators by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LifecycleStartEffect(Unit) {
        animators = ValueAnimator.areAnimatorsEnabled()
        onStopOrDispose {}
    }
    return animators && !saving
}
