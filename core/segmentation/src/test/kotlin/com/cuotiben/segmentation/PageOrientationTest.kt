package com.cuotiben.segmentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageOrientationTest {

    private fun page(vararg angles: Float?) = OcrPage(
        width = 1600,
        height = 1200,
        lines = angles.mapIndexed { i, a ->
            OcrLine("第${i}行", Box(100f * i, 100f, 300f * i + 200f, 130f), 0.9f, a)
        },
        engineId = "test",
    )

    @Test
    fun uprightPageIsNotRotated() {
        assertEquals(0, PageOrientation.rotationDegrees(page(0f, 2f, -3f)))
    }

    @Test
    fun sidewaysPageIsRotatedToUpright() {
        assertEquals(90, PageOrientation.rotationDegrees(page(90f, 88f, 91f, 90f)))
        assertEquals(270, PageOrientation.rotationDegrees(page(-90f, -92f, -89f)))
    }

    @Test
    fun upsideDownPageIsRotated180() {
        assertEquals(180, PageOrientation.rotationDegrees(page(180f, 179f, -180f)))
    }

    @Test
    fun mixedAnglesLeavePageAlone() {
        assertEquals(0, PageOrientation.rotationDegrees(page(90f, 0f, 0f)))
    }

    @Test
    fun missingAnglesLeavePageAlone() {
        assertEquals(0, PageOrientation.rotationDegrees(page(null, null)))
    }

    @Test
    fun readingAngleFromSymbolBoxes() {
        assertNull(PageOrientation.readingAngle(null, Box(0f, 0f, 1f, 1f)))
        assertNull(PageOrientation.readingAngle(Box(0f, 0f, 1f, 1f), Box(0.5f, 0.5f, 1.5f, 1.5f)))
        assertEquals(0f, PageOrientation.readingAngle(Box(0f, 0f, 10f, 10f), Box(20f, 1f, 30f, 11f)))
        assertEquals(90f, PageOrientation.readingAngle(Box(0f, 100f, 10f, 110f), Box(1f, 20f, 11f, 30f)))
        assertEquals(-90f, PageOrientation.readingAngle(Box(0f, 20f, 10f, 30f), Box(1f, 100f, 11f, 110f)))
    }
}
