package com.cuotiben.data.mapper

import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import com.cuotiben.domain.model.OcrJob
import com.cuotiben.domain.model.Question
import com.cuotiben.domain.model.ReviewLog
import com.cuotiben.domain.model.Subject
import com.cuotiben.domain.model.Tag

fun QuestionEntity.toDomain(): Question = Question(
    id = id,
    subjectId = subjectId,
    stemText = stemText,
    answerText = answerText,
    analysisText = analysisText,
    imagePath = imagePath,
    answerImagePath = answerImagePath,
    source = source,
    grade = grade,
    difficulty = difficulty,
    mastery = mastery,
    starred = starred,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dueAt = dueAt,
    intervalDays = intervalDays,
    easeFactor = easeFactor,
    repetitions = repetitions,
    lapses = lapses,
    lastReviewedAt = lastReviewedAt,
    deletedAt = deletedAt,
)

fun Question.toEntity(): QuestionEntity = QuestionEntity(
    id = id,
    subjectId = subjectId,
    stemText = stemText,
    answerText = answerText,
    analysisText = analysisText,
    imagePath = imagePath,
    answerImagePath = answerImagePath,
    source = source,
    grade = grade,
    difficulty = difficulty,
    mastery = mastery,
    starred = starred,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dueAt = dueAt,
    intervalDays = intervalDays,
    easeFactor = easeFactor,
    repetitions = repetitions,
    lapses = lapses,
    lastReviewedAt = lastReviewedAt,
    deletedAt = deletedAt,
)

fun SubjectEntity.toDomain(): Subject = Subject(
    id = id,
    name = name,
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    archived = archived,
)

fun OcrJobEntity.toDomain(): OcrJob = OcrJob(
    id = id,
    imageUri = imageUri,
    status = status,
    engineId = engineId,
    rawJson = rawJson,
    error = error,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name, colorArgb = colorArgb)

fun ReviewLog.toEntity(): ReviewLogEntity = ReviewLogEntity(
    id = id,
    questionId = questionId,
    reviewedAt = reviewedAt,
    rating = rating,
    prevIntervalDays = prevIntervalDays,
    newIntervalDays = newIntervalDays,
    elapsedMs = elapsedMs,
)
