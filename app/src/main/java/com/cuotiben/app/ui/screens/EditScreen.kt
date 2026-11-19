package com.cuotiben.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.EditViewModel

@Composable
fun EditScreen(viewModel: EditViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val aiAnalyzing by viewModel.aiAnalyzing.collectAsStateWithLifecycle()
    val aiResult by viewModel.aiResult.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    var confirmingAi by remember { mutableStateOf(false) }

    ScreenContainer(
        title = stringResource(R.string.edit_title),
        actions = {
            if (viewModel.aiConfigured) {
                TextButton(
                    onClick = { confirmingAi = true },
                    enabled = !aiAnalyzing,
                ) {
                    Text(stringResource(R.string.ai_generate))
                }
            }
            TextButton(
                onClick = {
                    viewModel.save()
                    onDone()
                },
                enabled = state.loaded,
            ) {
                Text(stringResource(R.string.edit_save))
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
            OutlinedTextField(
                value = state.stem,
                onValueChange = viewModel::onStemChange,
                label = { Text(stringResource(R.string.edit_stem)) },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.answer,
                onValueChange = viewModel::onAnswerChange,
                label = { Text(stringResource(R.string.edit_answer)) },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.analysis,
                onValueChange = viewModel::onAnalysisChange,
                label = { Text(stringResource(R.string.edit_analysis)) },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
            if (aiAnalyzing) {
                CircularProgressIndicator()
                Text(stringResource(R.string.ai_testing))
            }
            aiError?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    if (confirmingAi) {
        AiConfirmDialog(
            host = viewModel.aiHost,
            preview = state.stem,
            onConfirm = {
                confirmingAi = false
                viewModel.runAiAnalysis()
            },
            onDismiss = { confirmingAi = false },
        )
    }

    aiResult?.let { result ->
        AiResultDialog(
            answer = result.answer,
            analysis = result.analysis,
            onAdopt = viewModel::adoptAi,
            onDismiss = viewModel::dismissAi,
        )
    }
}
