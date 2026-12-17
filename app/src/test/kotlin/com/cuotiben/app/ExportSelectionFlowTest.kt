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
 * L3 端到端：打印与导出页按学科分组（默认折叠），点学科展开该学科的错题；
 * 默认全选可逐题取消 / 全选 / 取消全选，未选任何题时导出与打印按钮不可用。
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

    private fun awaitNoText(text: String, timeoutMs: Long = 15_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            pump()
            if (rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) return
            Thread.sleep(80)
        }
        throw AssertionError("文本仍存在：$text")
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
        val subjects = container.subjectRepository.all()
        val chinese = subjects.first { it.name == "语文" }.id
        val math = subjects.first { it.name == "数学" }.id
        listOf("语文题甲" to chinese, "语文题乙" to chinese, "数学题丙" to math)
            .forEachIndexed { i, (stem, subjectId) ->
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
    fun questionsGroupedBySubjectExpandToSelect() {
        seed()
        tab("设置")
        click("打印与导出")
        awaitText("已选 3 / 共 3 道题")

        // 初始折叠：只看到有题的学科（语文 2 题、数学 1 题），默认全选；题目未展示
        awaitText("语文")
        awaitText("数学")
        awaitText("已选 2 / 2 题")
        awaitText("已选 1 / 1 题")
        awaitNoText("语文题甲")
        awaitNoText("数学题丙")

        // 点语文展开：只出现语文题
        click("语文")
        awaitText("语文题甲")
        awaitText("语文题乙")
        awaitNoText("数学题丙")

        // 点数学展开
        click("数学")
        awaitText("数学题丙")

        // 取消勾选一题：总数与学科计数同步
        click("语文题甲")
        awaitText("已选 2 / 共 3 道题")
        awaitText("已选 1 / 2 题")

        // 再点语文收起：题目隐藏，选择保留
        click("语文")
        awaitNoText("语文题甲")
        awaitText("已选 2 / 共 3 道题")

        // 非全选时按钮显示「全选」：先全选回来，再取消全选 → 按钮禁用、学科计数归零
        click("全选")
        awaitText("已选 3 / 共 3 道题")
        click("取消全选")
        awaitText("已选 0 / 共 3 道题")
        awaitText("已选 0 / 2 题")
        awaitText("已选 0 / 1 题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsNotEnabled()
        rule.onNodeWithText("打印").assertIsNotEnabled()

        // 全选 → 按钮可用
        click("全选")
        awaitText("已选 3 / 共 3 道题")
        awaitText("已选 2 / 2 题")
        rule.onNodeWithText("导出 PDF 并分享").assertIsEnabled()
    }
}
