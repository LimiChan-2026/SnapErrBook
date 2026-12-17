package com.cuotiben.app

import android.os.Looper
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * L3 端到端：打印与导出页默认全选，可逐题勾选 / 取消，支持全选与取消全选；
 * 未选任何题时导出与打印按钮不可用。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class ExportSelectionFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as SnapErrBookApplication).container

    private fun pump() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
    }

    private fun awaitText(text: String, timeoutMs: Long = 15_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            pump()
            if (rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(80)
        }
        throw AssertionError("未出现文本：$text")
    }

    private fun click(text: String) {
        rule.onNodeWithText(text).performClick()
        pump()
    }

    private fun tab(label: String) {
        rule.onNode(isSelectable() and hasText(label)).performClick()
        pump()
    }

    private val now = 1_700_000_000_000L

    private fun seed() = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjectId = container.subjectRepository.all().first().id
        listOf("导出题甲", "导出题乙", "导出题丙").forEachIndexed { i, stem ->
            container.questionRepository.insert(
                Question(
                    subjectId = subjectId,
                    stemText = stem,
                    createdAt = now - i,
                    updatedAt = now,
                    dueAt = now,
                ),
            )
        }
    }

    @Test
    fun selectQuestionsToExportAndSelectAll() {
        seed()
        tab("设置")
        click("打印与导出")
        awaitText("已选 3 / 共 3 道题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsEnabled()

        click("导出题乙")
        awaitText("已选 2 / 共 3 道题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsEnabled()

        click("全选")
        awaitText("已选 3 / 共 3 道题")

        click("取消全选")
        awaitText("已选 0 / 共 3 道题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsNotEnabled()
        rule.onNodeWithText("打印").assertIsNotEnabled()

        click("导出题丙")
        awaitText("已选 1 / 共 3 道题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsEnabled()
    }
}
