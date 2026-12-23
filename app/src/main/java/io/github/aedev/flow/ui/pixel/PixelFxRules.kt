package io.github.aedev.flow.ui.pixel

/** What the app knows when its first screen composes, which decides whether the boot animation plays. */
internal data class BootLaunch(
    /** The first activity of this process, with no saved state: not a rotation, a relaunch or a restored task. */
    val coldStart: Boolean,
    /** Opened from the launcher, rather than by a link, a share, a widget or a notification. */
    val fromLauncher: Boolean,
    /** Something is already waiting to open: a video, a page, a download or the music player. */
    val opensSomething: Boolean,
    /** The app lock is up, or this is a TV. */
    val blocked: Boolean,
    /** False with "Remove animations" or Battery Saver on. */
    val motionAllowed: Boolean,
)

internal fun shouldPlayBoot(launch: BootLaunch): Boolean =
    launch.coldStart && launch.fromLauncher && !launch.opensSomething && !launch.blocked && launch.motionAllowed

/** The state of things as a video reports that it played to its end. */
internal data class VideoEnd(
    val enabled: Boolean,
    val motionAllowed: Boolean,
    /** The app is on screen; the player itself is already known to be open and out of picture-in-picture. */
    val visible: Boolean,
    val isLooping: Boolean,
    val isShort: Boolean,
    /** Time since the last seek, or null when there was none. */
    val sinceSeekMs: Long?,
)

/** An end this soon after a seek was jumped to (dragged there, or a skipped outro), not watched. */
internal const val SKIPPED_TO_END_MS = 3_000L

internal fun shouldCelebrate(end: VideoEnd): Boolean =
    end.enabled && end.motionAllowed && end.visible && !end.isLooping && !end.isShort &&
        (end.sinceSeekMs == null || end.sinceSeekMs > SKIPPED_TO_END_MS)

/** Taps closer together than this share one click. */
private const val TAP_GAP_MS = 40L

/** Tap sounds and buzzes stay out of the way of anything playing, in this app or another. */
internal fun shouldAnswerTap(
    mediaPlaying: Boolean,
    batterySaver: Boolean,
    sinceLastMs: Long,
): Boolean = !mediaPlaying && !batterySaver && sinceLastMs >= TAP_GAP_MS

/** The same scatter every time, so effects look hand-placed rather than noisy. From 0 up to 1. */
internal fun pixelJitter(index: Int): Float {
    var mixed = index * 374_761_393
    mixed = (mixed xor (mixed ushr 13)) * 1_274_126_177
    return ((mixed xor (mixed ushr 16)) and 0xFFFF) / 65_536f
}
