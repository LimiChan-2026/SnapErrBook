package com.cuotiben.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import com.cuotiben.segmentation.PageOrientation
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * ML Kit 中文 bundle 实现：离线、不依赖 GMS 模型下载。
 */
class MlKitOcrEngine : OcrEngine {

    override val id: String = "mlkit-chinese-bundled"

    private val recognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    override suspend fun recognize(bitmap: Bitmap, hints: OcrHints): OcrPage =
        suspendCancellableCoroutine { cont ->
            val input = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(input)
                .addOnSuccessListener { text ->
                    cont.resume(text.toOcrPage(bitmap.width, bitmap.height, id))
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }

    override suspend fun isAvailable(): Boolean = true
}

/**
 * 行角度（顺时针约定）。竖排文字以首末字符的阅读方向为准（左右两种横拍方向都能区分），
 * ML Kit 行角度仅作兜底（主要用于倒置 180° 的判断）。
 */
private fun lineAngle(line: Text.Line): Float? {
    val elements = line.elements
    val reading = if (elements.size >= 2) {
        PageOrientation.readingAngle(elements.first().boundingBox?.toBox(), elements.last().boundingBox?.toBox())
    } else {
        null
    }
    if (reading != null && reading != 0f) return reading
    return line.angle.takeIf { !it.isNaN() } ?: reading
}

private fun Rect.toBox(): Box = Box(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

internal fun Text.toOcrPage(width: Int, height: Int, engineId: String): OcrPage {
    val lines = mutableListOf<OcrLine>()
    textBlocks.forEach { block ->
        block.lines.forEach { line ->
            val rect = line.boundingBox ?: return@forEach
            lines += OcrLine(
                text = line.text,
                box = Box(
                    left = rect.left.toFloat(),
                    top = rect.top.toFloat(),
                    right = rect.right.toFloat(),
                    bottom = rect.bottom.toFloat(),
                ),
                confidence = null,
                angle = lineAngle(line),
            )
        }
    }
    lines.sortWith(compareBy({ it.box.top }, { it.box.left }))
    return OcrPage(width = width, height = height, lines = lines, engineId = engineId)
}
