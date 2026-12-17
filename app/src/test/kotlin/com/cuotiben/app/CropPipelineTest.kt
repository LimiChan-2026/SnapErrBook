package com.cuotiben.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Looper
import com.cuotiben.app.ui.viewmodel.CropViewModel
import com.cuotiben.ocr.OcrEngine
import com.cuotiben.ocr.OcrHints
import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * L3：待校正图 → 四角检测 → 透视校正 → OCR/切题 → 草稿会话。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CropPipelineTest {

    private val app get() = RuntimeEnvironment.getApplication() as SnapErrBookApplication
    private val container get() = app.container

    private class FakeOcrEngine : OcrEngine {
        override val id = "fake"
        override suspend fun isAvailable() = true

        override suspend fun recognize(bitmap: Bitmap, hints: OcrHints): OcrPage {
            val w = bitmap.width.toFloat()
            val h = bitmap.height.toFloat()
            val lineHeight = (h / 16f).coerceAtLeast(8f)
            fun line(text: String, top: Float) =
                OcrLine(text, Box(w * 0.05f, top, w * 0.85f, top + lineHeight), 0.9f)
            return OcrPage(
                width = bitmap.width,
                height = bitmap.height,
                lines = listOf(
                    line("1. 第一题", h * 0.10f),
                    line("2. 第二题", h * 0.40f),
                    line("3. 第三题", h * 0.75f),
                ),
                engineId = id,
            )
        }
    }

    private fun await(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(50)
        }
        throw AssertionError("timeout")
    }

    @Test
    fun detectsCornersWarpsAndProducesDrafts() = runBlocking {
        container.ocrEngine = FakeOcrEngine()

        val bitmap = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(30, 30, 30))
        canvas.drawRect(50f, 80f, 350f, 520f, Paint().apply { color = Color.WHITE })
        assertEquals("canvas draw failed", Color.WHITE, bitmap.getPixel(200, 300))
        container.pendingImageStore = object : com.cuotiben.app.image.PendingImageStore(app) {
            override fun load(): Bitmap = bitmap
        }

        val viewModel = CropViewModel(container)
        await { !viewModel.state.value.loading }

        val corners = viewModel.state.value.corners
        assertEquals(4, corners.size)
        val expected = listOf(
            0.125f to 0.1333f,
            0.875f to 0.1333f,
            0.875f to 0.8667f,
            0.125f to 0.8667f,
        )
        corners.zip(expected).forEach { (actual, exp) ->
            assertTrue(
                "corner ${actual.x},${actual.y} vs ${exp.first},${exp.second}",
                abs(actual.x - exp.first) < 0.05f && abs(actual.y - exp.second) < 0.05f,
            )
        }

        viewModel.confirm()
        await(15_000) {
            viewModel.state.value.doneCount != null || viewModel.state.value.error != null
        }
        assertNull(viewModel.state.value.error)
        assertEquals(3, container.draftSession.drafts.size)
        assertEquals(3, viewModel.state.value.doneCount)
    }
}
