package com.cuotiben.app.ui.viewmodel

import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.repository.QuestionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            var jobId: Long? = null
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    container.assets.open(SAMPLE_ASSET).use { BitmapFactory.decodeStream(it) }
                        ?: error("内置样题解码失败")
                }
                jobId = container.ocrJobRepository.create("asset://$SAMPLE_ASSET", container.ocrEngine.id)
                container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.RECOGNIZING)

                val page = container.ocrEngine.recognize(bitmap)
                container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.SEGMENTING)

                val drafts = container.segmenter.segment(page)
                container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.DRAFT)

                container.subjectRepository.ensureDefaults()
                val subjectId = container.subjectRepository.all().first().id
                val now = System.currentTimeMillis()
                drafts.forEach { draft ->
                    container.questionRepository.insert(
                        Question(
                            subjectId = subjectId,
                            stemText = draft.text,
                            createdAt = now,
                            updatedAt = now,
                            dueAt = now,
                        ),
                    )
                }
                container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.DONE)
                _state.value = ScanUiState.Done(drafts.size)
            } catch (t: Throwable) {
                jobId?.let {
                    container.ocrJobRepository.updateStatus(
                        it,
                        OcrJobStatuses.FAILED,
                        error = t.message ?: t::class.java.simpleName,
                    )
                }
                _state.value = ScanUiState.Failed(t.message ?: "识别失败")
            }
        }
    }

    fun reset() {
        _state.value = ScanUiState.Idle
    }

    companion object {
        const val SAMPLE_ASSET = "sample_exam.png"

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ScanViewModel(container) }
        }
    }
}
