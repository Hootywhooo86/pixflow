package io.github.aedev.flow.utils

private val START = Regex("""[?&#](?:t|start|time_continue)=([0-9hms]+)""", RegexOption.IGNORE_CASE)
private val CLOCK = Regex("""(?:(\d{1,3})h)?(?:(\d{1,5})m)?(?:(\d{1,7})s?)?""", RegexOption.IGNORE_CASE)
private const val KEPT_MS = 60_000L

/** Where a link asks its video to start (`t=90`, `t=1h2m3s`, `start=90`), in milliseconds. */
internal fun linkStartMs(text: String): Long? {
    val value = START.find(text)?.groupValues?.get(1) ?: return null
    val (hours, minutes, seconds) = CLOCK.matchEntire(value)?.destructured ?: return null

    fun String.number() = toLongOrNull() ?: 0L
    return (((hours.number() * 60 + minutes.number()) * 60 + seconds.number()) * 1000).takeIf { it > 0 }
}

/** Carries a tapped link's start time to the player, past the routes that only know the video's id. */
internal object LinkStart {
    private data class Pending(
        val videoId: String,
        val startMs: Long,
        val at: Long,
    )

    @Volatile
    private var pending: Pending? = null

    fun remember(
        text: String,
        now: Long = System.currentTimeMillis(),
    ) {
        val video = parseYouTubeLink(text) as? YouTubeLink.Video
        val start = linkStartMs(text)
        pending = if (video != null && start != null) Pending(video.id, start, now) else null
    }

    /** The start for [videoId], once; null for any other video, or when the link is long gone. */
    fun take(
        videoId: String,
        now: Long = System.currentTimeMillis(),
    ): Long? {
        val start = pending?.takeIf { it.videoId == videoId && now - it.at < KEPT_MS } ?: return null
        pending = null
        return start.startMs
    }
}
