package com.cuotiben.app.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.app.image.scaledToMaxEdge
import com.cuotiben.app.image.toGrayImage
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.image.PerspectiveWarper
import com.cuotiben.image.Point
import com.cuotiben.image.Quad
import com.cuotiben.image.QuadDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

class QuestionsViewModel(questionRepository: QuestionRepository) : ViewModel() {

    val questions: StateFlow<List<Question>> = questionRepository.pageFlow(limit = 50)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { QuestionsViewModel(container.questionRepository) }
        }
    }
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Working : ScanUiState
    data object NeedsCrop : ScanUiState
    data class Done(val questionCount: Int) : ScanUiState
    data class Failed(val message: String) : ScanUiState
}

class ScanViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val state: StateFlow<ScanUiState> = _state

    fun scanBuiltInSample() {
        if (_state.value == ScanUiState.Working) return
        viewModelScope.launch {
            _state.value = ScanUiState.Working
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    container.assets.open(SAMPLE_ASSET).use { BitmapFactory.decodeStream(it) }
                        ?.let { downscaleIfNeeded(it, MAX_EDGE) }
                        ?: error("内置样题解码失败")
                }
                val count = container.scanPipeline.process(bitmap, "asset://$SAMPLE_ASSET")
                _state.value = ScanUiState.Done(count)
            } catch (t: Throwable) {
                _state.value = ScanUiState.Failed(t.message ?: "识别失败")
            }
        }
    }

    fun scanUri(uri: Uri) {
        if (_state.value == ScanUiState.Working) return
        viewModelScope.launch {
            _state.value = ScanUiState.Working
            try {
                withContext(Dispatchers.IO) {
                    val raw = container.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    } ?: error("无法读取所选图片")
                    val scaled = downscaleIfNeeded(raw, MAX_EDGE)
                    container.pendingImageStore.save(scaled)
                }
                _state.value = ScanUiState.NeedsCrop
            } catch (t: Throwable) {
                _state.value = ScanUiState.Failed(t.message ?: "导入失败")
            }
        }
    }

    fun reset() {
        _state.value = ScanUiState.Idle
    }

    companion object {
        const val SAMPLE_ASSET = "sample_exam.png"
        const val MAX_EDGE = 1600
        const val DETECT_EDGE = 600

        fun downscaleIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap = bitmap.scaledToMaxEdge(maxEdge)

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ScanViewModel(container) }
        }
    }
}

data class NormPoint(val x: Float, val y: Float)

data class CropUiState(
    val loading: Boolean = true,
    val bitmap: Bitmap? = null,
    val corners: List<NormPoint> = emptyList(),
    val processing: Boolean = false,
    val doneCount: Int? = null,
    val error: String? = null,
)

class CropViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(CropUiState())
    val state: StateFlow<CropUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { container.pendingImageStore.load() }
            if (bitmap == null) {
                _state.value = CropUiState(loading = false, error = "没有待处理的图片")
                return@launch
            }
            val corners = withContext(Dispatchers.Default) { detectCorners(bitmap) }
            _state.value = CropUiState(loading = false, bitmap = bitmap, corners = corners)
        }
    }

    private fun detectCorners(bitmap: Bitmap): List<NormPoint> {
        val small = bitmap.scaledToMaxEdge(ScanViewModel.DETECT_EDGE)
        val quad = QuadDetector.detect(small.toGrayImage())
        if (quad == null) {
            return listOf(
                NormPoint(0.02f, 0.02f),
                NormPoint(0.98f, 0.02f),
                NormPoint(0.98f, 0.98f),
                NormPoint(0.02f, 0.98f),
            )
        }
        val sx = small.width.toFloat()
        val sy = small.height.toFloat()
        return quad.points.map { NormPoint(it.x / sx, it.y / sy) }
    }

    fun moveCorner(index: Int, x: Float, y: Float) {
        val current = _state.value
        if (index !in current.corners.indices) return
        val updated = current.corners.toMutableList()
        updated[index] = NormPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
        _state.value = current.copy(corners = updated)
    }

    fun resetQuad() {
        val bitmap = _state.value.bitmap ?: return
        viewModelScope.launch {
            val corners = withContext(Dispatchers.Default) { detectCorners(bitmap) }
            _state.value = _state.value.copy(corners = corners)
        }
    }

    fun confirm() {
        val current = _state.value
        val bitmap = current.bitmap ?: return
        if (current.processing) return
        _state.value = current.copy(processing = true, error = null)
        viewModelScope.launch {
            try {
                val quad = toQuad(current.corners, bitmap.width, bitmap.height)
                val (outW, outH) = outputSize(quad)
                val warped = withContext(Dispatchers.Default) {
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    PerspectiveWarper.warpArgb(pixels, bitmap.width, bitmap.height, quad, outW, outH)
                }
                val warpedBitmap = Bitmap.createBitmap(warped, outW, outH, Bitmap.Config.ARGB_8888)
                val count = container.scanPipeline.process(warpedBitmap, source = "crop")
                container.pendingImageStore.clear()
                _state.value = _state.value.copy(processing = false, doneCount = count)
            } catch (t: Throwable) {
                _state.value = _state.value.copy(processing = false, error = t.message ?: "校正失败")
            }
        }
    }

    fun cancel() {
        container.pendingImageStore.clear()
    }

    private fun toQuad(corners: List<NormPoint>, w: Int, h: Int): Quad {
        val pts = corners.map { Point(it.x * w, it.y * h) }
        return Quad(pts[0], pts[1], pts[2], pts[3])
    }

    private fun outputSize(quad: Quad): Pair<Int, Int> {
        val top = dist(quad.topLeft, quad.topRight)
        val bottom = dist(quad.bottomLeft, quad.bottomRight)
        val left = dist(quad.topLeft, quad.bottomLeft)
        val right = dist(quad.topRight, quad.bottomRight)
        val w = maxOf(top, bottom).toInt().coerceIn(64, ScanViewModel.MAX_EDGE)
        val h = maxOf(left, right).toInt().coerceIn(64, ScanViewModel.MAX_EDGE)
        return w to h
    }

    private fun dist(a: Point, b: Point): Float = hypot(a.x - b.x, a.y - b.y)

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { CropViewModel(container) }
        }
    }
}
