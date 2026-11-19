package com.cuotiben.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.ReviewViewModel

@Composable
fun ReviewScreen(viewModel: ReviewViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshIfIdle()
    }

    ScreenContainer(title = stringResource(R.string.tab_review)) {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.finished || state.queue.isEmpty() -> EmptyState(
                title = stringResource(R.string.review_empty_title),
                description = if (state.reviewed > 0) {
                    stringResource(R.string.review_done, state.reviewed)
                } else {
                    stringResource(R.string.review_empty_desc)
                },
                icon = painterResource(R.drawable.ic_tab_review),
            )
            else -> {
                val question = state.queue[state.index]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.review_progress, state.index + 1, state.queue.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearProgressIndicator(
                        progress = {
                            (state.index.toFloat() / state.queue.size).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.image?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = question.stemText,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (state.revealed) {
                                val answer = question.answerText
                                if (!answer.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(R.string.review_answer),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(answer, style = MaterialTheme.typography.bodyMedium)
                                }
                                val analysis = question.analysisText
                                if (!analysis.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(R.string.review_analysis),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(analysis, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    if (!state.revealed) {
                        Button(
                            onClick = viewModel::reveal,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.review_reveal))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.rate(0) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.review_again))
                            }
                            OutlinedButton(
                                onClick = { viewModel.rate(3) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.review_hard))
                            }
                            Button(
                                onClick = { viewModel.rate(5) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.review_good))
                            }
                        }
                    }
                }
            }
        }
    }
}
