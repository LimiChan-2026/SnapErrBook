package com.cuotiben.app.scan

import android.graphics.Bitmap
import com.cuotiben.app.AppContainer
import com.cuotiben.app.image.enhancedForOcr
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * OCR → 切题 → 入库 的统一流水线。样例、导入、拍照都走这里。
 */
class ScanPipeline(private val container: AppContainer) {

    suspend fun process(bitmap: Bitmap, source: String): Int {
        val jobId = container.ocrJobRepository.create(source, container.ocrEngine.id)
        try {
            container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.RECOGNIZING)
            val ocrInput = withContext(Dispatchers.Default) { bitmap.enhancedForOcr() }
            val page = try {
                withContext(Dispatchers.Default) { container.ocrEngine.recognize(ocrInput) }
            } finally {
                if (ocrInput !== bitmap) ocrInput.recycle()
            }

            container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.SEGMENTING)
            val drafts = withContext(Dispatchers.Default) { container.segmenter.segment(page) }

            container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.DRAFT)
            container.subjectRepository.ensureDefaults()
            val subjectId = container.subjectRepository.all().first().id
            val now = System.currentTimeMillis()
            drafts.forEach { draft ->
                val cropped = cropToDraft(bitmap, draft.bbox.left, draft.bbox.top, draft.bbox.right, draft.bbox.bottom)
                val saved = container.imageStore.saveQuestionImage(cropped)
                if (cropped !== bitmap) cropped.recycle()
                container.questionRepository.insert(
                    Question(
                        subjectId = subjectId,
                        stemText = draft.text,
                        imagePath = saved.mainRelativePath,
                        createdAt = now,
                        updatedAt = now,
                        dueAt = now,
                    ),
                )
            }
            container.ocrJobRepository.updateStatus(jobId, OcrJobStatuses.DONE)
            return drafts.size
        } catch (t: Throwable) {
            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.FAILED,
                error = t.message ?: t::class.java.simpleName,
            )
            throw t
        }
    }

    private fun cropToDraft(bitmap: android.graphics.Bitmap, l: Float, t: Float, r: Float, b: Float): android.graphics.Bitmap {
        val left = l.toInt().coerceIn(0, bitmap.width - 1)
        val top = t.toInt().coerceIn(0, bitmap.height - 1)
        val right = r.toInt().coerceIn(left + 1, bitmap.width)
        val bottom = b.toInt().coerceIn(top + 1, bitmap.height)
        return android.graphics.Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
    }
}
