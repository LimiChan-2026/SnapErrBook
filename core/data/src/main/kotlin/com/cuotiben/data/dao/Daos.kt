package com.cuotiben.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.QuestionTagCrossRef
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)

    @Query("SELECT * FROM subjects ORDER BY sortOrder, id")
    suspend fun all(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE archived = 0 ORDER BY sortOrder, id")
    fun activeFlow(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun byId(id: Long): SubjectEntity?

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun count(): Int

    @Query("SELECT * FROM subjects ORDER BY id")
    suspend fun allRaw(): List<SubjectEntity>

    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
}

// 题干常含百分号和下标。先转义搜索词，再用 LIKE 做子串匹配。
private const val KEYWORD_PATTERN =
    "'%' || replace(replace(replace(:keyword, '!', '!!'), '%', '!%'), '_', '!_') || '%' ESCAPE '!'"
private const val MATCHES_QUESTION_TEXT =
    "(stemText LIKE $KEYWORD_PATTERN OR answerText LIKE $KEYWORD_PATTERN OR analysisText LIKE $KEYWORD_PATTERN)"

@Dao
interface QuestionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(question: QuestionEntity): Long

    @Update
    suspend fun update(question: QuestionEntity)

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun byId(id: Long): QuestionEntity?

    @Query(
        "SELECT * FROM questions WHERE deletedAt IS NULL AND dueAt <= :now " +
            "ORDER BY dueAt, id LIMIT :limit",
    )
    suspend fun dueQueue(now: Long, limit: Int = 30): List<QuestionEntity>

    @Query(
        "SELECT * FROM questions WHERE deletedAt IS NULL " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit OFFSET :offset",
    )
    suspend fun page(limit: Int = 20, offset: Int = 0): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE deletedAt IS NULL")
    suspend fun activeCount(): Int

    @Query(
        "SELECT * FROM questions WHERE deletedAt IS NULL " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit OFFSET :offset",
    )
    fun pageFlow(limit: Int = 20, offset: Int = 0): Flow<List<QuestionEntity>>

    @Query(
        "SELECT * FROM questions WHERE deletedAt IS NULL AND $MATCHES_QUESTION_TEXT " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit",
    )
    suspend fun search(keyword: String, limit: Int = 100): List<QuestionEntity>

    @Query("UPDATE questions SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)

    @Query("UPDATE questions SET deletedAt = NULL, updatedAt = :at WHERE id = :id")
    suspend fun restore(id: Long, at: Long)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun purge(id: Long)

    @Query("UPDATE questions SET deletedAt = :at, updatedAt = :at WHERE id IN (:ids)")
    suspend fun softDeleteAll(ids: Collection<Long>, at: Long)

    @Query("UPDATE questions SET deletedAt = NULL, updatedAt = :at WHERE id IN (:ids)")
    suspend fun restoreAll(ids: Collection<Long>, at: Long)

    @Query("DELETE FROM questions WHERE id IN (:ids)")
    suspend fun purgeAll(ids: Collection<Long>)

    @Query("SELECT * FROM questions WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    suspend fun trash(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun trashFlow(): Flow<List<QuestionEntity>>

    @Query(
        "SELECT * FROM questions WHERE deletedAt IS NULL " +
            "AND (:subjectId IS NULL OR subjectId = :subjectId) " +
            "AND (:keyword = '' OR $MATCHES_QUESTION_TEXT) " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit OFFSET :offset",
    )
    fun filterFlow(keyword: String, subjectId: Long?, limit: Int, offset: Int = 0): Flow<List<QuestionEntity>>

    @Query("DELETE FROM questions WHERE deletedAt IS NOT NULL")
    suspend fun purgeAllTrash()

    @Query("SELECT COUNT(*) FROM questions WHERE deletedAt IS NULL AND dueAt <= :now")
    suspend fun dueCount(now: Long): Int

    @Query("UPDATE questions SET starred = :starred, updatedAt = :at WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean, at: Long)

    @Query("SELECT * FROM questions WHERE deletedAt IS NULL AND subjectId = :subjectId ORDER BY createdAt DESC")
    suspend fun bySubject(subjectId: Long): List<QuestionEntity>

    @Query("SELECT * FROM questions ORDER BY id")
    suspend fun allRaw(): List<QuestionEntity>

    @Query("DELETE FROM questions")
    suspend fun deleteAll()
}

@Dao
interface ReviewLogDao {
    @Insert
    suspend fun insert(log: ReviewLogEntity): Long

    @Query("SELECT * FROM review_logs WHERE questionId = :questionId ORDER BY reviewedAt DESC")
    suspend fun forQuestion(questionId: Long): List<ReviewLogEntity>

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :since")
    suspend fun countSince(since: Long): Int

    @Query("SELECT * FROM review_logs ORDER BY id")
    suspend fun allRaw(): List<ReviewLogEntity>

    @Query("DELETE FROM review_logs")
    suspend fun deleteAll()
}

@Dao
interface TagDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity): Long

    @Update
    suspend fun update(tag: TagEntity)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("SELECT * FROM tags ORDER BY name")
    suspend fun all(): List<TagEntity>

    @Query("SELECT * FROM tags ORDER BY name")
    fun allFlow(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(ref: QuestionTagCrossRef)

    @Delete
    suspend fun unlink(ref: QuestionTagCrossRef)

    @Query(
        "SELECT tags.* FROM tags INNER JOIN question_tags ON tags.id = question_tags.tagId " +
            "WHERE question_tags.questionId = :questionId ORDER BY tags.name",
    )
    suspend fun tagsForQuestion(questionId: Long): List<TagEntity>

    @Query(
        "SELECT questions.* FROM questions INNER JOIN question_tags ON questions.id = question_tags.questionId " +
            "WHERE question_tags.tagId = :tagId AND questions.deletedAt IS NULL ORDER BY questions.createdAt DESC",
    )
    suspend fun questionsWithTag(tagId: Long): List<QuestionEntity>

    @Query("SELECT * FROM tags ORDER BY id")
    suspend fun allRaw(): List<TagEntity>

    @Query("SELECT * FROM question_tags")
    suspend fun allLinks(): List<QuestionTagCrossRef>

    @Query("DELETE FROM tags")
    suspend fun deleteAll()

    @Query("DELETE FROM question_tags")
    suspend fun deleteAllLinks()
}

@Dao
interface OcrJobDao {
    @Insert
    suspend fun insert(job: OcrJobEntity): Long

    @Update
    suspend fun update(job: OcrJobEntity)

    @Query("SELECT * FROM ocr_jobs WHERE id = :id")
    suspend fun byId(id: Long): OcrJobEntity?

    @Query("SELECT * FROM ocr_jobs WHERE status = :status ORDER BY createdAt")
    suspend fun byStatus(status: String): List<OcrJobEntity>

    @Query("SELECT * FROM ocr_jobs ORDER BY createdAt DESC LIMIT 1")
    suspend fun latest(): OcrJobEntity?

    @Query("SELECT * FROM ocr_jobs ORDER BY id")
    suspend fun allRaw(): List<OcrJobEntity>

    @Query("DELETE FROM ocr_jobs")
    suspend fun deleteAll()
}
