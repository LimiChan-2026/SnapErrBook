package com.cuotiben.domain.model

data class Subject(
    val id: Long = 0,
    val name: String,
    val colorArgb: Int,
    val sortOrder: Int,
    val archived: Boolean = false,
)

data class Question(
    val id: Long = 0,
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

data class ReviewLog(
    val id: Long = 0,
    val questionId: Long,
    val reviewedAt: Long,
    val rating: Int,
    val prevIntervalDays: Int,
    val newIntervalDays: Int,
    val elapsedMs: Long,
)

data class Tag(
    val id: Long = 0,
    val name: String,
    val colorArgb: Int,
)

data class OcrJob(
    val id: Long = 0,
    val imageUri: String,
    val status: String,
    val engineId: String,
    val rawJson: String? = null,
    val error: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

object OcrJobStatuses {
    const val QUEUED = "QUEUED"
    const val PREPROCESSING = "PREPROCESSING"
    const val RECOGNIZING = "RECOGNIZING"
    const val SEGMENTING = "SEGMENTING"
    const val DRAFT = "DRAFT"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}
