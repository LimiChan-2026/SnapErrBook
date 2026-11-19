package com.cuotiben.app.scan

import android.graphics.Bitmap
import com.cuotiben.app.AppContainer
import com.cuotiben.app.draft.DraftEditor
import com.cuotiben.app.draft.DraftItem
import com.cuotiben.app.draft.DraftSessionStore
import com.cuotiben.app.image.enhancedForOcr
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.segmentation.OcrPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RecognitionOutput(
    val jobId: Long,
    val page: OcrPage,
    val drafts: List<DraftItem>,
    val bitmap: Bitmap,
)

/**
 * OCR → 切题 的统一流水线。结果落在 ocr_jobs（DRAFT），由结果页确认后再入库。
 */
class ScanPipeline(private val container: AppContainer) {

    suspend fun recognize(bitmap: Bitmap, source: String): RecognitionOutput {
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
            val drafts = withContext(Dispatchers.Default) {
                container.segmenter.segment(page).map { DraftEditor.fromQuestionDraft(it) }
            }

            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.DRAFT,
                rawJson = DraftSessionStore.draftsToJson(drafts),
            )
            return RecognitionOutput(jobId, page, drafts, bitmap)
        } catch (t: Throwable) {
            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.FAILED,
                error = t.message ?: t::class.java.simpleName,
            )
            throw t
        }
    }
}
