package com.cuotiben.app.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.ReviewLog
import com.cuotiben.domain.model.Tag
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.domain.repository.SubjectRepository
import com.cuotiben.domain.repository.TagRepository
import com.cuotiben.domain.review.Sm2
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
    private val limit = MutableStateFlow(PAGE_SIZE)

    val subjects: StateFlow<List<Subject>> = subjectRepository.activeFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val questions: StateFlow<List<Question>> = combine(filter, limit) { f, l -> f to l }
        .debounce(250)
        .flatMapLatest { (f, l) -> questionRepository.filterFlow(f.keyword, f.subjectId, limit = l) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filterState: StateFlow<QuestionFilter> = filter.asStateFlow()

    private val _selecting = MutableStateFlow(false)
    val selecting: StateFlow<Boolean> = _selecting.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun enterSelection() {
        _selecting.value = true
    }

    fun toggleSelection(id: Long) {
        _selecting.value = true
        _selectedIds.update { if (id in it) it - id else it + id }
    }

    fun selectAllVisible() {
        _selecting.value = true
        _selectedIds.update { it + questions.value.map { q -> q.id } }
    }

    fun clearSelection() {
        _selecting.value = false
        _selectedIds.value = emptySet()
    }

    /** 批量移入回收站，完成后退出多选。 */
    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            questionRepository.softDelete(ids)
            clearSelection()
        }
    }

    fun onKeywordChange(value: String) {
        limit.value = PAGE_SIZE
        filter.update { it.copy(keyword = value) }
    }

    fun loadMore() {
        // 已取回的条数不足上限，说明没有更多
        if (questions.value.size < limit.value) return
        limit.update { it + PAGE_SIZE }
    }

    fun onSubjectSelect(subjectId: Long?) {
        limit.value = PAGE_SIZE
        filter.update { it.copy(subjectId = if (it.subjectId == subjectId) null else subjectId) }
    }

    companion object {
        private const val PAGE_SIZE = 20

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

    private val _selecting = MutableStateFlow(false)
    val selecting: StateFlow<Boolean> = _selecting.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun enterSelection() {
        _selecting.value = true
    }

    fun toggleSelection(id: Long) {
        _selecting.value = true
        _selectedIds.update { if (id in it) it - id else it + id }
    }

    fun selectAllVisible() {
        _selecting.value = true
        _selectedIds.update { it + trashed.value.map { q -> q.id } }
    }

    fun clearSelection() {
        _selecting.value = false
        _selectedIds.value = emptySet()
    }

    fun restoreSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.restore(ids)
            clearSelection()
        }
    }

    fun purgeSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.purge(ids)
            clearSelection()
        }
    }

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

    private val _reminderEnabled = MutableStateFlow(container.reminderSettings.enabled)
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled

    fun setReminderEnabled(enabled: Boolean) {
        container.reminderSettings.enabled = enabled
        _reminderEnabled.value = enabled
        if (enabled) container.scheduleReminder() else container.cancelReminder()
    }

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

data class ReviewUiState(
    val loading: Boolean = true,
    val queue: List<Question> = emptyList(),
    val index: Int = 0,
    val revealed: Boolean = false,
    val reviewed: Int = 0,
    val finished: Boolean = false,
    val image: Bitmap? = null,
)

class ReviewViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    private var cardShownAt = 0L
    private var ratingInFlight = false

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val queue = container.questionRepository.dueQueue(System.currentTimeMillis(), limit = 30)
            cardShownAt = System.currentTimeMillis()
            _state.value = ReviewUiState(
                loading = false,
                queue = queue,
                finished = queue.isEmpty(),
                image = queue.firstOrNull()?.let { loadImage(it) },
            )
        }
    }

    fun refreshIfIdle() {
        val s = _state.value
        if (s.finished || s.queue.isEmpty()) load()
    }

    fun reveal() {
        _state.update { it.copy(revealed = true) }
    }

    fun rate(rating: Int) {
        if (ratingInFlight) return
        val s = _state.value
        val question = s.queue.getOrNull(s.index) ?: return
        ratingInFlight = true
        val now = System.currentTimeMillis()
        val outcome = Sm2.apply(
            Sm2.State(
                repetitions = question.repetitions,
                intervalDays = question.intervalDays,
                easeFactor = question.easeFactor,
                lapses = question.lapses,
            ),
            rating = rating,
            now = now,
        )
        viewModelScope.launch {
            try {
                container.questionRepository.update(
                    question.copy(
                        repetitions = outcome.state.repetitions,
                        intervalDays = outcome.state.intervalDays,
                        easeFactor = outcome.state.easeFactor,
                        lapses = outcome.state.lapses,
                        mastery = outcome.mastery,
                        dueAt = outcome.dueAt,
                        lastReviewedAt = now,
                        updatedAt = now,
                    ),
                )
                container.reviewRepository.log(
                    ReviewLog(
                        questionId = question.id,
                        reviewedAt = now,
                        rating = rating,
                        prevIntervalDays = question.intervalDays,
                        newIntervalDays = outcome.state.intervalDays,
                        elapsedMs = now - cardShownAt,
                    ),
                )
                val next = s.index + 1
                val nextQuestion = s.queue.getOrNull(next)
                val image = nextQuestion?.let { loadImage(it) }
                cardShownAt = System.currentTimeMillis()
                _state.update {
                    it.copy(
                        index = next,
                        revealed = false,
                        reviewed = s.reviewed + 1,
                        finished = next >= s.queue.size,
                        image = image,
                    )
                }
            } finally {
                ratingInFlight = false
            }
        }
    }

    private suspend fun loadImage(question: Question): Bitmap? {
        val path = question.imagePath ?: return null
        return withContext(Dispatchers.IO) {
            runCatching { container.imageStore.load(path) }.getOrNull()
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ReviewViewModel(container) }
        }
    }
}

data class ExportGroup(
    val subjectId: Long,
    val subjectName: String?,
    val colorArgb: Int?,
    val questions: List<Question>,
)

data class ExportUiState(
    val groups: List<ExportGroup> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val expandedSubjectIds: Set<Long> = emptySet(),
    val columns: Int = 1,
    val working: Boolean = false,
    val file: java.io.File? = null,
    val error: String? = null,
) {
    val questions: List<Question> get() = groups.flatMap { it.questions }
    val count: Int get() = questions.size
    val selectedCount: Int get() = selectedIds.size
    val allSelected: Boolean get() = questions.isNotEmpty() && selectedIds.size == questions.size
}

class ExportViewModel(
    private val container: AppContainer,
    private val writePdf: suspend (List<Question>, Int) -> java.io.File = { questions, columns ->
        com.cuotiben.app.export.PdfExporter(container.appContext, container.imageStore)
            .export(questions, columns = columns, title = "错题本")
    },
) : ViewModel() {

    private val _state = MutableStateFlow(ExportUiState())
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val subjects = container.subjectRepository.all()
            val questions = container.questionRepository.page(limit = 1000, offset = 0)
            val bySubject = questions.groupBy { it.subjectId }
            val named = subjects.mapNotNull { subject ->
                bySubject[subject.id]?.let { list ->
                    ExportGroup(subject.id, subject.name, subject.colorArgb, list)
                }
            }
            val covered = named.mapTo(mutableSetOf()) { it.subjectId }
            val others = bySubject.filterKeys { it !in covered }
                .map { (subjectId, list) -> ExportGroup(subjectId, null, null, list) }
            _state.update {
                it.copy(
                    groups = named + others,
                    selectedIds = questions.mapTo(mutableSetOf()) { q -> q.id },
                )
            }
        }
    }

    fun setColumns(columns: Int) {
        _state.update { it.copy(columns = columns.coerceIn(1, 2)) }
    }

    fun toggleSubjectExpanded(subjectId: Long) {
        _state.update { current ->
            val next = current.expandedSubjectIds.toMutableSet()
            if (!next.add(subjectId)) next.remove(subjectId)
            current.copy(expandedSubjectIds = next)
        }
    }

    fun toggleSelection(id: Long) {
        _state.update { current ->
            if (current.questions.none { it.id == id }) return@update current
            val next = current.selectedIds.toMutableSet()
            if (!next.add(id)) next.remove(id)
            current.copy(selectedIds = next)
        }
    }

    fun toggleSelectAll() {
        _state.update { current ->
            val next = if (current.allSelected) {
                emptySet()
            } else {
                current.questions.mapTo(mutableSetOf()) { q -> q.id }
            }
            current.copy(selectedIds = next)
        }
    }

    fun exportPdf(onReady: (java.io.File) -> Unit) {
        val snapshot = _state.value
        if (snapshot.working) return
        val selected = snapshot.questions.filter { it.id in snapshot.selectedIds }
        if (selected.isEmpty()) return
        _state.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    writePdf(selected, snapshot.columns)
                }
                _state.update { it.copy(working = false, file = file) }
                onReady(file)
            } catch (t: Throwable) {
                _state.update { it.copy(working = false, error = t.message ?: "导出失败") }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ExportViewModel(container) }
        }
    }
}

data class BackupUiState(
    val working: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class BackupViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun export() {
        if (_state.value.working) return
        _state.update { it.copy(working = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                val zip = container.backupService.exportZip()
                val path = withContext(Dispatchers.IO) { container.backupService.saveToDocuments(zip) }
                _state.update { it.copy(working = false, message = path) }
            } catch (t: Throwable) {
                _state.update { it.copy(working = false, error = t.message ?: "导出失败") }
            }
        }
    }

    fun importFrom(uri: Uri) {
        if (_state.value.working) return
        _state.update { it.copy(working = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                val zip = withContext(Dispatchers.IO) {
                    val file = java.io.File(container.appContext.cacheDir, "restore_input.zip")
                    container.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("无法读取备份文件")
                    file
                }
                val count = withContext(Dispatchers.IO) { container.backupService.importZip(zip) }
                _state.update { it.copy(working = false, message = "IMPORTED:$count") }
            } catch (t: Throwable) {
                _state.update { it.copy(working = false, error = t.message ?: "恢复失败") }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { BackupViewModel(container) }
        }
    }
}
