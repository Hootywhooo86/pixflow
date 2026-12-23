package io.github.aedev.flow.family

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingsGroupScope
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.shared.FlowAlertDialog
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.FlowSwitchRow
import io.github.aedev.flow.ui.pixel.TextButton
import io.github.aedev.flow.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

internal enum class FamilyDialog { SIGN_IN, SIGN_UP, SIGN_OUT, DELETE }

/** What the open dialog is doing. */
internal data class FamilyFormState(
    val working: Boolean = false,
    val error: String? = null,
)

/** One message for the snackbar: a text of the app's, or the server's own words. */
internal sealed interface FamilyMessage {
    data object ConfirmEmail : FamilyMessage

    data class Text(
        val text: String,
    ) : FamilyMessage
}

@HiltViewModel
internal class FamilyAccountViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val account: FamilyAccount,
        private val options: FamilyOptions,
    ) : SettingsViewModel() {
        val email = account.email.asState(null)
        val settings = options.settings.asState(FamilySettings())

        private val _providers = MutableStateFlow(emptySet<FamilyProvider>())
        val providers: StateFlow<Set<FamilyProvider>> = _providers.asStateFlow()

        private val _form = MutableStateFlow(FamilyFormState())
        val form: StateFlow<FamilyFormState> = _form.asStateFlow()

        private val _dialog = MutableStateFlow<FamilyDialog?>(null)
        val dialog: StateFlow<FamilyDialog?> = _dialog.asStateFlow()

        private val _messages = Channel<FamilyMessage>(Channel.BUFFERED)
        val messages = _messages.receiveAsFlow()

        init {
            // Offline there is nothing to offer; email still shows.
            viewModelScope.launch { runCatching { account.providers() }.onSuccess { _providers.value = it } }
        }

        fun open(dialog: FamilyDialog?) {
            _form.value = FamilyFormState()
            _dialog.value = dialog
        }

        fun signIn(
            email: String,
            password: String,
        ) = run {
            account.signIn(email, password)
            FamilyWorker.syncNow(context)
        }

        fun signUp(
            email: String,
            password: String,
        ) = run {
            if (account.signUp(email, password)) FamilyWorker.syncNow(context) else _messages.send(FamilyMessage.ConfirmEmail)
        }

        fun setSync(on: Boolean) {
            viewModelScope.launch {
                options.setSync(on)
                if (on) FamilyWorker.syncNow(context)
            }
        }

        fun setTimeline(on: Boolean) {
            viewModelScope.launch { options.setTimeline(on) }
        }

        fun syncNow() {
            FamilyWorker.syncNow(context)
        }

        fun signOut() = run { account.signOut() }

        fun delete() = run { account.delete() }

        fun openProvider(
            provider: FamilyProvider,
            context: Context,
        ) {
            viewModelScope.launch {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(account.startProviderSignIn(provider)))) }
                    .onFailure { _messages.send(FamilyMessage.Text(it.message.orEmpty())) }
            }
        }

        private fun run(action: suspend () -> Unit) {
            if (_form.value.working) return
            _form.value = FamilyFormState(working = true)
            viewModelScope.launch {
                try {
                    action()
                    open(null)
                } catch (e: FamilyException) {
                    _form.value = FamilyFormState(error = e.message)
                }
            }
        }
    }

/** Settings > 128bit account. */
@Composable
internal fun FamilyAccountScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    viewModel: FamilyAccountViewModel = hiltViewModel(),
) {
    val email by viewModel.email.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncStatus = syncStatus(settings)
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val confirmEmail = stringResource(R.string.family_confirm_email)
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(if (it is FamilyMessage.Text) it.text else confirmEmail) }
    }

    SettingsPage(
        title = stringResource(R.string.family_title),
        onBack = onBack,
        highlight = highlight,
        snackbarHostState = snackbar,
    ) {
        if (email != null) {
            group(key = "family.together", header = R.string.family_together, footer = R.string.family_sync_note) {
                toggle("family.sync", R.string.family_sync, R.string.family_sync_body, settings.sync, viewModel::setSync)
                if (settings.sync) {
                    action(
                        "family.sync_now",
                        R.string.family_sync_now,
                        Icons.Outlined.Sync,
                        syncStatus,
                    ) { viewModel.syncNow() }
                }
                toggle(
                    "family.timeline",
                    R.string.family_timeline,
                    R.string.family_timeline_body,
                    settings.timeline,
                    viewModel::setTimeline,
                )
            }
            group(key = "family.account", header = R.string.family_signed_in, footer = R.string.family_note) {
                action("family.sign_out", R.string.family_sign_out, Icons.Outlined.Person, email) { viewModel.open(FamilyDialog.SIGN_OUT) }
                action("family.delete", R.string.family_delete, Icons.Outlined.DeleteForever) { viewModel.open(FamilyDialog.DELETE) }
            }
        } else {
            group(key = "family.account", header = R.string.family_signed_out, footer = R.string.family_note) {
                providers.sorted().forEach { provider ->
                    val title = if (provider == FamilyProvider.GOOGLE) R.string.family_google else R.string.family_apple
                    action("family.${provider.id}", title, Icons.Outlined.Public) { viewModel.openProvider(provider, context) }
                }
                action("family.sign_in", R.string.family_sign_in_email, Icons.Outlined.Email) { viewModel.open(FamilyDialog.SIGN_IN) }
                action("family.sign_up", R.string.family_sign_up, Icons.Outlined.PersonAdd) { viewModel.open(FamilyDialog.SIGN_UP) }
            }
        }
    }

    val dismiss = { viewModel.open(null) }
    when (dialog) {
        FamilyDialog.SIGN_IN -> CredentialsDialog(R.string.family_sign_in, form, viewModel::signIn, dismiss)
        FamilyDialog.SIGN_UP -> CredentialsDialog(R.string.family_sign_up, form, viewModel::signUp, dismiss)
        FamilyDialog.SIGN_OUT -> ConfirmDialog(R.string.family_sign_out, R.string.family_sign_out_body, form, viewModel::signOut, dismiss)
        FamilyDialog.DELETE -> ConfirmDialog(R.string.family_delete, R.string.family_delete_body, form, viewModel::delete, dismiss)
        null -> Unit
    }
}

@Composable
private fun syncStatus(settings: FamilySettings): String =
    settings.lastError
        ?: if (settings.lastSyncAt > 0) {
            stringResource(R.string.family_synced, DateUtils.getRelativeTimeSpanString(settings.lastSyncAt).toString())
        } else {
            stringResource(R.string.family_not_synced)
        }

private fun SettingsGroupScope.toggle(
    key: String,
    title: Int,
    body: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) = row(key) { shape ->
    FlowSwitchRow(
        title = stringResource(title),
        supportingText = stringResource(body),
        checked = checked,
        onCheckedChange = onChange,
        shape = shape,
    )
}

private fun SettingsGroupScope.action(
    key: String,
    title: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    supportingText: String? = null,
    onClick: () -> Unit,
) = row(key) { shape ->
    FlowNavRow(
        title = stringResource(title),
        supportingText = supportingText,
        leadingIcon = icon,
        showChevron = false,
        shape = shape,
        onClick = onClick,
    )
}

@Composable
private fun CredentialsDialog(
    title: Int,
    form: FamilyFormState,
    onSubmit: (email: String, password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    // Not saveable: a password has no business in the saved instance state.
    var password by remember { mutableStateOf("") }
    val creating = title == R.string.family_sign_up
    FlowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.family_email)) },
                    singleLine = true,
                    enabled = !form.working,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.family_password)) },
                    singleLine = true,
                    enabled = !form.working,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = form.error ?: stringResource(if (creating) R.string.family_sign_up_note else R.string.family_sign_in_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (form.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(email, password) },
                enabled = !form.working && email.isNotBlank() && password.isNotEmpty(),
            ) { Text(stringResource(title)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) } },
    )
}

@Composable
private fun ConfirmDialog(
    title: Int,
    body: Int,
    form: FamilyFormState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    FlowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(body))
                form.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = !form.working) { Text(stringResource(title)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) } },
    )
}
