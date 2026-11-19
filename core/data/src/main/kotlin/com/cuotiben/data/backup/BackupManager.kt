package com.cuotiben.data.backup

import androidx.room.withTransaction
import com.cuotiben.data.CuotiBenDatabase
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.QuestionTagCrossRef
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * 数据库全量导出/导入（JSON）。图片文件由上层打包进 ZIP。
 * 导入为整体替换：先清空六表，再按原 id 写回。
 */
class BackupManager(private val db: CuotiBenDatabase) {

    suspend fun exportJson(): String {
        val subjects = db.subjectDao().allRaw()
        val questions = db.questionDao().allRaw()
        val logs = db.reviewLogDao().allRaw()
        val tags = db.tagDao().allRaw()
        val links = db.tagDao().allLinks()
        val jobs = db.ocrJobDao().allRaw()

        val root = JSONObject()
        root.put("version", 1)
        root.put("subjects", JSONArray().apply { subjects.forEach { put(it.toJson()) } })
        root.put("questions", JSONArray().apply { questions.forEach { put(it.toJson()) } })
        root.put("reviewLogs", JSONArray().apply { logs.forEach { put(it.toJson()) } })
        root.put("tags", JSONArray().apply { tags.forEach { put(it.toJson()) } })
        root.put("questionTags", JSONArray().apply {
            links.forEach { link ->
                put(JSONObject().put("questionId", link.questionId).put("tagId", link.tagId))
            }
        })
        root.put("ocrJobs", JSONArray().apply { jobs.forEach { put(it.toJson()) } })
        return root.toString()
    }

    suspend fun importJson(json: String) {
        val root = JSONObject(json)
        db.withTransaction {
            db.tagDao().deleteAllLinks()
            db.tagDao().deleteAll()
            db.reviewLogDao().deleteAll()
            db.questionDao().deleteAll()
            db.subjectDao().deleteAll()
            db.ocrJobDao().deleteAll()

            parseArray(root, "subjects").forEach { db.subjectDao().insert(subjectFromJson(it)) }
            parseArray(root, "questions").forEach { db.questionDao().insert(questionFromJson(it)) }
            parseArray(root, "reviewLogs").forEach { db.reviewLogDao().insert(reviewLogFromJson(it)) }
            parseArray(root, "tags").forEach { db.tagDao().insert(tagFromJson(it)) }
            parseArray(root, "questionTags").forEach { o ->
                db.tagDao().link(QuestionTagCrossRef(o.getLong("questionId"), o.getLong("tagId")))
            }
            parseArray(root, "ocrJobs").forEach { db.ocrJobDao().insert(ocrJobFromJson(it)) }
        }
    }

    private fun parseArray(root: JSONObject, key: String): List<JSONObject> {
        val array = root.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.getJSONObject(it) }
    }

    private fun SubjectEntity.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("colorArgb", colorArgb)
        .put("sortOrder", sortOrder)
        .put("archived", archived)

    private fun subjectFromJson(o: JSONObject) = SubjectEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        colorArgb = o.getInt("colorArgb"),
        sortOrder = o.optInt("sortOrder", 0),
        archived = o.optBoolean("archived", false),
    )

    private fun QuestionEntity.toJson() = JSONObject()
        .put("id", id)
        .put("subjectId", subjectId)
        .put("stemText", stemText)
        .put("answerText", answerText ?: JSONObject.NULL)
        .put("analysisText", analysisText ?: JSONObject.NULL)
        .put("imagePath", imagePath ?: JSONObject.NULL)
        .put("answerImagePath", answerImagePath ?: JSONObject.NULL)
        .put("source", source ?: JSONObject.NULL)
        .put("grade", grade ?: JSONObject.NULL)
        .put("difficulty", difficulty)
        .put("mastery", mastery)
        .put("starred", starred)
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)
        .put("dueAt", dueAt)
        .put("intervalDays", intervalDays)
        .put("easeFactor", easeFactor.toDouble())
        .put("repetitions", repetitions)
        .put("lapses", lapses)
        .put("lastReviewedAt", lastReviewedAt ?: JSONObject.NULL)
        .put("deletedAt", deletedAt ?: JSONObject.NULL)

    private fun questionFromJson(o: JSONObject) = QuestionEntity(
        id = o.getLong("id"),
        subjectId = o.getLong("subjectId"),
        stemText = o.getString("stemText"),
        answerText = o.optStringOrNull("answerText"),
        analysisText = o.optStringOrNull("analysisText"),
        imagePath = o.optStringOrNull("imagePath"),
        answerImagePath = o.optStringOrNull("answerImagePath"),
        source = o.optStringOrNull("source"),
        grade = o.optStringOrNull("grade"),
        difficulty = o.optInt("difficulty", 3),
        mastery = o.optInt("mastery", 0),
        starred = o.optBoolean("starred", false),
        createdAt = o.getLong("createdAt"),
        updatedAt = o.getLong("updatedAt"),
        dueAt = o.getLong("dueAt"),
        intervalDays = o.optInt("intervalDays", 0),
        easeFactor = o.optDouble("easeFactor", 2.5).toFloat(),
        repetitions = o.optInt("repetitions", 0),
        lapses = o.optInt("lapses", 0),
        lastReviewedAt = o.optLongOrNull("lastReviewedAt"),
        deletedAt = o.optLongOrNull("deletedAt"),
    )

    private fun ReviewLogEntity.toJson() = JSONObject()
        .put("id", id)
        .put("questionId", questionId)
        .put("reviewedAt", reviewedAt)
        .put("rating", rating)
        .put("prevIntervalDays", prevIntervalDays)
        .put("newIntervalDays", newIntervalDays)
        .put("elapsedMs", elapsedMs)

    private fun reviewLogFromJson(o: JSONObject) = ReviewLogEntity(
        id = o.getLong("id"),
        questionId = o.getLong("questionId"),
        reviewedAt = o.getLong("reviewedAt"),
        rating = o.getInt("rating"),
        prevIntervalDays = o.optInt("prevIntervalDays", 0),
        newIntervalDays = o.optInt("newIntervalDays", 0),
        elapsedMs = o.optLong("elapsedMs", 0L),
    )

    private fun TagEntity.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("colorArgb", colorArgb)

    private fun tagFromJson(o: JSONObject) = TagEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        colorArgb = o.optInt("colorArgb", 0),
    )

    private fun OcrJobEntity.toJson() = JSONObject()
        .put("id", id)
        .put("imageUri", imageUri)
        .put("status", status)
        .put("engineId", engineId)
        .put("rawJson", rawJson ?: JSONObject.NULL)
        .put("error", error ?: JSONObject.NULL)
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)

    private fun ocrJobFromJson(o: JSONObject) = OcrJobEntity(
        id = o.getLong("id"),
        imageUri = o.getString("imageUri"),
        status = o.getString("status"),
        engineId = o.getString("engineId"),
        rawJson = o.optStringOrNull("rawJson"),
        error = o.optStringOrNull("error"),
        createdAt = o.getLong("createdAt"),
        updatedAt = o.optLong("updatedAt", o.getLong("createdAt")),
    )

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key, null)

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (isNull(key) || !has(key)) null else optLong(key, 0L)
}
