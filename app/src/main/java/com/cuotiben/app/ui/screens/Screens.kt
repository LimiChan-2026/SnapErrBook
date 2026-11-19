package com.cuotiben.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.QuestionsViewModel
import com.cuotiben.app.ui.viewmodel.ScanUiState
import com.cuotiben.app.ui.viewmodel.ScanViewModel
import com.cuotiben.domain.model.Question
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
            runCatching { com.cuotiben.app.draft.DraftSessionStore.draftsFromJson(it).size }.getOrDefault(0)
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
            modifier = Modifier.fillMaxSize().padding(32.dp),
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
fun QuestionsScreen(viewModel: QuestionsViewModel) {
    val questions by viewModel.questions.collectAsStateWithLifecycle()

    ScreenContainer(title = stringResource(R.string.tab_questions)) {
        if (questions.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.questions_empty_title),
                description = stringResource(R.string.questions_empty_desc),
                icon = painterResource(R.drawable.ic_tab_questions),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(questions, key = { it.id }) { question -> QuestionCard(question) }
            }
        }
    }
}

@Composable
private fun QuestionCard(question: Question) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = question.stemText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatTime(question.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

private fun formatTime(epochMs: Long): String =
    timeFormatter.format(Instant.ofEpochMilli(epochMs))

@Composable
fun ReviewScreen() {
    ScreenContainer(title = stringResource(R.string.tab_review)) {
        EmptyState(
            title = stringResource(R.string.review_empty_title),
            description = stringResource(R.string.review_empty_desc),
            icon = painterResource(R.drawable.ic_tab_review),
        )
    }
}

@Composable
fun SettingsScreen() {
    ScreenContainer(title = stringResource(R.string.tab_settings)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsGroup(title = stringResource(R.string.settings_group_data)) {
                SettingsRow(stringResource(R.string.settings_subjects), stringResource(R.string.settings_subjects_desc))
                SettingsRow(stringResource(R.string.settings_tags), stringResource(R.string.settings_tags_desc))
                SettingsRow(stringResource(R.string.settings_backup), stringResource(R.string.settings_backup_desc))
            }
            SettingsGroup(title = stringResource(R.string.settings_group_output)) {
                SettingsRow(stringResource(R.string.settings_print), stringResource(R.string.settings_print_desc))
                SettingsRow(stringResource(R.string.settings_ai), stringResource(R.string.settings_ai_desc))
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
private fun SettingsRow(title: String, subtitle: String) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
    )
}
