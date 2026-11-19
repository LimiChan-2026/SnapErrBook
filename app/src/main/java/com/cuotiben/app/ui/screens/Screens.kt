package com.cuotiben.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.BuildConfig
import com.cuotiben.app.R
import com.cuotiben.app.draft.DraftSessionStore
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.ScanUiState
import com.cuotiben.app.ui.viewmodel.ScanViewModel
import com.cuotiben.app.ui.viewmodel.SettingsViewModel

@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    onSaved: () -> Unit,
    onNeedsCrop: () -> Unit,
    onOpenCamera: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resumable by viewModel.resumable.collectAsStateWithLifecycle()
    val resumeCount = remember(resumable) {
        resumable?.rawJson?.let {
            runCatching { DraftSessionStore.draftsFromJson(it).size }.getOrDefault(0)
        } ?: 0
    }

    LaunchedEffect(Unit) {
        viewModel.refreshResumable()
    }

    LaunchedEffect(state) {
        when (state) {
            is ScanUiState.Done -> {
                viewModel.reset()
                onSaved()
            }
            is ScanUiState.NeedsCrop -> {
                viewModel.reset()
                onNeedsCrop()
            }
            else -> Unit
        }
    }

    ScreenContainer(title = stringResource(R.string.tab_scan)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyState(
                title = stringResource(R.string.scan_empty_title),
                description = stringResource(R.string.scan_empty_desc),
                icon = painterResource(R.drawable.ic_tab_scan),
                modifier = Modifier.weight(1f, fill = false),
                action = {
                    val picker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.PickVisualMedia(),
                    ) { uri -> if (uri != null) viewModel.scanUri(uri) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(
                            onClick = onOpenCamera,
                            enabled = state !is ScanUiState.Working,
                        ) {
                            Text(stringResource(R.string.scan_camera_button))
                        }
                        OutlinedButton(
                            onClick = {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = state !is ScanUiState.Working,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Text(stringResource(R.string.scan_import_button))
                        }
                        TextButton(
                            onClick = viewModel::scanBuiltInSample,
                            enabled = state !is ScanUiState.Working,
                        ) {
                            Text(stringResource(R.string.scan_sample_button))
                        }
                        if (resumable != null) {
                            TextButton(onClick = viewModel::resumeDraft) {
                                Text(stringResource(R.string.scan_resume, resumeCount))
                            }
                        }
                    }
                },
            )
            when (val s = state) {
                ScanUiState.Working -> {
                    CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp))
                    Text(
                        text = stringResource(R.string.scan_working),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                is ScanUiState.Failed -> Text(
                    text = stringResource(R.string.scan_failed, s.message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 24.dp),
                )
                else -> Unit
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenSubjects: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenProbe: () -> Unit = {},
) {
    val seeded by viewModel.seeded.collectAsStateWithLifecycle()
    val reminderEnabled by viewModel.reminderEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (reminderEnabled &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val onReminderToggle: (Boolean) -> Unit = { enabled ->
        viewModel.setReminderEnabled(enabled)
        if (enabled &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ScreenContainer(title = stringResource(R.string.tab_settings)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsGroup(title = stringResource(R.string.settings_group_data)) {
                SettingsRow(
                    title = stringResource(R.string.settings_subjects),
                    subtitle = stringResource(R.string.settings_subjects_desc),
                    onClick = onOpenSubjects,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_tags),
                    subtitle = stringResource(R.string.settings_tags_desc),
                    onClick = onOpenTags,
                )
                SettingsRow(
                    title = stringResource(R.string.backup_title),
                    subtitle = stringResource(R.string.settings_backup_desc),
                    onClick = onOpenBackup,
                )
                SettingsRow(
                    title = stringResource(R.string.trash_title),
                    subtitle = stringResource(R.string.settings_backup_desc),
                    onClick = onOpenTrash,
                )
            }
            SettingsGroup(title = stringResource(R.string.settings_group_review)) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_reminder)) },
                    supportingContent = { Text(stringResource(R.string.settings_reminder_desc)) },
                    trailingContent = {
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = onReminderToggle,
                        )
                    },
                )
            }
            SettingsGroup(title = stringResource(R.string.settings_group_output)) {
                SettingsRow(
                    title = stringResource(R.string.settings_print),
                    subtitle = stringResource(R.string.settings_print_desc),
                    onClick = onOpenExport,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_ai),
                    subtitle = stringResource(R.string.settings_ai_desc),
                    onClick = onOpenAi,
                )
            }
            if (BuildConfig.DEBUG) {
                SettingsGroup(title = stringResource(R.string.settings_dev)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_seed),
                        subtitle = if (seeded) stringResource(R.string.settings_seeded) else "",
                        onClick = { viewModel.seedDebugData(1000) },
                    )
                    SettingsRow(
                        title = stringResource(R.string.probe_title),
                        subtitle = "",
                        onClick = onOpenProbe,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_version, "1.0"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, onClick: (() -> Unit)? = null) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = if (subtitle.isNotBlank()) {
            { Text(subtitle) }
        } else {
            null
        },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}
