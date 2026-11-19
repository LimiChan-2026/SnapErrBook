package com.cuotiben.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Int,
    val sortOrder: Int,
    val archived: Boolean = false,
)

@Entity(
    tableName = "questions",
    indices = [Index("subjectId"), Index("dueAt"), Index("createdAt"), Index("mastery")],
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val stemText: String,
    val answerText: String? = null,
    val analysisText: String? = null,
    val imagePath: String? = null,
    val answerImagePath: String? = null,
    val source: String? = null,
    val grade: String? = null,
    val difficulty: Int = 3,
    val mastery: Int = 0,
    val starred: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val dueAt: Long,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val lastReviewedAt: Long? = null,
    val deletedAt: Long? = null,
)

@Entity(tableName = "review_logs", indices = [Index("questionId"), Index("reviewedAt")])
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val reviewedAt: Long,
    val rating: Int,
    val prevIntervalDays: Int,
    val newIntervalDays: Int,
    val elapsedMs: Long,
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Int,
)

@Entity(tableName = "question_tags", primaryKeys = ["questionId", "tagId"])
data class QuestionTagCrossRef(val questionId: Long, val tagId: Long)

@Entity(tableName = "ocr_jobs", indices = [Index("status")])
data class OcrJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val imageUri: String,
    val status: String,
    val engineId: String,
    val rawJson: String? = null,
    val error: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

object OcrJobStatus {
    const val QUEUED = "QUEUED"
    const val PREPROCESSING = "PREPROCESSING"
    const val RECOGNIZING = "RECOGNIZING"
    const val SEGMENTING = "SEGMENTING"
    const val DRAFT = "DRAFT"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}
