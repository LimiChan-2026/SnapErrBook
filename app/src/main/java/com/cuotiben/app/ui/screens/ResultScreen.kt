package com.cuotiben.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.draft.DraftEditor
import com.cuotiben.app.draft.DraftItem
import com.cuotiben.app.image.cropToThumb
import com.cuotiben.app.ui.components.EmptyState
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.ResultViewModel
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun ResultScreen(
    viewModel: ResultViewModel,
    onSaved: () -> Unit,
    onEdit: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    ScreenContainer(
        title = stringResource(R.string.result_title),
        actions = {
            TextButton(
                onClick = viewModel::saveAll,
                enabled = !state.saving && state.drafts.isNotEmpty(),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.result_save))
                }
            }
        },
    ) {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.drafts.isEmpty() -> EmptyState(
                title = stringResource(R.string.result_empty),
                description = state.error ?: stringResource(R.string.crop_hint),
            )
            else -> Column(modifier = Modifier.fillMaxSize()) {
                state.pageBitmap?.let { bitmap ->
                    PagePreview(
                        bitmap = bitmap,
                        drafts = state.drafts,
                        onBoundaryMove = viewModel::moveBoundary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                state.error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.result_boundary_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                if (state.subjects.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.subjects, key = { it.id }) { subject ->
                            FilterChip(
                                selected = subject.id == state.selectedSubjectId,
                                onClick = { viewModel.selectSubject(subject.id) },
                                label = { Text(subject.name) },
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(state.drafts) { index, draft ->
                        DraftCard(
                            draft = draft,
                            index = index,
                            pageBitmap = state.pageBitmap,
                            canMerge = index > 0,
                            canSplit = draft.lineIndices.size >= 2,
                            onEdit = { onEdit(index) },
                            onMerge = { viewModel.mergeWithPrevious(index) },
                            onSplit = { viewModel.split(index) },
                            onDelete = { viewModel.delete(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PagePreview(
    bitmap: android.graphics.Bitmap,
    drafts: List<DraftItem>,
    onBoundaryMove: (Int, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var draggingBoundary by remember { mutableStateOf(-1) }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val boundaries = remember(drafts) { DraftEditor.draggableBoundaries(drafts) }

    val fitRect = remember(canvasSize, bitmap) {
        if (canvasSize.width == 0 || canvasSize.height == 0) {
            Rect.Zero
        } else {
            val scale = min(
                canvasSize.width.toFloat() / bitmap.width,
                canvasSize.height.toFloat() / bitmap.height,
            )
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            Rect(
                (canvasSize.width - w) / 2f,
                (canvasSize.height - h) / 2f,
                (canvasSize.width - w) / 2f + w,
                (canvasSize.height - h) / 2f + h,
            )
        }
    }

    fun boundaryY(index: Int): Float {
        val a = drafts[index].bbox.bottom
        val b = drafts[index + 1].bbox.top
        return fitRect.top + ((a + b) / 2f) * (fitRect.height / bitmap.height)
    }

    Box(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(fitRect, drafts) {
                detectDragGestures(
                    onDragStart = { pos ->
                        var best = -1
                        var bestDist = Float.MAX_VALUE
                        boundaries.forEach { index ->
                            val y = fitRect.top + ((drafts[index].bbox.bottom + drafts[index + 1].bbox.top) / 2f) *
                                (fitRect.height / bitmap.height)
                            val d = kotlin.math.abs(pos.y - y)
                            if (d < bestDist) {
                                bestDist = d
                                best = index
                            }
                        }
                        draggingBoundary = if (bestDist <= 48f) best else -1
                    },
                    onDragEnd = { draggingBoundary = -1 },
                    onDragCancel = { draggingBoundary = -1 },
                    onDrag = { change, _ ->
                        if (draggingBoundary >= 0 && fitRect.height > 0f) {
                            val pageY = (change.position.y - fitRect.top) / fitRect.height * bitmap.height
                            onBoundaryMove(draggingBoundary, pageY)
                        }
                    },
                )
            },
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            if (fitRect.width <= 0f) return@Canvas
            val sx = fitRect.width / bitmap.width
            val sy = fitRect.height / bitmap.height
            drafts.forEach { d ->
                drawRect(
                    color = Color(0x664F6BED),
                    topLeft = Offset(fitRect.left + d.bbox.left * sx, fitRect.top + d.bbox.top * sy),
                    size = androidx.compose.ui.geometry.Size(d.bbox.width * sx, d.bbox.height * sy),
                    style = Stroke(width = 2f),
                )
            }
            boundaries.forEach { index ->
                val y = fitRect.top + ((drafts[index].bbox.bottom + drafts[index + 1].bbox.top) / 2f) * sy
                drawLine(
                    color = Color(0xFFE53935),
                    start = Offset(fitRect.left, y),
                    end = Offset(fitRect.right, y),
                    strokeWidth = 4f,
                )
                drawCircle(color = Color(0xFFE53935), radius = 7f, center = Offset(fitRect.center.x, y))
            }
        }
    }
}

@Composable
private fun DraftCard(
    draft: DraftItem,
    index: Int,
    pageBitmap: android.graphics.Bitmap?,
    canMerge: Boolean,
    canSplit: Boolean,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pageBitmap != null) {
                    val crop = remember(pageBitmap, draft.bbox) { runCatching { pageBitmap.cropToThumb(draft.bbox) }.getOrNull() }
                    if (crop != null) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Image(
                                bitmap = crop.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${index + 1}" + (draft.number?.let { " · 原题号 $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = draft.stemText,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.result_edit)) }
                TextButton(onClick = onMerge, enabled = canMerge) {
                    Text(stringResource(R.string.result_merge))
                }
                TextButton(onClick = onSplit, enabled = canSplit) {
                    Text(stringResource(R.string.result_split))
                }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.result_delete)) }
            }
        }
    }
}
