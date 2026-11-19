package com.cuotiben.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

    ScreenContainer(
        title = stringResource(R.string.edit_title),
        actions = {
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
        }
    }
}
