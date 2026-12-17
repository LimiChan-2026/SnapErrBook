package com.cuotiben.app.scan

import android.graphics.Bitmap
import com.cuotiben.app.AppContainer
import com.cuotiben.app.draft.DraftEditor
import com.cuotiben.app.draft.DraftItem
import com.cuotiben.app.draft.DraftSessionStore
import com.cuotiben.app.image.applyOrientation
import com.cuotiben.app.image.enhancedForOcr
import com.cuotiben.domain.model.OcrJobStatuses
import com.cuotiben.segmentation.OcrPage
import com.cuotiben.segmentation.PageOrientation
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
            var input = bitmap
            var page = recognize(input)

            // 横拍/倒置的页面：按文字方向旋正后重新识别，保证后续切题与保存的题目图都是正立竖版
            val rotation = PageOrientation.rotationDegrees(page)
            if (rotation != 0) {
                input = withContext(Dispatchers.Default) { input.applyOrientation(exifFor(rotation)) }
                page = recognize(input)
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
            return RecognitionOutput(jobId, page, drafts, input)
        } catch (t: Throwable) {
            container.ocrJobRepository.updateStatus(
                jobId,
                OcrJobStatuses.FAILED,
                error = t.message ?: t::class.java.simpleName,
            )
            throw t
        }
    }

    private suspend fun recognize(bitmap: Bitmap): OcrPage {
        val ocrInput = withContext(Dispatchers.Default) { bitmap.enhancedForOcr() }
        return try {
            withContext(Dispatchers.Default) { container.ocrEngine.recognize(ocrInput) }
        } finally {
            if (ocrInput !== bitmap) ocrInput.recycle()
        }
    }

    /** 顺时针角度 → EXIF orientation 常量（6=90°，3=180°，8=270°）。 */
    private fun exifFor(rotation: Int): Int = when (rotation) {
        90 -> 6
        180 -> 3
        270 -> 8
        else -> 0
    }
}
