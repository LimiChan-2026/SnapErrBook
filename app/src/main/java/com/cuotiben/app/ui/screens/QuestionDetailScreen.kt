package com.cuotiben.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.QuestionDetailViewModel

@Composable
fun QuestionDetailScreen(
    viewModel: QuestionDetailViewModel,
    onClosed: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.closed) {
        if (state.closed) onClosed()
    }

    ScreenContainer(
        title = stringResource(R.string.detail_title),
        actions = {
            TextButton(onClick = viewModel::toggleStar, enabled = state.loaded) {
                Text(
                    if (state.question?.starred == true) {
                        stringResource(R.string.detail_unstar)
                    } else {
                        stringResource(R.string.detail_star)
                    },
                )
            }
            TextButton(
                onClick = {
                    viewModel.save()
                    onClosed()
                },
                enabled = state.loaded,
            ) {
                Text(stringResource(R.string.detail_save))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.image?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            OutlinedTextField(
                value = state.stem,
                onValueChange = viewModel::onStemChange,
                label = { Text(stringResource(R.string.edit_stem)) },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.answer,
                onValueChange = viewModel::onAnswerChange,
                label = { Text(stringResource(R.string.edit_answer)) },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.analysis,
                onValueChange = viewModel::onAnalysisChange,
                label = { Text(stringResource(R.string.edit_analysis)) },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.allTags.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.detail_tags),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.allTags.forEach { tag ->
                        FilterChip(
                            selected = state.tags.any { it.id == tag.id },
                            onClick = { viewModel.toggleTag(tag) },
                            label = { Text(tag.name) },
                        )
                    }
                }
            }
            TextButton(onClick = viewModel::delete) {
                Text(
                    text = stringResource(R.string.detail_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
