package com.cuotiben.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PerspectiveWarperTest {

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a shl 24) or (r shl 16) or (g shl 8) or b

    private fun quadOf(w: Int, h: Int) = Quad(
        Point(0f, 0f),
        Point((w - 1).toFloat(), 0f),
        Point((w - 1).toFloat(), (h - 1).toFloat()),
        Point(0f, (h - 1).toFloat()),
    )

    @Test
    fun identityWarpPreservesImage() {
        val w = 60
        val h = 80
        val src = IntArray(w * h) { i ->
            val x = i % w
            val y = i / w
            argb(255, x * 3 and 0xFF, y * 2 and 0xFF, 128)
        }
        val out = PerspectiveWarper.warpArgb(src, w, h, quadOf(w, h), w, h)
        var maxDiff = 0
        for (i in src.indices) {
            for (shift in intArrayOf(16, 8, 0)) {
                val a = (src[i] shr shift) and 0xFF
                val b = (out[i] shr shift) and 0xFF
                maxDiff = maxOf(maxDiff, abs(a - b))
            }
        }
        assertTrue("maxDiff=$maxDiff", maxDiff <= 2)
    }

    @Test
    fun extractsSubRegionExactly() {
        val w = 200
        val h = 200
        val white = argb(255, 255, 255, 255)
        val red = argb(255, 220, 20, 20)
        val src = IntArray(w * h) { white }
        for (y in 50 until 150) {
            for (x in 50 until 150) {
                src[y * w + x] = red
            }
        }
        val quad = Quad(
            Point(50f, 50f),
            Point(149f, 50f),
            Point(149f, 149f),
            Point(50f, 149f),
        )
        val out = PerspectiveWarper.warpArgb(src, w, h, quad, 100, 100)
        assertEquals(100 * 100, out.size)
        // 内部抽样应全为红色
        for (y in 5 until 95 step 10) {
            for (x in 5 until 95 step 10) {
                val c = out[y * 100 + x]
                assertEquals("x=$x y=$y", 220, (c shr 16) and 0xFF)
                assertEquals("x=$x y=$y", 20, (c shr 8) and 0xFF)
            }
        }
    }

    @Test
    fun warpingSmallerKeepsAverageColor() {
        val w = 120
        val h = 120
        val green = argb(255, 0, 180, 0)
        val src = IntArray(w * h) { green }
        val out = PerspectiveWarper.warpArgb(src, w, h, quadOf(w, h), 30, 30)
        out.forEach { c ->
            assertEquals(0, (c shr 16) and 0xFF)
            assertTrue(((c shr 8) and 0xFF) in 178..182)
        }
    }

    @Test
    fun perspectiveQuadMapsCorners() {
        val w = 300
        val h = 400
        val blue = argb(255, 30, 30, 200)
        val src = IntArray(w * h) { blue }
        // 透视梯形
        val quad = Quad(
            Point(40f, 30f),
            Point(260f, 50f),
            Point(280f, 380f),
            Point(20f, 360f),
        )
        val out = PerspectiveWarper.warpArgb(src, w, h, quad, 120, 160)
        // 全是纯色，四角应保持蓝色（采样落在四边形内）
        for (p in intArrayOf(0, 119, out.size - 120, out.size - 1)) {
            val c = out[p]
            assertEquals(200, c and 0xFF)
            assertEquals(30, (c shr 16) and 0xFF)
        }
    }

    @Test
    fun outsideQuadUsesBackground() {
        val w = 100
        val h = 100
        val src = IntArray(w * h) { argb(255, 0, 0, 0) }
        val quad = Quad(
            Point(10f, 10f),
            Point(50f, 10f),
            Point(50f, 50f),
            Point(10f, 50f),
        )
        val bg = argb(255, 255, 255, 255)
        val out = PerspectiveWarper.warpArgb(src, w, h, quad, 100, 100, background = bg)
        // 不能出现未定义的黑边：要么黑（图内），要么白（背景）
        out.forEach { c ->
            val v = c and 0xFF
            assertTrue("value=$v", v == 0 || v == 255)
        }
    }
}
