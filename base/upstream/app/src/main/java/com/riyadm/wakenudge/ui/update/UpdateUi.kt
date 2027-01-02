package com.riyadm.wakenudge.ui.update

import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.riyadm.wakenudge.BuildConfig
import com.riyadm.wakenudge.R
import com.riyadm.wakenudge.domain.repository.SettingsRepository
import com.riyadm.wakenudge.engine.RingSessionStore
import com.riyadm.wakenudge.ui.components.SectionTitle
import com.riyadm.wakenudge.ui.components.SettingRow
import com.riyadm.wakenudge.ui.components.SettingsGroup
import com.riyadm.wakenudge.ui.components.SwitchRow
import com.riyadm.wakenudge.ui.theme.Blobs
import com.riyadm.wakenudge.ui.theme.PolygonShape
import com.riyadm.wakenudge.missions.ui.findActivity
import es.koalasan.suite.update.SuiteUpdates
import com.riyadm.wakenudge.update.ReleaseInfo
import com.riyadm.wakenudge.update.UpdateManager
import com.riyadm.wakenudge.update.UpdateStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the About screen's "Updates" section shows. */
data class UpdatesUiState(
    val enabled: Boolean = true,
    /** Epoch millis of the last check GitHub answered; 0 when there has not been one. */
    val lastCheckedAt: Long = 0,
    val status: UpdateStatus = UpdateStatus.Idle,
    val transfer: SuiteUpdates.Transfer = SuiteUpdates.Transfer.Idle,
)

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val manager: UpdateManager,
    settings: SettingsRepository,
    private val ring: RingSessionStore,
) : ViewModel() {

    /** The release to announce. Held back while an alarm rings, so the popup can never get in its way. */
    val prompt: StateFlow<ReleaseInfo?> = combine(manager.prompt, ring.session) { release, session -> release.takeIf { session == null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state: StateFlow<UpdatesUiState> = combine(settings.settings, manager.status, SuiteUpdates.transfer) { s, status, transfer ->
        UpdatesUiState(enabled = s.updateChecksEnabled, lastCheckedAt = s.lastUpdateCheckAt, status = status, transfer = transfer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdatesUiState())

    val ringing: StateFlow<Boolean> = ring.session.map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ring.session.value != null)

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { manager.setEnabled(enabled) }
    }

    fun checkNow() {
        SuiteUpdates.resetTransientState()
        manager.checkNow()
    }

    fun dismissPrompt() = manager.dismissPrompt()

    /** Keep updates away from the ringing alarm screen, even for an explicit download tap. */
    fun mayInstallUpdate(): Boolean = ring.session.value == null

    fun downloadUpdate(context: Context, release: ReleaseInfo) {
        if (!mayInstallUpdate()) {
            Toast.makeText(context, R.string.update_alarm_active, Toast.LENGTH_SHORT).show()
            return
        }
        SuiteUpdates.startDownload(context.applicationContext, "KoalaSan/Auriora", release.version.toString(), canInstall = ::mayInstallUpdate)
    }

    fun cancelDownload() = SuiteUpdates.cancelDownload()

    fun installUpdate(context: Context) {
        if (!mayInstallUpdate()) {
            Toast.makeText(context, R.string.update_alarm_active, Toast.LENGTH_SHORT).show()
            return
        }
        val activity = context.findActivity() ?: return
        SuiteUpdates.installVerified(activity, canInstall = ::mayInstallUpdate)
    }

    fun skip(release: ReleaseInfo) {
        viewModelScope.launch { manager.skip(release) }
    }
}

/** Shows the "Update available" popup when there is something to announce. Lives inside the main app only. */
@Composable
fun UpdatePromptHost() {
    val viewModel: UpdateViewModel = hiltViewModel()
    val release by viewModel.prompt.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ringing by viewModel.ringing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTransfer by rememberSaveable { mutableStateOf(false) }
    release?.let { current ->
        UpdateAvailableDialog(
            release = current,
            installedVersion = BuildConfig.VERSION_NAME,
            onDownload = {
                viewModel.dismissPrompt()
                showTransfer = true
                viewModel.downloadUpdate(context, current)
            },
            onLater = viewModel::dismissPrompt,
            onSkip = { viewModel.skip(current) },
        )
    }
    if (showTransfer && !ringing) {
        BasicAlertDialog(onDismissRequest = { showTransfer = false }) {
            Surface(shape = AlertDialogDefaults.shape, color = AlertDialogDefaults.containerColor) {
                Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.update_section), style = MaterialTheme.typography.headlineSmall)
                    TransferContent(
                        transfer = state.transfer,
                        release = (state.status as? UpdateStatus.Available)?.release,
                        onCancel = viewModel::cancelDownload,
                        onInstall = { viewModel.installUpdate(context) },
                        onRetry = { retry -> viewModel.downloadUpdate(context, retry) },
                    )
                    TextButton(onClick = { showTransfer = false }, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.update_close_panel))
                    }
                }
            }
        }
    }
}

/**
 * The popup: what is available, what you have, a short excerpt of the release notes, and three ways out. The body
 * scrolls so every button stays reachable at the largest font size.
 */
@Composable
fun UpdateAvailableDialog(
    release: ReleaseInfo,
    installedVersion: String,
    onDownload: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val title = stringResource(R.string.update_dialog_title)
    val primary = remember { FocusRequester() }
    // Keyboard and switch users land on the main action; TalkBack still starts from the title.
    LaunchedEffect(Unit) { runCatching { primary.requestFocus() } }

    BasicAlertDialog(onDismissRequest = onLater) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            modifier = Modifier.semantics { paneTitle = title },
        ) {
            Column(Modifier.padding(24.dp)) {
                Box(Modifier.size(56.dp).clip(PolygonShape(Blobs.Sunny)).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = scheme.onPrimaryContainer)
                }
                Text(
                    title, style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 16.dp).semantics { heading() },
                )
                Column(Modifier.weight(1f, fill = false).padding(top = 12.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        stringResource(R.string.update_dialog_body, release.version.toString(), installedVersion),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (release.notes.isNotBlank()) {
                        Text(
                            stringResource(R.string.update_notes_title), style = MaterialTheme.typography.titleSmall, color = scheme.primary,
                            modifier = Modifier.padding(top = 16.dp).semantics { heading() },
                        )
                        Text(
                            release.notes, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.update_skip)) }
                    TextButton(onClick = onLater) { Text(stringResource(R.string.update_later)) }
                    Button(onClick = onDownload, modifier = Modifier.focusRequester(primary)) { Text(stringResource(R.string.update_download)) }
                }
            }
        }
    }
}

/** The "Updates" section of the About screen. */
fun LazyListScope.updatesSection() {
    item {
        val viewModel: UpdateViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current
        UpdatesCard(
            state = state,
            onToggle = viewModel::setEnabled,
            onCheckNow = viewModel::checkNow,
            onDownload = { release -> viewModel.downloadUpdate(context, release) },
            onCancel = viewModel::cancelDownload,
            onInstall = { viewModel.installUpdate(context) },
        )
    }
}

@Composable
internal fun UpdatesCard(
    state: UpdatesUiState,
    onToggle: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onCancel: () -> Unit = {},
    onInstall: () -> Unit = {},
) {
    val context = LocalContext.current
    val status = state.status
    val transferring = state.transfer !is SuiteUpdates.Transfer.Idle &&
        state.transfer !is SuiteUpdates.Transfer.Cancelled &&
        state.transfer !is SuiteUpdates.Transfer.Failed
    val headline = when (status) {
        UpdateStatus.Idle -> stringResource(R.string.update_idle)
        UpdateStatus.Checking -> stringResource(R.string.update_checking)
        UpdateStatus.UpToDate -> stringResource(R.string.update_up_to_date)
        is UpdateStatus.Available -> stringResource(R.string.update_available_row, status.release.version.toString())
        is UpdateStatus.Failed -> stringResource(R.string.update_failed)
    }
    val lastChecked = if (state.lastCheckedAt <= 0) {
        stringResource(R.string.update_never_checked)
    } else {
        val whenText = DateUtils.formatDateTime(
            context, state.lastCheckedAt,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
        )
        stringResource(R.string.update_last_checked, whenText)
    }

    Column {
        SectionTitle(stringResource(R.string.update_section))
        SettingsGroup {
            item { shape ->
                SwitchRow(
                    title = stringResource(R.string.update_switch), subtitle = stringResource(R.string.update_switch_body),
                    checked = state.enabled, onCheckedChange = onToggle, shape = shape,
                )
            }
            item { shape ->
                SettingRow(
                    title = headline,
                    subtitle = stringResource(R.string.update_installed_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE) + "\n" + lastChecked,
                    shape = shape,
                    // The result changes under the user's finger; have TalkBack read it out.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    below = {
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (status is UpdateStatus.Available && status.release.notes.isNotBlank()) {
                                Text(stringResource(R.string.update_notes_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(status.release.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TransferContent(
                                state.transfer, (status as? UpdateStatus.Available)?.release,
                                onCancel, onInstall, onDownload,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilledTonalButton(onClick = onCheckNow, enabled = status != UpdateStatus.Checking && !transferring) {
                                    Text(stringResource(R.string.update_check_now))
                                }
                                if (status is UpdateStatus.Available && state.transfer == SuiteUpdates.Transfer.Idle) {
                                    Button(onClick = { onDownload(status.release) }) { Text(stringResource(R.string.update_download)) }
                                }
                            }
                        }
                    },
                )
            }
            item { shape -> SettingRow(title = stringResource(R.string.update_disclosure_title), subtitle = stringResource(R.string.update_disclosure), shape = shape) }
        }
    }
}


/** Dedicated Settings destination; the same state and controls are also retained in About. */
@Composable
fun UpdatesScreen(onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.update_section)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) } },
        )
    }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        ) { updatesSection() }
    }
}

@Composable
internal fun TransferContent(
    transfer: SuiteUpdates.Transfer,
    release: ReleaseInfo?,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onRetry: (ReleaseInfo) -> Unit,
) {
    val context = LocalContext.current
    val ui = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    when (transfer) {
        SuiteUpdates.Transfer.Idle -> Unit
        SuiteUpdates.Transfer.Resolving -> {
            Text(stringResource(R.string.update_transfer_resolving), modifier = ui)
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
        }
        is SuiteUpdates.Transfer.Downloading -> {
            val progress = (transfer.bytes.toDouble() / transfer.total.coerceAtLeast(1)).coerceIn(0.0, 1.0)
            Text(stringResource(R.string.update_transfer_downloading, transfer.version), style = MaterialTheme.typography.titleSmall)
            LinearProgressIndicator(progress = { progress.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.update_transfer_bytes,
                    Formatter.formatShortFileSize(context, transfer.bytes),
                    Formatter.formatShortFileSize(context, transfer.total), (progress * 100).toInt()),
                modifier = ui, style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
        }
        is SuiteUpdates.Transfer.Verifying -> {
            Text(stringResource(R.string.update_transfer_verifying), modifier = ui)
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
        }
        is SuiteUpdates.Transfer.PreparingInstall -> {
            Text(stringResource(R.string.update_transfer_verifying), modifier = ui)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        is SuiteUpdates.Transfer.Ready -> {
            Text(stringResource(R.string.update_transfer_ready, transfer.version), modifier = ui, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.update_transfer_ready_detail), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onInstall) { Text(stringResource(R.string.update_install)) }
        }
        is SuiteUpdates.Transfer.Failed -> {
            val reason = when (transfer.failure) {
                SuiteUpdates.Failure.CONNECTION -> R.string.update_transfer_connection
                SuiteUpdates.Failure.INVALID -> R.string.update_transfer_integrity
                SuiteUpdates.Failure.SPACE -> R.string.update_transfer_space
                SuiteUpdates.Failure.CHANGED -> R.string.update_transfer_changed
                SuiteUpdates.Failure.ALARM -> R.string.update_alarm_active
                SuiteUpdates.Failure.INSTALLER -> R.string.update_transfer_installer
            }
            Text(stringResource(reason), modifier = ui, color = MaterialTheme.colorScheme.error)
            if (release != null && transfer.failure != SuiteUpdates.Failure.CHANGED) {
                Button(onClick = { onRetry(release) }) { Text(stringResource(R.string.update_retry)) }
            }
        }
        SuiteUpdates.Transfer.Cancelled -> {
            Text(stringResource(R.string.update_transfer_cancelled), modifier = ui)
            if (release != null) Button(onClick = { onRetry(release) }) { Text(stringResource(R.string.update_retry)) }
        }
    }
}
