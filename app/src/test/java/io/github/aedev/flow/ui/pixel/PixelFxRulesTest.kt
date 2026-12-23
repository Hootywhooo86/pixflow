package io.github.aedev.flow.ui.pixel

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PixelFxRulesTest {
    private val launch =
        BootLaunch(coldStart = true, fromLauncher = true, opensSomething = false, blocked = false, motionAllowed = true)
    private val end =
        VideoEnd(enabled = true, motionAllowed = true, visible = true, isLooping = false, isShort = false, sinceSeekMs = null)

    @Test
    fun `boot plays on a plain cold start only`() {
        assertThat(shouldPlayBoot(launch)).isTrue()
        assertThat(shouldPlayBoot(launch.copy(coldStart = false))).isFalse()
        assertThat(shouldPlayBoot(launch.copy(blocked = true))).isFalse()
        assertThat(shouldPlayBoot(launch.copy(motionAllowed = false))).isFalse()
    }

    @Test
    fun `boot never stands in front of a link, share or notification`() {
        assertThat(shouldPlayBoot(launch.copy(fromLauncher = false))).isFalse()
        assertThat(shouldPlayBoot(launch.copy(opensSomething = true))).isFalse()
    }

    @Test
    fun `a video watched to its end is celebrated`() {
        assertThat(shouldCelebrate(end)).isTrue()
        assertThat(shouldCelebrate(end.copy(sinceSeekMs = SKIPPED_TO_END_MS + 1))).isTrue()
    }

    @Test
    fun `skips, loops, Shorts, hidden players and switched off effects are not`() {
        assertThat(shouldCelebrate(end.copy(sinceSeekMs = 200))).isFalse()
        assertThat(shouldCelebrate(end.copy(isLooping = true))).isFalse()
        assertThat(shouldCelebrate(end.copy(isShort = true))).isFalse()
        assertThat(shouldCelebrate(end.copy(visible = false))).isFalse()
        assertThat(shouldCelebrate(end.copy(enabled = false))).isFalse()
        assertThat(shouldCelebrate(end.copy(motionAllowed = false))).isFalse()
    }

    @Test
    fun `taps are answered only while nothing plays`() {
        assertThat(shouldAnswerTap(mediaPlaying = false, batterySaver = false, sinceLastMs = 500)).isTrue()
        assertThat(shouldAnswerTap(mediaPlaying = true, batterySaver = false, sinceLastMs = 500)).isFalse()
        assertThat(shouldAnswerTap(mediaPlaying = false, batterySaver = true, sinceLastMs = 500)).isFalse()
        assertThat(shouldAnswerTap(mediaPlaying = false, batterySaver = false, sinceLastMs = 10)).isFalse()
    }

    @Test
    fun `sounds and buzz start off, the effects start on`() {
        assertThat(PixelFx.entries.filter { it.default }).containsExactly(PixelFx.BOOT, PixelFx.VIDEO_COMPLETE, PixelFx.STARFIELD)
    }
}
