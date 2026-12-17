package com.cuotiben.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageEnhancerTest {

    private val w = 120
    private val h = 120

    private fun page(
        background: (Int, Int) -> Int,
        text: (Int, Int) -> Boolean,
    ): GrayImage {
        val px = ByteArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val v = if (text(x, y)) 60 else background(x, y)
                px[y * w + x] = v.toByte()
            }
        }
        return GrayImage(w, h, px)
    }

    private fun isStroke(x: Int, y: Int): Boolean {
        // 三条“文字”横线
        return (y in 20..24 || y in 55..59 || y in 90..94) && x in 15..104
    }

    @Test
    fun toGrayUsesLuminance() {
        val argb = intArrayOf(
            (255 shl 24) or (255 shl 16) or (255 shl 8) or 255,
            (255 shl 24),
            (255 shl 24) or (255 shl 16),
        )
        val gray = ImageEnhancer.toGray(argb, 3, 1)
        assertEquals(255, gray.at(0, 0))
        assertEquals(0, gray.at(1, 0))
        assertTrue(gray.at(2, 0) in 74..78) // 红色亮度约 76
    }

    @Test
    fun uniformPageBecomesBrightAfterShadowRemoval() {
        val img = page(background = { _, _ -> 200 }, text = ::isStroke)
        val flat = ImageEnhancer.removeShadow(img, blockSize = 31)
        // 背景被拉亮
        assertTrue("bg=${flat.at(5, 5)}", flat.at(5, 5) >= 245)
        // 文字仍显著更暗
        assertTrue("text=${flat.at(50, 22)}", flat.at(50, 22) < 180)
    }

    @Test
    fun gradientShadowIsFlattened() {
        val img = page(background = { x, _ -> 150 + x / 2 }, text = ::isStroke)
        val flat = ImageEnhancer.removeShadow(img, blockSize = 41)
        val samples = listOf(flat.at(5, 5), flat.at(60, 5), flat.at(115, 5))
        val spread = samples.max() - samples.min()
        assertTrue("samples=$samples spread=$spread", spread <= 30)
        assertTrue(samples.all { it >= 220 })
    }

    @Test
    fun adaptiveThresholdSeparatesLowContrastText() {
        val img = page(background = { _, _ -> 200 }, text = ::isStroke)
        val bin = ImageEnhancer.adaptiveThreshold(img, blockSize = 31, c = 8)
        // 文字内部为 0
        assertEquals(0, bin.at(50, 22))
        // 背景为 255
        assertEquals(255, bin.at(5, 5))
    }

    @Test
    fun adaptiveThresholdOnShadowedPageStillFindsText() {
        val img = page(background = { x, _ -> 150 + x / 2 }, text = ::isStroke)
        val flat = ImageEnhancer.removeShadow(img, blockSize = 41)
        val bin = ImageEnhancer.adaptiveThreshold(flat, blockSize = 31, c = 8)
        assertEquals(0, bin.at(50, 22))
        assertEquals(255, bin.at(5, 5))
    }
}
