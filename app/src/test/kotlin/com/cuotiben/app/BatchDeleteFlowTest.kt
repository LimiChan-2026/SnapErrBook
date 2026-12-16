package com.cuotiben.app

import android.os.Looper
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * L3 端到端：错题列表多选批量移入回收站；回收站多选批量恢复 / 批量彻底删除。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class BatchDeleteFlowTest {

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
        rule.onNode(isSelectable() and androidx.compose.ui.test.hasText(label)).performClick()
        pump()
    }

    private val now = 1_700_000_000_000L

    private fun seed() = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjectId = container.subjectRepository.all().first().id
        listOf("批量甲", "批量乙", "批量丙").forEachIndexed { i, stem ->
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
    fun batchSoftDeleteFromListThenBatchRestoreAndPurgeInTrash() {
        seed()
        val repo = container.questionRepository

        tab("错题")
        awaitText("批量甲")
        click("选择")
        awaitText("已选 0 项")
        click("批量甲")
        awaitText("已选 1 项")
        click("批量乙")
        awaitText("已选 2 项")
        click("删除所选")
        awaitNoText("批量甲")
        awaitNoText("批量乙")
        awaitText("批量丙")
        assertEquals(1, runBlocking { repo.search("").size })
        assertEquals(2, runBlocking { repo.trash().size })

        tab("设置")
        awaitText("回收站")
        click("回收站")
        awaitText("批量甲")
        click("选择")
        awaitText("已选 0 项")
        click("全选")
        awaitText("已选 2 项")
        click("恢复所选")
        awaitText("回收站为空")
        assertEquals(3, runBlocking { repo.search("").size })

        tab("错题")
        awaitText("批量甲")
        click("选择")
        awaitText("已选 0 项")
        click("全选")
        awaitText("已选 3 项")
        click("删除所选")
        awaitText("还没有错题")

        tab("设置")
        click("回收站")
        awaitText("批量甲")
        click("选择")
        awaitText("已选 0 项")
        click("批量乙")
        awaitText("已选 1 项")
        click("彻底删除所选")
        awaitText("彻底删除所选题目？")
        // 弹窗与操作条都有「取消」，取弹窗里的那个（语义树中后出现）
        rule.onAllNodesWithText("取消").onLast().performClick()
        pump()
        awaitText("批量乙")
        click("彻底删除所选")
        awaitText("彻底删除所选题目？")
        click("确定删除")
        awaitNoText("批量乙")
        assertEquals(2, runBlocking { repo.trash().size })
    }
}
