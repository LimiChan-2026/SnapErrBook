package com.cuotiben.image

/**
 * 轻量图像增强：灰度、去阴影（局部背景归一化）、自适应阈值。
 * 全部基于积分图，纯 Kotlin，便于单测。
 */
object ImageEnhancer {

    fun toGray(argb: IntArray, width: Int, height: Int): GrayImage {
        require(argb.size == width * height)
        val out = ByteArray(argb.size)
        for (i in argb.indices) {
            val c = argb[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            out[i] = ((r * 299 + g * 587 + b * 114) / 1000).toByte()
        }
        return GrayImage(width, height, out)
    }

    /**
     * 去阴影：每个像素除以局部背景均值再归一到 255。均匀纸面会被拉成亮白，
     * 文字仍保留相对暗度。
     */
    fun removeShadow(gray: GrayImage, blockSize: Int = 64): GrayImage {
        val w = gray.width
        val h = gray.height
        val integral = integralImage(gray)
        val out = ByteArray(w * h)
        val radius = (blockSize / 2).coerceAtLeast(1)

        for (y in 0 until h) {
            val y0 = (y - radius).coerceAtLeast(0)
            val y1 = (y + radius).coerceAtMost(h - 1)
            for (x in 0 until w) {
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(w - 1)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val sum = boxSum(integral, w, x0, y0, x1, y1)
                val mean = (sum / area).coerceAtLeast(1.0)
                val v = (gray.at(x, y) * 255.0 / mean).toInt().coerceIn(0, 255)
                out[y * w + x] = v.toByte()
            }
        }
        return GrayImage(w, h, out)
    }

    /**
     * 自适应阈值：比局部均值暗 c 以上的判为墨迹（0），其余为纸面（255）。
     */
    fun adaptiveThreshold(gray: GrayImage, blockSize: Int = 31, c: Int = 10): GrayImage {
        val w = gray.width
        val h = gray.height
        val integral = integralImage(gray)
        val out = ByteArray(w * h)
        val radius = (blockSize / 2).coerceAtLeast(1)

        for (y in 0 until h) {
            val y0 = (y - radius).coerceAtLeast(0)
            val y1 = (y + radius).coerceAtMost(h - 1)
            for (x in 0 until w) {
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(w - 1)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val mean = boxSum(integral, w, x0, y0, x1, y1) / area
                out[y * w + x] = if (gray.at(x, y) < mean - c) 0.toByte() else 255.toByte()
            }
        }
        return GrayImage(w, h, out)
    }

    private fun integralImage(gray: GrayImage): DoubleArray {
        val w = gray.width
        val h = gray.height
        val integral = DoubleArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0.0
            for (x in 0 until w) {
                rowSum += gray.at(x, y)
                integral[(y + 1) * (w + 1) + (x + 1)] =
                    integral[y * (w + 1) + (x + 1)] + rowSum
            }
        }
        return integral
    }

    private fun boxSum(integral: DoubleArray, w: Int, x0: Int, y0: Int, x1: Int, y1: Int): Double {
        val stride = w + 1
        val a = integral[y0 * stride + x0]
        val b = integral[y0 * stride + (x1 + 1)]
        val c = integral[(y1 + 1) * stride + x0]
        val d = integral[(y1 + 1) * stride + (x1 + 1)]
        return d - b - c + a
    }
}
