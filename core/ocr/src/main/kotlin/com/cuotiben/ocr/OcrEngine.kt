package com.cuotiben.ocr

import android.graphics.Bitmap
import com.cuotiben.segmentation.OcrPage

/**
 * OCR 引擎抽象。识别结果统一成纯 Kotlin 的 OcrPage，供 :core:segmentation 消费。
 */
interface OcrEngine {
    val id: String

    suspend fun recognize(bitmap: Bitmap, hints: OcrHints = OcrHints()): OcrPage

    suspend fun isAvailable(): Boolean
}

data class OcrHints(
    val preferVertical: Boolean = false,
)
