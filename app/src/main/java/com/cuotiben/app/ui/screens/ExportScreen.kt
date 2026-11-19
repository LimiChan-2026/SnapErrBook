package com.cuotiben.app.ui.screens

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.export.PdfPrintAdapter
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.ExportViewModel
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
            Text(
                text = stringResource(R.string.export_count, state.count),
                style = MaterialTheme.typography.bodyLarge,
            )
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
                enabled = !state.working && state.count > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.export_share))
            }
            OutlinedButton(
                onClick = { viewModel.exportPdf { file -> printPdf(context, file) } },
                enabled = !state.working && state.count > 0,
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
