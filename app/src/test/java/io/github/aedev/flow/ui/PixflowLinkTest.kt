package io.github.aedev.flow.ui

import android.content.Intent
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.utils.parseYouTubeLink
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class PixflowLinkTest {
    private fun textOf(uri: String) = linkTextOf(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))

    @Test
    fun `128bitPlay's address opens the YouTube link inside it`() {
        val link = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=30"
        assertThat(textOf("pixflow://open?url=" + Uri.encode(link))).isEqualTo(link)
    }

    @Test
    fun `an address with no link or another site's opens nothing`() {
        assertThat(textOf("pixflow://open")?.let(::parseYouTubeLink)).isNull()
        assertThat(textOf("pixflow://open?url=" + Uri.encode("https://example.com/watch?v=dQw4w9WgXcQ"))?.let(::parseYouTubeLink)).isNull()
    }

    @Test
    fun `a search link opens the search`() {
        val link = parseYouTubeLink("https://www.youtube.com/results?search_query=Dune+soundtrack")!!
        val page = linkDestination(link) as LinkDestination.Page
        assertThat(page.route).startsWith("search?")
        assertThat(page.route).contains("Dune%20soundtrack")
    }
}
