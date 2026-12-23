package io.github.aedev.flow.utils

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LinkStartTest {
    private val video = "dQw4w9WgXcQ"

    @Test
    fun `every way YouTube writes a start time is read`() {
        assertThat(linkStartMs("https://youtu.be/$video?t=90")).isEqualTo(90_000)
        assertThat(linkStartMs("https://youtu.be/$video?si=abc&t=90s")).isEqualTo(90_000)
        assertThat(linkStartMs("https://www.youtube.com/watch?v=$video&t=1h2m3s")).isEqualTo(3_723_000)
        assertThat(linkStartMs("https://www.youtube.com/watch?v=$video#t=2m")).isEqualTo(120_000)
        assertThat(linkStartMs("https://www.youtube.com/embed/$video?start=45")).isEqualTo(45_000)
    }

    @Test
    fun `no time, zero and nonsense start where they would anyway`() {
        listOf("watch?v=$video", "watch?v=$video&t=0", "watch?v=$video&t=ms", "watch?v=$video&list=PLt=90x").forEach {
            assertThat(linkStartMs("https://www.youtube.com/$it")).isNull()
        }
    }

    @Test
    fun `a start is handed over once, to its own video, while fresh`() {
        LinkStart.remember("https://youtu.be/$video?t=90", now = 0)
        assertThat(LinkStart.take("aaaaaaaaaaa", now = 1)).isNull()
        assertThat(LinkStart.take(video, now = 1)).isEqualTo(90_000)
        assertThat(LinkStart.take(video, now = 1)).isNull()

        LinkStart.remember("https://youtu.be/$video?t=90", now = 0)
        assertThat(LinkStart.take(video, now = 120_000)).isNull()

        LinkStart.remember("https://youtu.be/$video?t=90", now = 0)
        LinkStart.remember("https://youtu.be/$video", now = 1)
        assertThat(LinkStart.take(video, now = 2)).isNull()
    }
}
