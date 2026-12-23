package io.github.aedev.flow.ui.pixel

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingEntry
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.settings.switch
import io.github.aedev.flow.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class PixelFxViewModel
    @Inject
    constructor(
        private val store: PixelFxStore,
    ) : SettingsViewModel() {
        private val states = PixelFx.entries.associateWith { store.isOn(it).asState(it.default) }

        fun state(fx: PixelFx): StateFlow<Boolean> = states.getValue(fx)

        fun set(
            fx: PixelFx,
            on: Boolean,
        ) = write { store.set(fx, on) }
    }

/** The Fun page's options, for the settings search. */
internal object PixelFxIndex {
    private fun entry(
        fx: PixelFx,
        title: Int,
        summary: Int,
        section: Int,
    ) = SettingEntry(
        key = "fun.${fx.name.lowercase()}",
        title = title,
        summary = summary,
        keywords = R.string.pixel_fun_keywords,
        section = section,
        destination = SettingsDestination.FUN,
    )

    val effects =
        listOf(
            PixelFx.BOOT to
                entry(PixelFx.BOOT, R.string.pixel_fx_boot, R.string.pixel_fx_boot_summary, R.string.pixel_fun_effects),
            PixelFx.VIDEO_COMPLETE to
                entry(PixelFx.VIDEO_COMPLETE, R.string.pixel_fx_complete, R.string.pixel_fx_complete_summary, R.string.pixel_fun_effects),
            PixelFx.STARFIELD to
                entry(PixelFx.STARFIELD, R.string.pixel_fx_stars, R.string.pixel_fx_stars_summary, R.string.pixel_fun_effects),
        )
    val taps =
        listOf(
            PixelFx.TAP_SOUNDS to
                entry(PixelFx.TAP_SOUNDS, R.string.pixel_fx_sounds, R.string.pixel_fx_sounds_summary, R.string.pixel_fun_taps),
            PixelFx.TAP_BUZZ to
                entry(PixelFx.TAP_BUZZ, R.string.pixel_fx_buzz, R.string.pixel_fx_buzz_summary, R.string.pixel_fun_taps),
        )
    val all = (effects + taps).map { it.second }
}

/** Settings > Appearance > Fun: a switch for each 8-bit effect. */
@Composable
internal fun PixelFxSettingsScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    viewModel: PixelFxViewModel = hiltViewModel(),
) {
    SettingsPage(title = stringResource(R.string.pixel_fun_title), onBack = onBack, highlight = highlight) {
        group(key = "fun.effects", header = R.string.pixel_fun_effects, footer = R.string.pixel_fun_effects_note) {
            PixelFxIndex.effects.forEach { (fx, entry) -> switch(entry, viewModel.state(fx), { viewModel.set(fx, it) }) }
        }
        group(key = "fun.taps", header = R.string.pixel_fun_taps, footer = R.string.pixel_fun_taps_note) {
            PixelFxIndex.taps.forEach { (fx, entry) -> switch(entry, viewModel.state(fx), { viewModel.set(fx, it) }) }
        }
    }
}
