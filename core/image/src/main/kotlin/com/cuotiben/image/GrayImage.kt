package com.cuotiben.image

/**
 * 8 位灰度图，纯 Kotlin（不依赖 Android）。
 */
class GrayImage(
    val width: Int,
    val height: Int,
    val pixels: ByteArray,
) {
    init {
        require(width > 0 && height > 0) { "尺寸必须为正" }
        require(pixels.size == width * height) { "pixels 长度与尺寸不符" }
    }

    fun at(x: Int, y: Int): Int = pixels[y * width + x].toInt() and 0xFF

    fun histogram(): IntArray {
        val hist = IntArray(256)
        for (p in pixels) hist[p.toInt() and 0xFF]++
        return hist
    }
}

data class Point(val x: Float, val y: Float)

/**
 * 纸张四角，顺序固定：左上 → 右上 → 右下 → 左下。
 */
data class Quad(
    val topLeft: Point,
    val topRight: Point,
    val bottomRight: Point,
    val bottomLeft: Point,
) {
    val points: List<Point> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    val area: Float get() {
        val pts = points
        var sum = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += a.x * b.y - b.x * a.y
        }
        return kotlin.math.abs(sum) / 2f
    }

    fun isDegenerate(minDimension: Float): Boolean {
        val pts = points
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            val dx = a.x - b.x
            val dy = a.y - b.y
            if (kotlin.math.sqrt(dx * dx + dy * dy) < minDimension) return true
        }
        return false
    }
}
