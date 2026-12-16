package com.cuotiben.app

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * L3 端到端：复习页三档自评写入调度字段与 ReviewLog。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class ReviewFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as SnapErrBookApplication).container

    private var firstId = 0L
    private var secondId = 0L

    private fun seedDueQuestions() = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjectId = container.subjectRepository.all().first().id
        val now = System.currentTimeMillis()
        firstId = container.questionRepository.insert(
            Question(
                subjectId = subjectId,
                stemText = "题目一",
                answerText = "答案一",
                createdAt = now,
                updatedAt = now,
                dueAt = now - 2_000,
            ),
        )
        secondId = container.questionRepository.insert(
            Question(
                subjectId = subjectId,
                stemText = "题目二",
                answerText = "答案二",
                createdAt = now,
                updatedAt = now,
                dueAt = now - 1_000,
            ),
        )
    }

    private fun awaitText(text: String, timeoutMs: Long = 15_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) {
                rule.onNodeWithText(text).assertIsDisplayed()
                return
            }
            Thread.sleep(100)
        }
        throw AssertionError("未出现文本：$text")
    }

    @Test
    fun ratesTwoQuestionsAndWritesLogs() {
        seedDueQuestions()

        rule.onNodeWithText("复习").performClick()
        awaitText("1 / 2")
        rule.onNodeWithText("题目一").assertIsDisplayed()

        rule.onNodeWithText("显示答案").performClick()
        rule.onNodeWithText("答案一").assertIsDisplayed()
        rule.onNodeWithText("会").performClick()

        awaitText("2 / 2")
        rule.onNodeWithText("题目二").assertIsDisplayed()
        rule.onNodeWithText("显示答案").performClick()
        rule.onNodeWithText("不会").performClick()

        awaitText("今日复习完成，共 2 题", timeoutMs = 20_000)

        runBlocking {
            val first = container.questionRepository.byId(firstId)!!
            assertEquals(1, first.intervalDays)
            assertEquals(1, first.repetitions)
            assertEquals(25, first.mastery)

            val second = container.questionRepository.byId(secondId)!!
            assertEquals(0, second.repetitions)
            assertEquals(1, second.lapses)
            assertEquals(0, second.mastery)

            assertEquals(2, container.reviewRepository.countSince(0))
        }
    }
}
