package com.cuotiben.data.repository

import com.cuotiben.data.dao.OcrJobDao
import com.cuotiben.data.dao.QuestionDao
import com.cuotiben.data.dao.SubjectDao
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.mapper.toDomain
import com.cuotiben.data.mapper.toEntity
import com.cuotiben.domain.model.OcrJob
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.repository.OcrJobRepository
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.domain.repository.SubjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QuestionRepositoryImpl(
    private val dao: QuestionDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : QuestionRepository {

    override fun pageFlow(limit: Int): Flow<List<Question>> =
        dao.pageFlow(limit = limit).map { list -> list.map { it.toDomain() } }

    override suspend fun page(limit: Int, offset: Int): List<Question> =
        dao.page(limit, offset).map { it.toDomain() }

    override suspend fun byId(id: Long): Question? = dao.byId(id)?.toDomain()

    override suspend fun insert(question: Question): Long = dao.insert(question.toEntity())

    override suspend fun update(question: Question) = dao.update(question.toEntity())

    override suspend fun activeCount(): Int = dao.activeCount()

    override suspend fun dueQueue(now: Long, limit: Int): List<Question> =
        dao.dueQueue(now, limit).map { it.toDomain() }

    override suspend fun search(keyword: String, limit: Int): List<Question> =
        dao.search(keyword, limit).map { it.toDomain() }

    override suspend fun softDelete(id: Long) = dao.softDelete(id, clock())

    override suspend fun restore(id: Long) = dao.restore(id, clock())

    override suspend fun purge(id: Long) = dao.purge(id)

    override suspend fun trash(): List<Question> = dao.trash().map { it.toDomain() }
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
