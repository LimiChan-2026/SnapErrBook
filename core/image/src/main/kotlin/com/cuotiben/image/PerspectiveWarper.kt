package com.cuotiben.image

/**
 * 四点透视校正（纯 Kotlin）。求 dest 矩形 → src 四边形的单应矩阵，逐像素双线性采样。
 */
object PerspectiveWarper {

    fun warpArgb(
        src: IntArray,
        srcWidth: Int,
        srcHeight: Int,
        quad: Quad,
        outWidth: Int,
        outHeight: Int,
        background: Int = 0xFFFFFFFF.toInt(),
    ): IntArray {
        require(src.size == srcWidth * srcHeight)
        require(outWidth > 0 && outHeight > 0)
        val h = computeHomography(outWidth, outHeight, quad)
        val out = IntArray(outWidth * outHeight)

        val maxX = (srcWidth - 1).toFloat()
        val maxY = (srcHeight - 1).toFloat()

        for (y in 0 until outHeight) {
            for (x in 0 until outWidth) {
                val denom = h[6] * x + h[7] * y + 1.0
                if (kotlin.math.abs(denom) < 1e-12) {
                    out[y * outWidth + x] = background
                    continue
                }
                val u = (h[0] * x + h[1] * y + h[2]) / denom
                val v = (h[3] * x + h[4] * y + h[5]) / denom
                if (u < -1.0 || v < -1.0 || u > srcWidth.toDouble() || v > srcHeight.toDouble()) {
                    out[y * outWidth + x] = background
                    continue
                }
                out[y * outWidth + x] = bilinear(src, srcWidth, srcHeight, u.toFloat().coerceIn(0f, maxX), v.toFloat().coerceIn(0f, maxY))
            }
        }
        return out
    }

    /** 返回 h[0..7]，h[8] 固定为 1。映射 (x,y) → (u,v)。 */
    private fun computeHomography(outW: Int, outH: Int, quad: Quad): DoubleArray {
        val dst = doubleArrayOf(
            0.0, 0.0,
            (outW - 1).toDouble(), 0.0,
            (outW - 1).toDouble(), (outH - 1).toDouble(),
            0.0, (outH - 1).toDouble(),
        )
        val src = doubleArrayOf(
            quad.topLeft.x.toDouble(), quad.topLeft.y.toDouble(),
            quad.topRight.x.toDouble(), quad.topRight.y.toDouble(),
            quad.bottomRight.x.toDouble(), quad.bottomRight.y.toDouble(),
            quad.bottomLeft.x.toDouble(), quad.bottomLeft.y.toDouble(),
        )

        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) {
            val x = dst[i * 2]
            val y = dst[i * 2 + 1]
            val u = src[i * 2]
            val v = src[i * 2 + 1]

            a[i * 2] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -x * u, -y * u, u)
            a[i * 2 + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -x * v, -y * v, v)
        }
        return solve(a)
    }

    private fun solve(a: Array<DoubleArray>): DoubleArray {
        val n = 8
        for (col in 0 until n) {
            var pivot = col
            for (r in col + 1 until n) {
                if (kotlin.math.abs(a[r][col]) > kotlin.math.abs(a[pivot][col])) pivot = r
            }
            if (pivot != col) {
                val tmp = a[col]
                a[col] = a[pivot]
                a[pivot] = tmp
            }
            val pv = a[col][col]
            if (kotlin.math.abs(pv) < 1e-12) continue
            for (c in col until 9) a[col][c] /= pv
            for (r in 0 until n) {
                if (r == col) continue
                val factor = a[r][col]
                if (factor == 0.0) continue
                for (c in col until 9) a[r][c] -= factor * a[col][c]
            }
        }
        return DoubleArray(n) { a[it][8] }
    }

    private fun bilinear(src: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val x0 = kotlin.math.floor(x).toInt().coerceIn(0, w - 1)
        val y0 = kotlin.math.floor(y).toInt().coerceIn(0, h - 1)
        val x1 = (x0 + 1).coerceAtMost(w - 1)
        val y1 = (y0 + 1).coerceAtMost(h - 1)
        val fx = x - x0
        val fy = y - y0

        val c00 = src[y0 * w + x0]
        val c10 = src[y0 * w + x1]
        val c01 = src[y1 * w + x0]
        val c11 = src[y1 * w + x1]

        val a = 1f - fx
        val b = 1f - fy
        val r = channel(c00, 16) * a * b + channel(c10, 16) * fx * b +
            channel(c01, 16) * a * fy + channel(c11, 16) * fx * fy
        val g = channel(c00, 8) * a * b + channel(c10, 8) * fx * b +
            channel(c01, 8) * a * fy + channel(c11, 8) * fx * fy
        val bl = channel(c00, 0) * a * b + channel(c10, 0) * fx * b +
            channel(c01, 0) * a * fy + channel(c11, 0) * fx * fy
        val al = channel(c00, 24) * a * b + channel(c10, 24) * fx * b +
            channel(c01, 24) * a * fy + channel(c11, 24) * fx * fy

        return (clamp(al) shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(bl)
    }

    private fun channel(color: Int, shift: Int): Float =
        ((color shr shift) and 0xFF).toFloat()

    private fun clamp(v: Float): Int = kotlin.math.round(v).toInt().coerceIn(0, 255)
}
