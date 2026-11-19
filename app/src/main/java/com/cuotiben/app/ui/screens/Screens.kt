package com.cuotiben.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer

@Composable
fun ScanScreen() {
    ScreenContainer(title = stringResource(R.string.tab_scan)) {
        EmptyState(
            title = stringResource(R.string.scan_empty_title),
            description = stringResource(R.string.scan_empty_desc),
            icon = painterResource(R.drawable.ic_tab_scan),
        )
    }
}

@Composable
fun QuestionsScreen() {
    ScreenContainer(title = stringResource(R.string.tab_questions)) {
        EmptyState(
            title = stringResource(R.string.questions_empty_title),
            description = stringResource(R.string.questions_empty_desc),
            icon = painterResource(R.drawable.ic_tab_questions),
        )
    }
}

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
