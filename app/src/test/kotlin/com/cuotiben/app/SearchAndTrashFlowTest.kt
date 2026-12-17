package com.cuotiben.app

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.viewModelScope
import com.cuotiben.app.ui.viewmodel.QuestionsViewModel
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * L3 端到端：搜索/科目筛选、软删除→回收站→恢复→彻底删除。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class SearchAndTrashFlowTest {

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
            if (rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) {
                return
            }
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

    private fun tab(label: String) {
        rule.onNode(hasText(label) and isSelectable()).performClick()
        pump()
    }

    private val now = 1_700_000_000_000L

    @Test
    fun searchAndSubjectFilter() {
        runBlocking {
            val math = container.subjectRepository.insert("数学测试", 0xFF4F6BED.toInt())
            val chinese = container.subjectRepository.insert("语文测试", 0xFFE57373.toInt())
            container.questionRepository.insert(
                Question(
                    subjectId = math,
                    stemText = "已知函数 f(x)=x+1",
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now,
                ),
            )
            container.questionRepository.insert(
                Question(
                    subjectId = chinese,
                    stemText = "阅读理解短文",
                    createdAt = now - 1,
                    updatedAt = now - 1,
                    dueAt = now,
                ),
            )
        }

        tab("错题")
        awaitText("已知函数 f(x)=x+1")
        rule.onNodeWithText("阅读理解短文").assertIsDisplayed()

        rule.onNode(hasSetTextAction()).performTextInput("函数")
        awaitNoText("阅读理解短文")
        awaitText("已知函数 f(x)=x+1")

        rule.onNode(hasSetTextAction()).performTextClearance()
        awaitText("阅读理解短文")

        rule.onNodeWithText("数学测试").performClick()
        awaitNoText("阅读理解短文")
        awaitText("已知函数 f(x)=x+1")
    }

    @Test
    fun pagingReachesOldestQuestionPastOneThousand() {
        val repo = container.questionRepository
        runBlocking {
            for (index in 1..1001) {
                repo.insert(
                    Question(
                        subjectId = 1,
                        stemText = "练习 $index",
                        createdAt = index.toLong(),
                        updatedAt = now,
                        dueAt = now,
                    ),
                )
            }
        }
        val vm = QuestionsViewModel(repo, container.subjectRepository)
        vm.viewModelScope.launch { vm.questions.collect {} }
        try {
            for (expected in 20..1000 step 20) {
                rule.waitUntil(5_000) {
                    pump()
                    vm.questions.value.size == expected
                }
                vm.loadMore()
            }
            rule.waitUntil(5_000) {
                pump()
                vm.questions.value.size == 1001
            }
            assertEquals("练习 1", vm.questions.value.last().stemText)
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test
    fun softDeleteRestoreAndPurge() {
        runBlocking {
            container.subjectRepository.ensureDefaults()
            val subjectId = container.subjectRepository.all().first().id
            container.questionRepository.insert(
                Question(
                    subjectId = subjectId,
                    stemText = "待删除题目",
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now,
                ),
            )
        }

        tab("错题")
        awaitText("待删除题目")
        rule.onNodeWithText("待删除题目").performClick()
        awaitText("题目详情")
        rule.onNodeWithText("移入回收站").performClick()
        awaitText("还没有错题")

        tab("设置")
        awaitText("科目管理")
        rule.onNodeWithText("回收站").performClick()
        awaitText("待删除题目")
        rule.onNodeWithText("恢复").performClick()
        awaitText("回收站为空")

        tab("错题")
        awaitText("待删除题目")

        rule.onNodeWithText("待删除题目").performClick()
        awaitText("题目详情")
        rule.onNodeWithText("移入回收站").performClick()
        awaitText("还没有错题")

        tab("设置")
        rule.onNodeWithText("回收站").performClick()
        awaitText("待删除题目")
        rule.onNodeWithText("清空回收站").performClick()
        awaitText("回收站为空")
    }
}
