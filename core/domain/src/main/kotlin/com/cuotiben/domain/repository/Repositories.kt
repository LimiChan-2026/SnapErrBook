package com.cuotiben.domain.repository

import com.cuotiben.domain.model.OcrJob
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.ReviewLog
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.Tag
import kotlinx.coroutines.flow.Flow

interface QuestionRepository {
    fun pageFlow(limit: Int = 20): Flow<List<Question>>
    fun filterFlow(keyword: String, subjectId: Long?, limit: Int = 100): Flow<List<Question>>
    fun trashFlow(): Flow<List<Question>>
    suspend fun page(limit: Int = 20, offset: Int = 0): List<Question>
    suspend fun byId(id: Long): Question?
    suspend fun insert(question: Question): Long
    suspend fun update(question: Question)
    suspend fun activeCount(): Int
    suspend fun dueCount(now: Long): Int
    suspend fun dueQueue(now: Long, limit: Int = 30): List<Question>
    suspend fun search(keyword: String, limit: Int = 100): List<Question>
    suspend fun softDelete(id: Long)
    suspend fun softDelete(ids: Collection<Long>)
    suspend fun restore(id: Long)
    suspend fun restore(ids: Collection<Long>)
    suspend fun purge(id: Long)
    suspend fun purge(ids: Collection<Long>)
    suspend fun trash(): List<Question>
    suspend fun purgeAllTrash()
}

interface SubjectRepository {
    fun activeFlow(): Flow<List<Subject>>
    suspend fun all(): List<Subject>
    suspend fun byId(id: Long): Subject?
    suspend fun insert(name: String, colorArgb: Int): Long
    suspend fun update(subject: Subject)
    suspend fun delete(subject: Subject)
    suspend fun ensureDefaults()
}

interface ReviewRepository {
    suspend fun log(log: ReviewLog): Long
    suspend fun countSince(since: Long): Int
}

interface TagRepository {
    fun allFlow(): Flow<List<Tag>>
    suspend fun all(): List<Tag>
    suspend fun insert(name: String, colorArgb: Int): Long
    suspend fun update(tag: Tag)
    suspend fun delete(tag: Tag)
    suspend fun link(questionId: Long, tagId: Long)
    suspend fun unlink(questionId: Long, tagId: Long)
    suspend fun tagsFor(questionId: Long): List<Tag>
}

interface OcrJobRepository {
    suspend fun create(imageUri: String, engineId: String): Long
    suspend fun updateStatus(id: Long, status: String, rawJson: String? = null, error: String? = null)
    suspend fun byId(id: Long): OcrJob?
    suspend fun latest(): OcrJob?
    suspend fun byStatus(status: String): List<OcrJob>
}
