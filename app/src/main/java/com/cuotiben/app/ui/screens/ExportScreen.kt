package com.cuotiben.app.ui.screens

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.export.PdfPrintAdapter
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.ExportGroup
import com.cuotiben.app.ui.viewmodel.ExportViewModel
import com.cuotiben.domain.model.Question
import java.io.File

@Composable
fun ExportScreen(viewModel: ExportViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ScreenContainer(title = stringResource(R.string.export_title)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.export_selected_count, state.selectedCount, state.count),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = viewModel::toggleSelectAll,
                    enabled = state.groups.isNotEmpty() && !state.working,
                ) {
                    Text(
                        stringResource(
                            if (state.allSelected) R.string.export_unselect_all else R.string.selection_select_all,
                        ),
                    )
                }
            }
            if (state.groups.isEmpty()) {
                Text(
                    text = stringResource(R.string.export_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.groups.forEach { group ->
                        item(key = "subject-${group.subjectId}") {
                            SubjectHeaderRow(
                                group = group,
                                selectedCount = group.questions.count { it.id in state.selectedIds },
                                expanded = group.subjectId in state.expandedSubjectIds,
                                enabled = !state.working,
                                onToggle = { viewModel.toggleSubjectExpanded(group.subjectId) },
                            )
                        }
                        if (group.subjectId in state.expandedSubjectIds) {
                            items(group.questions, key = { "question-${it.id}" }) { question ->
                                SelectableQuestionRow(
                                    question = question,
                                    checked = question.id in state.selectedIds,
                                    enabled = !state.working,
                                    onToggle = { viewModel.toggleSelection(question.id) },
                                )
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.export_columns),
                    modifier = Modifier.padding(top = 12.dp),
                )
                FilterChip(
                    selected = state.columns == 1,
                    onClick = { viewModel.setColumns(1) },
                    label = { Text("1") },
                )
                FilterChip(
                    selected = state.columns == 2,
                    onClick = { viewModel.setColumns(2) },
                    label = { Text("2") },
                )
            }
            Button(
                onClick = { viewModel.exportPdf { file -> sharePdf(context, file) } },
                enabled = !state.working && state.selectedCount > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.export_share))
            }
            OutlinedButton(
                onClick = { viewModel.exportPdf { file -> printPdf(context, file) } },
                enabled = !state.working && state.selectedCount > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.export_print))
            }
            if (state.working) {
                CircularProgressIndicator()
                Text(stringResource(R.string.export_working))
            }
            state.file?.let { file ->
                Text(
                    text = stringResource(R.string.export_done, file.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.error?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SubjectHeaderRow(
    group: ExportGroup,
    selectedCount: Int,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (expanded) "▾" else "▸",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        group.colorArgb?.let { argb ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(argb)),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = group.subjectName ?: stringResource(R.string.export_uncategorized),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.export_group_summary, selectedCount, group.questions.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SelectableQuestionRow(
    question: Question,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            enabled = enabled,
        )
        Text(
            text = question.stemText.ifBlank { stringResource(R.string.export_untitled) },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "分享 PDF"))
}

private fun printPdf(context: Context, file: File) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val adapter = PdfPrintAdapter(file, "错题本")
    printManager.print(
        "错题本",
        adapter,
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build(),
    )
}
