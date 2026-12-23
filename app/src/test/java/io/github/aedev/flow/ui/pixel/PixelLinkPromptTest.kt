package io.github.aedev.flow.ui.pixel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.github.aedev.flow.family.FamilySignInLink
import io.github.aedev.flow.ui.screens.settings.content.LinkHandling
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PixelLinkPromptTest {
    @Test
    fun `asks once, and only while some addresses are off`() {
        assertThat(shouldAskAboutLinks(seen = false, LinkHandling.Off)).isTrue()
        assertThat(shouldAskAboutLinks(seen = false, LinkHandling.Some(2, 6))).isTrue()
        assertThat(shouldAskAboutLinks(seen = true, LinkHandling.Off)).isFalse()
        assertThat(shouldAskAboutLinks(seen = false, LinkHandling.All)).isFalse()
        assertThat(shouldAskAboutLinks(seen = false, LinkHandling.SystemAsks)).isFalse()
    }

    @Test
    fun `Android finds Pixflow for every kind of YouTube link and the sign-in callback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        listOf(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=90",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ?t=90",
            "https://youtube.com/shorts/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ",
            "https://www.youtube.com/playlist?list=PLabcdef",
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/@handle",
            "pixflow://auth-callback?code=abc",
        ).forEach { link ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(context.packageName)
            val found = context.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.name }
            assertWithMessage(link).that(found).contains("io.github.aedev.flow.MainActivity")
        }
    }

    @Test
    fun `only the sign-in callback is read as one`() {
        assertThat(FamilySignInLink.of(Uri.parse("pixflow://auth-callback?code=abc"))).isEqualTo(FamilySignInLink.Code("abc"))
        assertThat(FamilySignInLink.of(Uri.parse("pixflow://auth-callback?error_description=No")))
            .isEqualTo(FamilySignInLink.Refused("No"))
        assertThat(FamilySignInLink.of(Uri.parse("https://youtu.be/dQw4w9WgXcQ?code=abc"))).isNull()
        assertThat(FamilySignInLink.of(null)).isNull()
    }
}
