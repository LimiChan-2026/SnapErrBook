package com.cuotiben.image

/**
 * 纸张四角检测 v0：Otsu 二值化 → 最大亮连通域 → 四个极值点。
 *
 * 对凸的纸张区域（含透视/旋转）是精确的；背景过亮或没有明显纸张时返回 null，
 * 由 UI 让用户手动拖角兜底。
 */
object QuadDetector {

    fun detect(image: GrayImage, minAreaRatio: Float = 0.2f): Quad? {
        val threshold = otsuThreshold(image)
        val w = image.width
        val h = image.height
        val n = w * h
        val labels = IntArray(n)
        val queue = IntArray(n)

        var label = 0
        var bestLabel = 0
        var bestCount = 0

        for (start in 0 until n) {
            if (labels[start] != 0 || (image.pixels[start].toInt() and 0xFF) <= threshold) continue
            label++
            var head = 0
            var tail = 0
            queue[tail++] = start
            labels[start] = label
            var count = 0
            while (head < tail) {
                val idx = queue[head++]
                count++
                val x = idx % w
                val y = idx / w
                if (x > 0) enqueue(idx - 1, label, image, threshold, labels, queue, tail).let { if (it > tail) tail = it }
                if (x < w - 1) enqueue(idx + 1, label, image, threshold, labels, queue, tail).let { if (it > tail) tail = it }
                if (y > 0) enqueue(idx - w, label, image, threshold, labels, queue, tail).let { if (it > tail) tail = it }
                if (y < h - 1) enqueue(idx + w, label, image, threshold, labels, queue, tail).let { if (it > tail) tail = it }
            }
            if (count > bestCount) {
                bestCount = count
                bestLabel = label
            }
        }

        if (bestLabel == 0) return null
        if (bestCount.toFloat() / n < minAreaRatio) return null

        var tl = Int.MAX_VALUE
        var br = Int.MIN_VALUE
        var tr = Int.MIN_VALUE
        var bl = Int.MAX_VALUE
        var tlP = Point(0f, 0f)
        var brP = Point(0f, 0f)
        var trP = Point(0f, 0f)
        var blP = Point(0f, 0f)

        for (i in 0 until n) {
            if (labels[i] != bestLabel) continue
            val x = i % w
            val y = i / w
            val sum = x + y
            val diff = x - y
            if (sum < tl) { tl = sum; tlP = Point(x.toFloat(), y.toFloat()) }
            if (sum > br) { br = sum; brP = Point(x.toFloat(), y.toFloat()) }
            if (diff > tr) { tr = diff; trP = Point(x.toFloat(), y.toFloat()) }
            if (diff < bl) { bl = diff; blP = Point(x.toFloat(), y.toFloat()) }
        }

        val quad = Quad(tlP, trP, brP, blP)
        val minSide = minOf(w, h) * 0.1f
        if (quad.isDegenerate(minSide)) return null
        if (quad.area < n * minAreaRatio) return null
        return quad
    }

    private fun enqueue(
        idx: Int,
        label: Int,
        image: GrayImage,
        threshold: Int,
        labels: IntArray,
        queue: IntArray,
        tail: Int,
    ): Int {
        if (labels[idx] != 0) return tail
        if ((image.pixels[idx].toInt() and 0xFF) <= threshold) return tail
        labels[idx] = label
        queue[tail] = idx
        return tail + 1
    }

    fun otsuThreshold(image: GrayImage): Int {
        val hist = image.histogram()
        val total = image.width * image.height
        var sumAll = 0.0
        for (i in 0 until 256) sumAll += i.toDouble() * hist[i]

        var sumB = 0.0
        var wB = 0
        var best = 0.0
        var threshold = 127
        for (t in 0 until 256) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += t.toDouble() * hist[t]
            val mB = sumB / wB
            val mF = (sumAll - sumB) / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > best) {
                best = between
                threshold = t
            }
        }
        return threshold
    }
}
