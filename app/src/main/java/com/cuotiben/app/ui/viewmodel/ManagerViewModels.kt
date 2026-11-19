package com.cuotiben.app.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.Tag
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.domain.repository.SubjectRepository
import com.cuotiben.domain.repository.TagRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuestionFilter(val keyword: String = "", val subjectId: Long? = null)

class QuestionsViewModel(
    private val questionRepository: QuestionRepository,
    private val subjectRepository: SubjectRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(QuestionFilter())
    private val limit = MutableStateFlow(20)

    val subjects: StateFlow<List<Subject>> = subjectRepository.activeFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val questions: StateFlow<List<Question>> = combine(filter, limit) { f, l -> f to l }
        .debounce(250)
        .flatMapLatest { (f, l) -> questionRepository.filterFlow(f.keyword, f.subjectId, limit = l) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filterState: StateFlow<QuestionFilter> = filter.asStateFlow()

    fun onKeywordChange(value: String) {
        limit.value = 20
        filter.update { it.copy(keyword = value) }
    }

    fun loadMore() {
        // 已取回的条数不足上限，说明没有更多
        if (questions.value.size < limit.value) return
        limit.update { (it + 20).coerceAtMost(1000) }
    }

    fun onSubjectSelect(subjectId: Long?) {
        limit.value = 20
        filter.update { it.copy(subjectId = if (it.subjectId == subjectId) null else subjectId) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { QuestionsViewModel(container.questionRepository, container.subjectRepository) }
        }
    }
}

data class DetailUiState(
    val loaded: Boolean = false,
    val question: Question? = null,
    val image: Bitmap? = null,
    val stem: String = "",
    val answer: String = "",
    val analysis: String = "",
    val tags: List<Tag> = emptyList(),
    val allTags: List<Tag> = emptyList(),
    val closed: Boolean = false,
)

class QuestionDetailViewModel(
    private val container: AppContainer,
    private val questionId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val question = container.questionRepository.byId(questionId)
            val image = question?.imagePath?.let { path ->
                withContext(Dispatchers.IO) { container.imageStore.load(path) }
            }
            val tags = container.tagRepository.tagsFor(questionId)
            val allTags = container.tagRepository.all()
            _state.value = DetailUiState(
                loaded = true,
                question = question,
                image = image,
                stem = question?.stemText ?: "",
                answer = question?.answerText ?: "",
                analysis = question?.analysisText ?: "",
                tags = tags,
                allTags = allTags,
            )
        }
    }

    fun onStemChange(v: String) = _state.update { it.copy(stem = v) }
    fun onAnswerChange(v: String) = _state.update { it.copy(answer = v) }
    fun onAnalysisChange(v: String) = _state.update { it.copy(analysis = v) }

    fun save() {
        val s = _state.value
        val original = s.question ?: return
        val updated = original.copy(
            stemText = s.stem,
            answerText = s.answer.ifBlank { null },
            analysisText = s.analysis.ifBlank { null },
            updatedAt = System.currentTimeMillis(),
        )
        viewModelScope.launch { container.questionRepository.update(updated) }
    }

    fun toggleStar() {
        val s = _state.value
        val original = s.question ?: return
        val updated = original.copy(starred = !original.starred, updatedAt = System.currentTimeMillis())
        _state.update { it.copy(question = updated) }
        viewModelScope.launch { container.questionRepository.update(updated) }
    }

    fun toggleTag(tag: Tag) {
        val s = _state.value
        val linked = s.tags.any { it.id == tag.id }
        viewModelScope.launch {
            if (linked) {
                container.tagRepository.unlink(questionId, tag.id)
            } else {
                container.tagRepository.link(questionId, tag.id)
            }
            val newTags = container.tagRepository.tagsFor(questionId)
            _state.update { it.copy(tags = newTags) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            container.questionRepository.softDelete(questionId)
            _state.update { it.copy(closed = true) }
        }
    }

    companion object {
        fun factory(container: AppContainer, questionId: Long) = viewModelFactory {
            initializer { QuestionDetailViewModel(container, questionId) }
        }
    }
}

class SubjectsViewModel(private val repository: SubjectRepository) : ViewModel() {

    val subjects: StateFlow<List<Subject>> = repository.activeFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.insert(trimmed, DEFAULT_COLORS[name.hashCode().mod(DEFAULT_COLORS.size)])
        }
    }

    fun rename(subject: Subject, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed == subject.name) return
        viewModelScope.launch { repository.update(subject.copy(name = trimmed)) }
    }

    fun delete(subject: Subject) {
        viewModelScope.launch { repository.delete(subject) }
    }

    companion object {
        private val DEFAULT_COLORS = listOf(
            0xFFE57373.toInt(), 0xFF4F6BED.toInt(), 0xFF64B5F6.toInt(),
            0xFF9575CD.toInt(), 0xFF4DB6AC.toInt(), 0xFF81C784.toInt(),
        )

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { SubjectsViewModel(container.subjectRepository) }
        }
    }
}

class TagsViewModel(private val repository: TagRepository) : ViewModel() {

    val tags: StateFlow<List<Tag>> = repository.allFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.insert(trimmed, 0xFF4F6BED.toInt()) }
    }

    fun delete(tag: Tag) {
        viewModelScope.launch { repository.delete(tag) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { TagsViewModel(container.tagRepository) }
        }
    }
}

class TrashViewModel(private val repository: QuestionRepository) : ViewModel() {

    val trashed: StateFlow<List<Question>> = repository.trashFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun restore(id: Long) {
        viewModelScope.launch { repository.restore(id) }
    }

    fun purge(id: Long) {
        viewModelScope.launch { repository.purge(id) }
    }

    fun purgeAll() {
        viewModelScope.launch { repository.purgeAllTrash() }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { TrashViewModel(container.questionRepository) }
        }
    }
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val _seeded = MutableStateFlow(false)
    val seeded: StateFlow<Boolean> = _seeded

    fun seedDebugData(count: Int = 1000) {
        viewModelScope.launch {
            container.subjectRepository.ensureDefaults()
            val subjectId = container.subjectRepository.all().firstOrNull()?.id ?: return@launch
            val now = System.currentTimeMillis()
            repeat(count) { i ->
                container.questionRepository.insert(
                    Question(
                        subjectId = subjectId,
                        stemText = "测试题目 #${i + 1}\n已知 x = $i，求 x² 的值。",
                        answerText = "${i * i}",
                        createdAt = now - i * 60_000L,
                        updatedAt = now,
                        dueAt = now + (i % 7) * 86_400_000L,
                        difficulty = (i % 5) + 1,
                    ),
                )
            }
            _seeded.value = true
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { SettingsViewModel(container) }
        }
    }
}
