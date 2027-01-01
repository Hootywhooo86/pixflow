package io.github.aedev.flow.branding

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.BuildConfig
import io.github.aedev.flow.R
import io.github.aedev.flow.util.AppIcons
import io.github.aedev.flow.util.LauncherIcon
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

/** What the build puts over Flow's own resources and manifest: the name, the application id and the icons. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class PixflowBrandingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun inLanguage(tag: String): Context =
        context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) })

    /** The drawables an adaptive icon is made of, by layer. */
    private fun layers(icon: LauncherIcon): Map<String, Int> {
        val parser = context.resources.getXml(icon.iconRes)
        val layers = mutableMapOf<String, Int>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.depth == 2) {
                layers[parser.name] = parser.getAttributeResourceValue(ANDROID_NS, "drawable", 0)
            }
        }
        return layers
    }

    @Test
    fun `the app is called Pixflow in every language`() {
        val names = BuildConfig.APP_LANGUAGE_TAGS.split(',').associateWith { inLanguage(it).getString(R.string.app_name) }

        assertThat(names.filterValues { it != "Pixflow" }).isEmpty()
        assertThat(context.getString(R.string.app_launcher_name)).startsWith("Pixflow")
        assertThat(context.getString(R.string.app_name_uppercase)).isEqualTo("PIXFLOW")
        assertThat(inLanguage("de").getString(R.string.crash_title)).contains("Pixflow")
    }

    @Test
    fun `no text in any language names Flow`() {
        val flow =
            Regex("""(?<![A-Za-z0-9_])(Flow|FLOW)(?![A-Za-z0-9])|flow-tube|A-EDev|(?<![\p{L}\p{M}])(ফ্লো|ஃப்ளோ|فلو|फ्लो)(?![\p{L}\p{M}])""")
        val strings =
            R.string::class.java.fields
                .filter { it.type == Int::class.javaPrimitiveType }
                .associate { it.name to it.getInt(null) }
        val left =
            (BuildConfig.APP_LANGUAGE_TAGS.split(',') + "en").flatMap { tag ->
                val resources = inLanguage(tag).resources
                strings.filterValues { flow.containsMatchIn(resources.getText(it)) }.keys.map { "$tag $it" }
            }

        assertThat(left).isEmpty()
        assertThat(
            context.getString(R.string.downloads_recover_body),
        ).startsWith("Pixflow saves downloads in Download/Pixflow and Music/Pixflow.")
        assertThat(context.getString(R.string.deep_flow_long_press_hint))
            .isEqualTo("Long-press the Pixflow logo or name on Home to switch Deep Focus")
    }

    @Test
    fun `the change log is Pixflow's and covers this version`() {
        val notes =
            context.assets
                .list("changelog")
                .orEmpty()
                .toList()

        assertThat(notes).contains("v${BuildConfig.VERSION_NAME.substringBefore('-')}.txt")
        notes.forEach { name ->
            assertThat(
                context.assets
                    .open("changelog/$name")
                    .bufferedReader()
                    .readText(),
            ).startsWith("PIXFLOW CHANGE LOG")
        }
    }

    @Test
    fun `the notices still credit the original project`() {
        val notices =
            context.assets
                .open("licenses/notices.txt")
                .bufferedReader()
                .readText()

        assertThat(notices).contains("Flow Android Client (https://github.com/Flow-Tube/Flow)")
        assertThat(notices).contains("A-EDev and contributors")
    }

    @Test
    fun `aliases, providers and the application id fit together`() {
        assertThat(BuildConfig.APPLICATION_ID).startsWith("com.hootywhooo.pixflow")
        assertThat(context.packageName).isEqualTo(BuildConfig.APPLICATION_ID)
        AppIcons.ALL_SUFFIXES.forEach { suffix ->
            val component = ComponentName(context.packageName, AppIcons.NAMESPACE + suffix)
            assertThat(context.packageManager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)).isNotNull()
        }
        val authorities =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PROVIDERS)
                .providers
                .orEmpty()
                .map { it.authority }
        assertThat(authorities).isNotEmpty()
        assertThat(authorities.filterNot { it.startsWith(context.packageName + ".") }).isEmpty()
    }

    @Test
    fun `every launcher icon draws the Pixflow mark`() {
        val mark = context.resources.getIdentifier("pix_icon_monochrome", "drawable", context.packageName)

        assertThat(AppIcons.ALL.filterNot { icon -> layers(icon)["monochrome"].let { it != null && it == mark && it != 0 } }).isEmpty()
    }

    @Test
    fun `the picker offers the default icon and no two alike`() {
        val offered = AppIcons.ALL.filter { it.inPicker }

        assertThat(offered.map { it.suffix }).contains(AppIcons.DEFAULT_SUFFIX)
        assertThat(offered.map { layers(it)["foreground"] }).containsNoDuplicates()
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
