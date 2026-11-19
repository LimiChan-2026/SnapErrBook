package com.cuotiben.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.SubjectsViewModel
import com.cuotiben.app.ui.viewmodel.TagsViewModel
import com.cuotiben.app.ui.viewmodel.TrashViewModel
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.Tag

@Composable
fun SubjectsScreen(viewModel: SubjectsViewModel) {
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Subject?>(null) }

    ScreenContainer(
        title = stringResource(R.string.manage_subjects_title),
        actions = {
            TextButton(onClick = { adding = true }) {
                Text(stringResource(R.string.manage_add))
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(subjects, key = { it.id }) { subject ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { renaming = subject }) {
                            Text(subject.name)
                        }
                        TextButton(onClick = { viewModel.delete(subject) }) {
                            Text(
                                text = stringResource(R.string.manage_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        NameDialog(
            title = stringResource(R.string.manage_subjects_title),
            initial = "",
            onDismiss = { adding = false },
            onConfirm = {
                viewModel.add(it)
                adding = false
            },
        )
    }
    renaming?.let { subject ->
        NameDialog(
            title = stringResource(R.string.manage_subjects_title),
            initial = subject.name,
            onDismiss = { renaming = null },
            onConfirm = {
                viewModel.rename(subject, it)
                renaming = null
            },
        )
    }
}

@Composable
fun TagsScreen(viewModel: TagsViewModel) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    ScreenContainer(
        title = stringResource(R.string.manage_tags_title),
        actions = {
            TextButton(onClick = { adding = true }) {
                Text(stringResource(R.string.manage_add))
            }
        },
    ) {
        if (tags.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.manage_tags_title),
                description = stringResource(R.string.settings_tags_desc),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tags, key = { it.id }) { tag: Tag ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ListItem(headlineContent = { Text(tag.name) })
                            TextButton(onClick = { viewModel.delete(tag) }) {
                                Text(
                                    text = stringResource(R.string.manage_delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        NameDialog(
            title = stringResource(R.string.manage_tags_title),
            initial = "",
            onDismiss = { adding = false },
            onConfirm = {
                viewModel.add(it)
                adding = false
            },
        )
    }
}

@Composable
fun TrashScreen(viewModel: TrashViewModel) {
    val trashed by viewModel.trashed.collectAsStateWithLifecycle()

    ScreenContainer(
        title = stringResource(R.string.trash_title),
        actions = {
            TextButton(onClick = viewModel::purgeAll, enabled = trashed.isNotEmpty()) {
                Text(stringResource(R.string.trash_purge_all))
            }
        },
    ) {
        if (trashed.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.trash_empty),
                description = stringResource(R.string.trash_purge_all),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(trashed, key = { it.id }) { question ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = question.stemText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.restore(question.id) }) {
                                    Text(stringResource(R.string.trash_restore))
                                }
                                TextButton(onClick = { viewModel.purge(question.id) }) {
                                    Text(
                                        text = stringResource(R.string.trash_purge),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(stringResource(R.string.manage_name_hint)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
