package com.cuotiben.app.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.app.draft.DraftEditor
import com.cuotiben.app.draft.DraftItem
import com.cuotiben.app.draft.DraftSessionStore
import com.cuotiben.app.image.cropTo
import com.cuotiben.app.image.decodeOriented
import com.cuotiben.app.image.scaledToMaxEdge
import com.cuotiben.app.image.toGrayImage
import com.cuotiben.domain.ai.AiAnalysis
import com.cuotiben.domain.model.OcrJob
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.Subject
import com.cuotiben.image.PerspectiveWarper
import com.cuotiben.image.Point
import com.cuotiben.image.Quad
import com.cuotiben.image.QuadDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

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

    private val _resumable = MutableStateFlow<OcrJob?>(null)
    val resumable: StateFlow<OcrJob?> = _resumable

    init {
        viewModelScope.launch {
            _resumable.value = container.ocrJobRepository
                .byStatus(OcrJobStatuses.DRAFT)
                .lastOrNull()
        }
    }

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
                val source = "asset://$SAMPLE_ASSET"
                val output = container.scanPipeline.recognize(bitmap, source)
                container.draftSession.start(
                    jobId = output.jobId,
                    source = source,
                    bitmap = bitmap,
                    page = output.page,
                    drafts = output.drafts,
                )
                _state.value = ScanUiState.Done(output.drafts.size)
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
                    val bytes = container.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取所选图片")
                    val raw = decodeOriented(bytes) ?: error("图片解码失败")
                    val scaled = downscaleIfNeeded(raw, MAX_EDGE)
                    container.pendingImageStore.save(scaled)
                }
                _state.value = ScanUiState.NeedsCrop
            } catch (t: Throwable) {
                _state.value = ScanUiState.Failed(t.message ?: "导入失败")
            }
        }
    }

    fun refreshResumable() {
        viewModelScope.launch {
            _resumable.value = container.ocrJobRepository
                .byStatus(OcrJobStatuses.DRAFT)
                .lastOrNull()
        }
    }

    fun resumeDraft() {
        val job = _resumable.value ?: return
        viewModelScope.launch {
            if (container.draftSession.restoreFromJob(job)) {
                _resumable.value = null
                _state.value = ScanUiState.Done(container.draftSession.drafts.size)
            } else {
                _state.value = ScanUiState.Failed("草稿已失效")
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
                val output = container.scanPipeline.recognize(warpedBitmap, source = "crop")
                container.draftSession.start(
                    jobId = output.jobId,
                    source = "crop",
                    bitmap = warpedBitmap,
                    page = output.page,
                    drafts = output.drafts,
                )
                container.pendingImageStore.clear()
                _state.value = _state.value.copy(processing = false, doneCount = output.drafts.size)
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

data class ResultUiState(
    val loading: Boolean = true,
    val pageBitmap: Bitmap? = null,
    val drafts: List<DraftItem> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val selectedSubjectId: Long = 0L,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

class ResultViewModel(private val container: AppContainer) : ViewModel() {

    private val session = container.draftSession
    private val _state = MutableStateFlow(ResultUiState())
    val state: StateFlow<ResultUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            container.subjectRepository.ensureDefaults()
            val subjects = container.subjectRepository.all()
            _state.value = ResultUiState(
                loading = false,
                pageBitmap = session.pageBitmap,
                drafts = session.drafts,
                subjects = subjects,
                selectedSubjectId = subjects.firstOrNull()?.id ?: 0L,
            )
        }
    }

    fun refresh() {
        _state.update {
            it.copy(pageBitmap = session.pageBitmap, drafts = session.drafts)
        }
    }

    fun selectSubject(id: Long) {
        _state.update { it.copy(selectedSubjectId = id) }
    }

    fun moveBoundary(index: Int, y: Float) {
        commit(DraftEditor.moveBoundary(session.drafts, session.ocrPage, index, y))
    }

    fun mergeWithPrevious(index: Int) {
        commit(DraftEditor.mergeWithPrevious(session.drafts, session.ocrPage, index))
    }

    fun split(index: Int) {
        commit(DraftEditor.split(session.drafts, session.ocrPage, index))
    }

    fun delete(index: Int) {
        commit(DraftEditor.delete(session.drafts, index))
    }

    fun updateDraftText(index: Int, stem: String, answer: String, analysis: String) {
        val list = session.drafts.toMutableList()
        val item = list.getOrNull(index) ?: return
        list[index] = item.copy(stemText = stem, answerText = answer, analysisText = analysis)
        commit(list)
    }

    private fun commit(newDrafts: List<DraftItem>) {
        if (newDrafts === session.drafts) return
        session.updateDrafts(newDrafts)
        _state.update { it.copy(drafts = newDrafts) }
        val jobId = session.jobId ?: return
        viewModelScope.launch {
            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.DRAFT,
                rawJson = DraftSessionStore.draftsToJson(newDrafts),
            )
        }
    }

    fun saveAll() {
        val snapshot = _state.value
        if (snapshot.saving || snapshot.drafts.isEmpty()) return
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val page = session.pageBitmap
                val now = System.currentTimeMillis()
                snapshot.drafts.forEach { draft ->
                    var imagePath: String? = null
                    if (page != null) {
                        val cropped = page.cropTo(draft.bbox)
                        imagePath = container.imageStore.saveQuestionImage(cropped).mainRelativePath
                        if (cropped !== page) cropped.recycle()
                    }
                    container.questionRepository.insert(
                        Question(
                            subjectId = snapshot.selectedSubjectId,
                            stemText = draft.stemText,
                            answerText = draft.answerText.ifBlank { null },
                            analysisText = draft.analysisText.ifBlank { null },
                            imagePath = imagePath,
                            createdAt = now,
                            updatedAt = now,
                            dueAt = now,
                        ),
                    )
                }
                session.jobId?.let { jobId ->
                    container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.DONE)
                    session.deletePersisted(jobId)
                }
                session.clear()
                _state.update { it.copy(saving = false, saved = true) }
            } catch (t: Throwable) {
                _state.update { it.copy(saving = false, error = t.message ?: "保存失败") }
            }
        }
    }

    fun discard() {
        session.jobId?.let { session.deletePersisted(it) }
        session.clear()
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ResultViewModel(container) }
        }
    }
}

data class EditUiState(
    val loaded: Boolean = false,
    val index: Int = 0,
    val stem: String = "",
    val answer: String = "",
    val analysis: String = "",
)

class EditViewModel(
    private val container: AppContainer,
    private val index: Int,
) : ViewModel() {

    private val _state = MutableStateFlow(EditUiState(index = index))
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    init {
        val draft = container.draftSession.drafts.getOrNull(index)
        if (draft != null) {
            _state.value = EditUiState(
                loaded = true,
                index = index,
                stem = draft.stemText,
                answer = draft.answerText,
                analysis = draft.analysisText,
            )
        }
    }

    fun onStemChange(value: String) = _state.update { it.copy(stem = value) }
    fun onAnswerChange(value: String) = _state.update { it.copy(answer = value) }
    fun onAnalysisChange(value: String) = _state.update { it.copy(analysis = value) }

    private val aiDelegate = EditAiDelegate(container)
    private val _aiAnalyzing = MutableStateFlow(false)
    val aiAnalyzing: StateFlow<Boolean> = _aiAnalyzing.asStateFlow()
    private val _aiResult = MutableStateFlow<AiAnalysis?>(null)
    val aiResult: StateFlow<AiAnalysis?> = _aiResult.asStateFlow()
    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    val aiConfigured: Boolean get() = aiDelegate.isConfigured
    val aiHost: String get() = aiDelegate.host

    fun runAiAnalysis() {
        if (_aiAnalyzing.value) return
        val stem = _state.value.stem
        if (stem.isBlank()) return
        _aiAnalyzing.value = true
        _aiError.value = null
        viewModelScope.launch {
            aiDelegate.analyze(stem)
                .onSuccess { _aiResult.value = it }
                .onFailure { _aiError.value = it.message ?: "AI 调用失败" }
            _aiAnalyzing.value = false
        }
    }

    fun adoptAi() {
        val result = _aiResult.value ?: return
        _state.update { current ->
            current.copy(
                analysis = result.analysis ?: current.analysis,
                answer = if (current.answer.isBlank()) result.answer ?: current.answer else current.answer,
            )
        }
        _aiResult.value = null
    }

    fun dismissAi() {
        _aiResult.value = null
        _aiError.value = null
    }

    fun save() {
        val s = _state.value
        val drafts = container.draftSession.drafts.toMutableList()
        val item = drafts.getOrNull(index) ?: return
        drafts[index] = item.copy(stemText = s.stem, answerText = s.answer, analysisText = s.analysis)
        container.draftSession.updateDrafts(drafts)
        val jobId = container.draftSession.jobId ?: return
        viewModelScope.launch {
            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.DRAFT,
                rawJson = DraftSessionStore.draftsToJson(drafts),
            )
        }
    }

    companion object {
        fun factory(container: AppContainer, index: Int) = viewModelFactory {
            initializer { EditViewModel(container, index) }
        }
    }
}
