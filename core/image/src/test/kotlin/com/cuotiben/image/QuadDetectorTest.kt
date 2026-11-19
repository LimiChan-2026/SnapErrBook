package com.cuotiben.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class QuadDetectorTest {

    private val w = 400
    private val h = 500

    private fun blank(background: Int) =
        GrayImage(w, h, ByteArray(w * h) { background.toByte() })

    private fun fillQuad(image: GrayImage, quad: Quad, value: Int) {
        val pts = quad.points
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                if (inside(pts, x + 0.5f, y + 0.5f)) {
                    image.pixels[y * image.width + x] = value.toByte()
                }
            }
        }
    }

    private fun inside(pts: List<Point>, px: Float, py: Float): Boolean {
        var sign = 0
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            val cross = (b.x - a.x) * (py - a.y) - (b.y - a.y) * (px - a.x)
            if (abs(cross) < 1e-4f) continue
            val s = if (cross > 0) 1 else -1
            if (sign == 0) sign = s else if (sign != s) return false
        }
        return true
    }

    private fun assertCornersNear(expected: Quad, actual: Quad, tolerance: Float = 6f) {
        val pairs = expected.points.zip(actual.points)
        pairs.forEach { (e, a) ->
            assertTrue(
                "expected ($e, ${e.y}) got (${a.x}, ${a.y})",
                abs(e.x - a.x) <= tolerance && abs(e.y - a.y) <= tolerance,
            )
        }
    }

    private fun quad(tl: Pair<Int, Int>, tr: Pair<Int, Int>, br: Pair<Int, Int>, bl: Pair<Int, Int>) =
        Quad(
            Point(tl.first.toFloat(), tl.second.toFloat()),
            Point(tr.first.toFloat(), tr.second.toFloat()),
            Point(br.first.toFloat(), br.second.toFloat()),
            Point(bl.first.toFloat(), bl.second.toFloat()),
        )

    @Test
    fun axisAlignedPage() {
        val img = blank(30)
        val expected = quad(60 to 50, 340 to 50, 340 to 450, 60 to 450)
        fillQuad(img, expected, 240)
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(expected, detected!!)
    }

    @Test
    fun rotatedPageBy30Degrees() {
        val img = blank(25)
        val expected = quad(150 to 60, 360 to 170, 260 to 430, 50 to 320)
        fillQuad(img, expected, 230)
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(expected, detected!!, tolerance = 8f)
    }

    @Test
    fun perspectiveTrapezoid() {
        val img = blank(35)
        val expected = quad(100 to 50, 300 to 50, 360 to 450, 40 to 450)
        fillQuad(img, expected, 250)
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(expected, detected!!, tolerance = 8f)
    }

    @Test
    fun pageWithDarkTextLines() {
        val img = blank(30)
        val page = quad(50 to 40, 350 to 40, 350 to 460, 50 to 460)
        fillQuad(img, page, 245)
        // 模拟文字：页面内部的暗色横条
        for (y in 80 until 440 step 40) {
            for (x in 90 until 330) {
                img.pixels[y * w + x] = 20
                img.pixels[(y + 6) * w + x] = 20
            }
        }
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(page, detected!!, tolerance = 6f)
    }

    @Test
    fun lowContrastPage() {
        val img = blank(80)
        val expected = quad(70 to 60, 330 to 60, 330 to 440, 70 to 440)
        fillQuad(img, expected, 200)
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(expected, detected!!, tolerance = 8f)
    }

    @Test
    fun fullBleedPage() {
        val img = blank(20)
        val expected = quad(0 to 0, w - 1 to 0, w - 1 to h - 1, 0 to h - 1)
        fillQuad(img, expected, 250)
        val detected = QuadDetector.detect(img)
        assertNotNull(detected)
        assertCornersNear(expected, detected!!, tolerance = 4f)
    }

    @Test
    fun blankDarkImageReturnsNull() {
        assertNull(QuadDetector.detect(blank(20)))
    }

    @Test
    fun tinyBrightSpotReturnsNull() {
        val img = blank(20)
        fillQuad(img, quad(10 to 10, 30 to 10, 30 to 30, 10 to 30), 250)
        assertNull(QuadDetector.detect(img))
    }

    @Test
    fun otsuSplitsBimodalHistogram() {
        val img = blank(40)
        fillQuad(img, quad(50 to 50, 350 to 50, 350 to 450, 50 to 450), 230)
        val t = QuadDetector.otsuThreshold(img)
        assertTrue("threshold $t", t in 40..229)
    }

    @Test
    fun areaIsComputedFromCorners() {
        val q = quad(0 to 0, 100 to 0, 100 to 50, 0 to 50)
        assertEquals(5000f, q.area, 1f)
    }
}
