package com.cuotiben.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Looper
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cuotiben.ocr.OcrEngine
import com.cuotiben.ocr.OcrHints
import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking

/**
 * L3 端到端：内置样题 → 切题结果 → 拆分/删除 → 保存入库 → 错题列表。
 * 用假 OCR 引擎替代 ML Kit（Robolectric 无法跑 ML Kit native）。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class ResultFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as SnapErrBookApplication).container

    private class FakeOcrEngine : OcrEngine {
        override val id = "fake"
        override suspend fun isAvailable() = true

        override suspend fun recognize(bitmap: Bitmap, hints: OcrHints): OcrPage {
            fun line(text: String, top: Float) = OcrLine(text, Box(80f, top, 700f, top + 44f), 0.9f)
            return OcrPage(
                width = bitmap.width,
                height = bitmap.height,
                lines = listOf(
                    line("1. 计算 2+3 的值", 200f),
                    line("答：5", 244f),
                    line("2. 计算 7×8 的值", 420f),
                    line("答：56", 464f),
                    line("3. 求 12÷4 的值", 640f),
                    line("答：3", 684f),
                ),
                engineId = id,
            )
        }
    }

    private fun awaitDrafts(expected: Int) {
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (container.draftSession.drafts.size == expected) return
            Thread.sleep(100)
        }
        val job = runBlocking { container.ocrJobRepository.latest() }
        throw AssertionError(
            "drafts=" + container.draftSession.drafts.size +
                " expected=" + expected +
                " job=" + job?.status + " error=" + job?.error,
        )
    }

    @Test
    fun pipelineRecognizesSampleInRobolectric() {
        container.ocrEngine = FakeOcrEngine()
        val bitmap = container.assets.open("sample_exam.png").use {
            BitmapFactory.decodeStream(it)
        } ?: error("decode failed")
        val out = runBlocking { container.scanPipeline.recognize(bitmap, "test") }
        assertEquals(3, out.drafts.size)
    }

    @Test
    fun sampleFlowsThroughResultPageIntoDatabase() {
        container.ocrEngine = FakeOcrEngine()
        val assets = container.assets.list("")?.toList().orEmpty()
        assertTrue("assets=$assets", assets.contains("sample_exam.png"))

        rule.onNodeWithText("用内置样题体验").assertHasClickAction()
        rule.onNodeWithText("用内置样题体验").performClick()

        // 给协程与主线程若干轮机会；超时后打印语义树便于定位
        val probeDeadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < probeDeadline &&
            container.draftSession.drafts.size != 3
        ) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(100)
        }
        if (container.draftSession.drafts.size != 3) {
            val job = runBlocking { container.ocrJobRepository.latest() }
            val tree = rule.onRoot().printToString(maxDepth = 20)
            throw AssertionError("job=" + job?.status + " error=" + job?.error + "\n" + tree)
        }

        rule.onNodeWithText("切题结果").assertIsDisplayed()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))
            .performScrollToNode(hasText("地理"))
        rule.onNodeWithText("地理").assertIsDisplayed().performClick()

        // 拖动后 #1 只剩 1 行（不可拆），#2 有 2 行；拆 #2
        rule.onAllNodesWithText("拆分")[1].performClick()
        awaitDrafts(4)

        rule.onAllNodesWithText("删除")[2].performClick()
        awaitDrafts(3)

        rule.onNodeWithText("保存").performClick()
        val saveDeadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < saveDeadline &&
            container.draftSession.drafts.isNotEmpty()
        ) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(100)
        }
        assertTrue("session not cleared", container.draftSession.drafts.isEmpty())
        rule.onNodeWithText("搜索题干 / 答案 / 解析").assertIsDisplayed()

        runBlocking {
            val geographyId = container.subjectRepository.all().single { it.name == "地理" }.id
            assertEquals(List(3) { geographyId }, container.questionRepository.page().map { it.subjectId })
        }

        // 回归：曾因 saveState/restoreState 恢复到错题栈，点「拍照」落到「错题」
        rule.onNodeWithText("拍照").performClick()
        rule.onNodeWithText("拍照录题").assertIsDisplayed()
    }
}
