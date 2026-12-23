package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.devicePreferencesDataStore
import io.github.aedev.flow.ui.components.shared.FlowAlertDialog
import io.github.aedev.flow.ui.screens.settings.content.LinkHandling
import io.github.aedev.flow.ui.screens.settings.content.linkHandlingLabel
import io.github.aedev.flow.ui.screens.settings.content.openLinkSettings
import io.github.aedev.flow.ui.screens.settings.content.readLinkHandling
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val PROMPT_SEEN = booleanPreferencesKey("pixel_link_prompt_seen")

/** Only worth asking where Android keeps a choice per address and some are still off. */
internal fun shouldAskAboutLinks(
    seen: Boolean,
    handling: LinkHandling,
): Boolean = !seen && (handling == LinkHandling.Off || handling is LinkHandling.Some)

/**
 * Asks once to make Pixflow the app YouTube links open in. Android lets only the owner of an address turn that on by
 * itself, so this explains the switch and opens its page; back from there it shows how many addresses are on.
 * [enabled] holds it back while something else has the screen.
 */
@Composable
internal fun PixelLinkPrompt(enabled: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shown by rememberSaveable { mutableStateOf(false) }
    var handling by remember { mutableStateOf(readLinkHandling(context)) }
    LifecycleResumeEffect(context) {
        handling = readLinkHandling(context)
        onPauseOrDispose { }
    }
    LaunchedEffect(enabled) {
        if (!enabled || shown) return@LaunchedEffect
        val seen = context.devicePreferencesDataStore.data.first()[PROMPT_SEEN] ?: false
        if (shouldAskAboutLinks(seen, handling)) shown = true
    }
    if (!shown || !enabled) return

    val close: () -> Unit = {
        shown = false
        scope.launch { context.devicePreferencesDataStore.edit { it[PROMPT_SEEN] = true } }
    }
    val done = handling == LinkHandling.All
    FlowAlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(if (done) R.string.pixel_links_done_title else R.string.pixel_links_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (done) R.string.pixel_links_done_body else R.string.pixel_links_body))
                Text(linkHandlingLabel(handling), color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {
            Button(onClick = { if (done) close() else openLinkSettings(context) }) {
                Text(stringResource(if (done) R.string.pixel_links_done else R.string.pixel_links_open))
            }
        },
        dismissButton =
            if (done) null else ({ TextButton(onClick = close) { Text(stringResource(R.string.pixel_links_later)) } }),
    )
}
