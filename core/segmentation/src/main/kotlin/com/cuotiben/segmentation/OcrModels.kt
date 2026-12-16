package com.cuotiben.segmentation

/**
 * 轴对齐矩形。坐标系与 OCR 输出一致：原点左上，单位 px。
 */
data class Box(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun union(other: Box): Box = Box(
        left = minOf(left, other.left),
        top = minOf(top, other.top),
        right = maxOf(right, other.right),
        bottom = maxOf(bottom, other.bottom),
    )

    fun pad(v: Float): Box = Box(left - v, top - v, right + v, bottom + v)
}

/**
 * OCR 识别出的一行。box 是行外接框。
 * angle 为该行相对水平的逆时针角度（度），未知时为 null；用于把横拍/倒置的页面旋正。
 */
data class OcrLine(
    val text: String,
    val box: Box,
    val confidence: Float? = null,
    val angle: Float? = null,
)

/**
 * 一整页 OCR 结果。
 */
data class OcrPage(
    val width: Int,
    val height: Int,
    val lines: List<OcrLine>,
    val engineId: String,
)

/**
 * 切题结果草稿。bbox 为题目区域（已含 padding）。
 */
data class QuestionDraft(
    val bbox: Box,
    val text: String,
    val lineIndices: List<Int>,
    val confidence: Float,
    val number: Int? = null,
)
