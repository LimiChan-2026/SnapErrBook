package com.cuotiben.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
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
import com.cuotiben.app.ui.components.SelectionActionBar
import com.cuotiben.app.ui.viewmodel.QuestionsViewModel
import com.cuotiben.domain.model.Question
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun QuestionsScreen(
    viewModel: QuestionsViewModel,
    onOpenQuestion: (Long) -> Unit,
) {
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val filter by viewModel.filterState.collectAsStateWithLifecycle()
    val selecting by viewModel.selecting.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()

    ScreenContainer(
        title = stringResource(R.string.tab_questions),
        actions = {
            if (!selecting) {
                TextButton(onClick = viewModel::enterSelection, enabled = questions.isNotEmpty()) {
                    Text(stringResource(R.string.selection_enter))
                }
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selecting) {
                SelectionActionBar(
                    count = selectedIds.size,
                    onSelectAll = viewModel::selectAllVisible,
                    onCancel = viewModel::clearSelection,
                    actions = listOf(
                        stringResource(R.string.selection_delete) to viewModel::deleteSelected,
                    ),
                )
            }
            OutlinedTextField(
                value = filter.keyword,
                onValueChange = viewModel::onKeywordChange,
                placeholder = { Text(stringResource(R.string.questions_search_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filter.subjectId == null,
                    onClick = { viewModel.onSubjectSelect(null) },
                    label = { Text(stringResource(R.string.questions_all)) },
                )
                subjects.forEach { subject ->
                    FilterChip(
                        selected = filter.subjectId == subject.id,
                        onClick = { viewModel.onSubjectSelect(subject.id) },
                        label = { Text(subject.name) },
                    )
                }
            }
            if (questions.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.questions_empty_title),
                    description = stringResource(R.string.questions_empty_desc),
                    icon = painterResource(R.drawable.ic_tab_questions),
                )
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(listState, questions.size) {
                    snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                        .distinctUntilChanged()
                        .collect { last ->
                            if (last >= 0 && questions.isNotEmpty() && last >= questions.size - 3) {
                                viewModel.loadMore()
                            }
                        }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(questions, key = { it.id }) { question ->
                        QuestionCard(
                            question = question,
                            selecting = selecting,
                            selected = question.id in selectedIds,
                            onClick = { if (selecting) viewModel.toggleSelection(question.id) else onOpenQuestion(question.id) },
                            onLongClick = { viewModel.toggleSelection(question.id) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuestionCard(
    question: Question,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
            }
            Column(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = question.stemText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = formatDate(question.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (question.starred) {
                    Text(
                        text = "★",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = "熟练度 ${question.mastery}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }
        }
    }
}

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

internal fun formatDate(epochMs: Long): String = dateFormatter.format(Instant.ofEpochMilli(epochMs))
