package com.cuotiben.data.repository

import com.cuotiben.data.dao.OcrJobDao
import com.cuotiben.data.dao.QuestionDao
import com.cuotiben.data.dao.ReviewLogDao
import com.cuotiben.data.dao.SubjectDao
import com.cuotiben.data.dao.TagDao
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import com.cuotiben.data.mapper.toDomain
import com.cuotiben.data.mapper.toEntity
import com.cuotiben.data.mapper.toEntity
import com.cuotiben.domain.model.OcrJob
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.ReviewLog
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.Tag
import com.cuotiben.domain.repository.OcrJobRepository
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.domain.repository.ReviewRepository
import com.cuotiben.domain.repository.SubjectRepository
import com.cuotiben.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QuestionRepositoryImpl(
    private val dao: QuestionDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : QuestionRepository {

    override fun pageFlow(limit: Int): Flow<List<Question>> =
        dao.pageFlow(limit = limit).map { list -> list.map { it.toDomain() } }

    override fun filterFlow(keyword: String, subjectId: Long?, limit: Int): Flow<List<Question>> =
        dao.filterFlow(keyword = keyword, subjectId = subjectId, limit = limit)
            .map { list -> list.map { it.toDomain() } }

    override fun trashFlow(): Flow<List<Question>> =
        dao.trashFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun page(limit: Int, offset: Int): List<Question> =
        dao.page(limit, offset).map { it.toDomain() }

    override suspend fun byId(id: Long): Question? = dao.byId(id)?.toDomain()

    override suspend fun insert(question: Question): Long = dao.insert(question.toEntity())

    override suspend fun update(question: Question) = dao.update(question.toEntity())

    override suspend fun activeCount(): Int = dao.activeCount()

    override suspend fun dueCount(now: Long): Int = dao.dueCount(now)

    override suspend fun dueQueue(now: Long, limit: Int): List<Question> =
        dao.dueQueue(now, limit).map { it.toDomain() }

    override suspend fun search(keyword: String, limit: Int): List<Question> =
        dao.search(keyword, limit).map { it.toDomain() }

    override suspend fun softDelete(id: Long) = dao.softDelete(id, clock())

    override suspend fun softDelete(ids: Collection<Long>) {
        if (ids.isNotEmpty()) dao.softDeleteAll(ids, clock())
    }

    override suspend fun restore(id: Long) = dao.restore(id, clock())

    override suspend fun restore(ids: Collection<Long>) {
        if (ids.isNotEmpty()) dao.restoreAll(ids, clock())
    }

    override suspend fun purge(id: Long) = dao.purge(id)

    override suspend fun purge(ids: Collection<Long>) {
        if (ids.isNotEmpty()) dao.purgeAll(ids)
    }

    override suspend fun trash(): List<Question> = dao.trash().map { it.toDomain() }

    override suspend fun purgeAllTrash() = dao.purgeAllTrash()
}

class SubjectRepositoryImpl(
    private val dao: SubjectDao,
) : SubjectRepository {

    override fun activeFlow(): Flow<List<Subject>> =
        dao.activeFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun all(): List<Subject> = dao.all().map { it.toDomain() }

    override suspend fun byId(id: Long): Subject? = dao.byId(id)?.toDomain()

    override suspend fun insert(name: String, colorArgb: Int): Long =
        dao.insert(SubjectEntity(name = name, colorArgb = colorArgb, sortOrder = 0))

    override suspend fun update(subject: Subject) {
        dao.update(
            SubjectEntity(
                id = subject.id,
                name = subject.name,
                colorArgb = subject.colorArgb,
                sortOrder = subject.sortOrder,
                archived = subject.archived,
            ),
        )
    }

    override suspend fun delete(subject: Subject) {
        dao.delete(
            SubjectEntity(
                id = subject.id,
                name = subject.name,
                colorArgb = subject.colorArgb,
                sortOrder = subject.sortOrder,
                archived = subject.archived,
            ),
        )
    }

    override suspend fun ensureDefaults() {
        if (dao.count() > 0) return
        DEFAULT_SUBJECTS.forEachIndexed { index, (name, color) ->
            dao.insert(SubjectEntity(name = name, colorArgb = color, sortOrder = index))
        }
    }

    companion object {
        val DEFAULT_SUBJECTS: List<Pair<String, Int>> = listOf(
            "语文" to 0xFFE57373.toInt(),
            "数学" to 0xFF4F6BED.toInt(),
            "英语" to 0xFF64B5F6.toInt(),
            "物理" to 0xFF9575CD.toInt(),
            "化学" to 0xFF4DB6AC.toInt(),
            "生物" to 0xFF81C784.toInt(),
            "历史" to 0xFFFFB74D.toInt(),
            "地理" to 0xFFA1887F.toInt(),
            "政治" to 0xFFF06292.toInt(),
        )
    }
}

class OcrJobRepositoryImpl(
    private val dao: OcrJobDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : OcrJobRepository {

    override suspend fun create(imageUri: String, engineId: String): Long {
        val now = clock()
        return dao.insert(
            OcrJobEntity(
                imageUri = imageUri,
                status = OcrJobStatuses.QUEUED,
                engineId = engineId,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun updateStatus(id: Long, status: String, rawJson: String?, error: String?) {
        val job = dao.byId(id) ?: return
        dao.update(job.copy(status = status, rawJson = rawJson, error = error, updatedAt = clock()))
    }

    override suspend fun byId(id: Long): OcrJob? = dao.byId(id)?.toDomain()

    override suspend fun latest(): OcrJob? = dao.latest()?.toDomain()

    override suspend fun byStatus(status: String): List<OcrJob> =
        dao.byStatus(status).map { it.toDomain() }
}

class TagRepositoryImpl(private val dao: TagDao) : TagRepository {

    override fun allFlow(): Flow<List<Tag>> =
        dao.allFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun all(): List<Tag> = dao.all().map { it.toDomain() }

    override suspend fun insert(name: String, colorArgb: Int): Long =
        dao.insert(TagEntity(name = name, colorArgb = colorArgb))

    override suspend fun update(tag: Tag) {
        dao.update(TagEntity(id = tag.id, name = tag.name, colorArgb = tag.colorArgb))
    }

    override suspend fun delete(tag: Tag) {
        dao.delete(TagEntity(id = tag.id, name = tag.name, colorArgb = tag.colorArgb))
    }

    override suspend fun link(questionId: Long, tagId: Long) =
        dao.link(com.cuotiben.data.entity.QuestionTagCrossRef(questionId, tagId))

    override suspend fun unlink(questionId: Long, tagId: Long) =
        dao.unlink(com.cuotiben.data.entity.QuestionTagCrossRef(questionId, tagId))

    override suspend fun tagsFor(questionId: Long): List<Tag> =
        dao.tagsForQuestion(questionId).map { it.toDomain() }
}

class ReviewRepositoryImpl(private val dao: ReviewLogDao) : ReviewRepository {
    override suspend fun log(log: ReviewLog): Long = dao.insert(log.toEntity())
    override suspend fun countSince(since: Long): Int = dao.countSince(since)
}
