package io.github.aedev.flow.widget.core.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProviders
import androidx.glance.unit.ColorProvider
import io.github.aedev.flow.R

/**
 * Theme wrapper for all Flow widgets. [colors] comes from [widgetColorsFlow], so every
 * widget renders in the exact palette the user selected in the app.
 */
@Composable
fun FlowGlanceTheme(
    colors: ColorProviders,
    content: @Composable () -> Unit,
) {
    GlanceTheme(colors = colors, content = content)
}

/**
 * Standard root surface for every Flow widget: a pixel panel in the theme's surface color. The
 * 1dp radius on Android 12+ marks it as clipped already, so the launcher doesn't round it again.
 * Pass a container color to make the whole widget a tonal block (e.g. the recognizer tile).
 */
@Composable
fun GlanceModifier.widgetSurface(color: ColorProvider = GlanceTheme.colors.widgetBackground): GlanceModifier {
    val withBackground =
        this
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.pixel_widget_panel), colorFilter = ColorFilter.tint(color))
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        withBackground.cornerRadius(1.dp)
    } else {
        withBackground
    }
}
