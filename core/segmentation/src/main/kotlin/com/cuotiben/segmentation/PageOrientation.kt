package com.cuotiben.segmentation

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 推断把一页 OCR 结果旋正所需的顺时针角度（0/90/180/270）。
 *
 * 行角度采用 ML Kit 的约定：相对水平的顺时针角度。0 正立，90 表示文字自上而下，-90 自下而上，180 倒置。
 * 把页面逆时针旋转同样的角度（即顺时针 360-angle）即可旋正。
 */
object PageOrientation {

    /** 由一行首末字符框推断阅读方向的逆时针角度；无法判断时返回 null。 */
    fun readingAngle(first: Box?, last: Box?): Float? {
        if (first == null || last == null) return null
        val dx = last.centerX - first.centerX
        val dy = last.centerY - first.centerY
        if (abs(dx) < 1f && abs(dy) < 1f) return null
        return when {
            abs(dx) >= abs(dy) -> 0f
            dy < 0f -> -90f
            else -> 90f
        }
    }

    /** 多数行角度一致时返回把页面旋正所需的顺时针角度（90 的倍数），否则返回 0 表示不动。 */
    fun rotationDegrees(page: OcrPage): Int {
        val angles = page.lines
            .filter { it.text.isNotBlank() }
            .mapNotNull { it.angle?.takeIf { a -> !a.isNaN() } }
            .map { snap(it) }
        if (angles.isEmpty()) return 0
        val best = angles.groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return 0
        if (best.value < angles.size * 0.6f) return 0
        return (360 - best.key).mod(360)
    }

    private fun snap(angle: Float): Int {
        val a = if (angle > 180f) angle - 360f else angle
        return ((a / 90f).roundToInt() * 90).mod(360)
    }
}
