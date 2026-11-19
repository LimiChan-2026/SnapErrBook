package com.cuotiben.ocr

import android.graphics.Bitmap
import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrEngineContractTest {

    private class FakeEngine : OcrEngine {
        override val id = "fake"

        override suspend fun recognize(bitmap: Bitmap, hints: OcrHints): OcrPage =
            OcrPage(
                width = 100,
                height = 200,
                lines = listOf(
                    OcrLine("1. 题目", Box(0f, 0f, 50f, 10f), 0.9f),
                ),
                engineId = id,
            )

        override suspend fun isAvailable(): Boolean = true
    }

    @Test
    fun engineContractExposesIdAndAvailability() = runBlocking {
        val engine: OcrEngine = FakeEngine()
        assertEquals("fake", engine.id)
        assertTrue(engine.isAvailable())
    }

    @Test
    fun pageModelCarriesLinesAndEngineId() {
        val page = OcrPage(
            width = 100,
            height = 200,
            lines = listOf(OcrLine("1. 题目", Box(0f, 0f, 50f, 10f), 0.9f)),
            engineId = "fake",
        )
        assertEquals("fake", page.engineId)
        assertEquals(1, page.lines.size)
        assertEquals(50f, page.lines[0].box.width, 0.001f)
    }
}
