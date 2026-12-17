package com.cuotiben.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuotiben.app.R
import com.cuotiben.app.ui.components.ScreenContainer
import com.cuotiben.app.ui.viewmodel.CropViewModel
import com.cuotiben.app.ui.viewmodel.NormPoint
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CropScreen(
    viewModel: CropViewModel,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.doneCount) {
        if (state.doneCount != null) onDone()
    }

    ScreenContainer(
        title = stringResource(R.string.crop_title),
        actions = {
            TextButton(onClick = viewModel::resetQuad) {
                Text(stringResource(R.string.crop_reset))
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                state.loading -> CircularProgressIndicator()
                state.bitmap == null -> Text(
                    text = state.error ?: stringResource(R.string.crop_no_image),
                    color = MaterialTheme.colorScheme.error,
                )
                else -> CropBody(
                    viewModel = viewModel,
                    corners = state.corners,
                    processing = state.processing,
                    error = state.error,
                    onCancel = {
                        viewModel.cancel()
                        onCancel()
                    },
                )
            }
        }
    }
}

@Composable
private fun CropBody(
    viewModel: CropViewModel,
    corners: List<NormPoint>,
    processing: Boolean,
    error: String?,
    onCancel: () -> Unit,
) {
    val bitmap = viewModel.state.value.bitmap ?: return
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var draggingIndex by remember { mutableIntStateOf(-1) }

    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    // 手势块以 Unit 为 key，避免 corners 每次更新都重启拖拽；内部通过最新值读取
    val latestCorners by rememberUpdatedState(corners)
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
            val left = (canvasSize.width - w) / 2f
            val top = (canvasSize.height - h) / 2f
            Rect(left, top, left + w, top + h)
        }
    }
    // pointerInput(Unit) 的手势协程只在首次组合时启动，闭包里直接引用 fitRect 会一直拿到
    // 首次布局前的 Rect.Zero；用 rememberUpdatedState 保证回调里读到最新画布区域。
    val latestFitRect by rememberUpdatedState(fitRect)

    fun toScreen(p: NormPoint): Offset =
        Offset(fitRect.left + p.x * fitRect.width, fitRect.top + p.y * fitRect.height)

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                // 左右留白：图片铺满宽度时四角圆点会落进系统边缘返回手势区（手势导航约 32dp），
                // 手指从圆点起拖会被系统当成返回；留出 44dp 让圆点彻底离开手势区
                .padding(horizontal = 44.dp)
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val rect = latestFitRect
                            val threshold = 64f
                            var best = -1
                            var bestDist = Float.MAX_VALUE
                            latestCorners.forEachIndexed { index, point ->
                                val sp = Offset(
                                    rect.left + point.x * rect.width,
                                    rect.top + point.y * rect.height,
                                )
                                val d = hypot(sp.x - pos.x, sp.y - pos.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    best = index
                                }
                            }
                            draggingIndex = if (bestDist <= threshold) best else -1
                        },
                        onDragEnd = { draggingIndex = -1 },
                        onDragCancel = { draggingIndex = -1 },
                        onDrag = { change, _ ->
                            val rect = latestFitRect
                            if (draggingIndex >= 0 && rect.width > 0f && rect.height > 0f) {
                                val n = NormPoint(
                                    ((change.position.x - rect.left) / rect.width).coerceIn(0f, 1f),
                                    ((change.position.y - rect.top) / rect.height).coerceIn(0f, 1f),
                                )
                                viewModel.moveCorner(draggingIndex, n.x, n.y)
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
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (fitRect.width <= 0f || corners.size < 4) return@Canvas
                val points = corners.map { toScreen(it) }
                val color = Color(0xFF4F6BED)
                for (i in points.indices) {
                    drawLine(
                        color = color,
                        start = points[i],
                        end = points[(i + 1) % points.size],
                        strokeWidth = 3f,
                    )
                }
                points.forEach { p ->
                    drawCircle(color = Color.White, radius = 16f, center = p)
                    drawCircle(
                        color = color,
                        radius = 16f,
                        center = p,
                        style = Stroke(width = 3f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !processing,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.crop_cancel))
                }
                Button(
                    onClick = viewModel::confirm,
                    enabled = !processing,
                    modifier = Modifier.weight(1f),
                ) {
                    if (processing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.crop_confirm))
                    }
                }
            }
            Text(
                text = stringResource(R.string.crop_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
