package com.cuotiben.app

import android.os.Looper
import com.cuotiben.app.ui.viewmodel.ExportViewModel
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * 导出选择逻辑：按学科分组（无题学科不出现、默认折叠）、单题/全选开关、
 * 导出只把勾选的题目交给 PDF 写出，空选择不触发写出。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
class ExportViewModelTest {

    private val container get() = (RuntimeEnvironment.getApplication() as SnapErrBookApplication).container
    private val now = 1_700_000_000_000L

    private fun seed(): Map<String, Long> = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjects = container.subjectRepository.all()
        val chinese = subjects.first { it.name == "语文" }.id
        val math = subjects.first { it.name == "数学" }.id
        mapOf("语文甲" to chinese, "语文乙" to chinese, "数学丙" to math).mapValues { (stem, subjectId) ->
            container.questionRepository.insert(
                Question(
                    subjectId = subjectId,
                    stemText = stem,
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now,
                ),
            )
        }
    }

    private fun waitFor(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(30)
        }
        throw AssertionError("等待条件超时")
    }

    @Test
    fun groupsBySubjectAndExportsOnlySelectedQuestions() {
        val ids = seed()
        var written: List<Question>? = null
        var writtenColumns = -1
        val viewModel = ExportViewModel(container) { questions, columns ->
            written = questions
            writtenColumns = columns
            File("fake-export.pdf")
        }

        waitFor { viewModel.state.value.count == 3 }
        val initial = viewModel.state.value
        // 只出现有题的学科，顺序按学科排序（语文、数学）；默认折叠
        assertEquals(
            listOf("语文" to 2, "数学" to 1),
            initial.groups.map { it.subjectName to it.questions.size },
        )
        assertTrue(initial.expandedSubjectIds.isEmpty())
        assertEquals(3, initial.selectedCount)
        assertTrue(initial.allSelected)

        // 展开 / 收起
        val chineseId = initial.groups.first().subjectId
        viewModel.toggleSubjectExpanded(chineseId)
        assertTrue(chineseId in viewModel.state.value.expandedSubjectIds)
        viewModel.toggleSubjectExpanded(chineseId)
        assertTrue(viewModel.state.value.expandedSubjectIds.isEmpty())

        // 取消一道数学题；不存在的 id 不影响
        viewModel.toggleSelection(ids.getValue("数学丙"))
        assertEquals(2, viewModel.state.value.selectedCount)
        assertFalse(viewModel.state.value.allSelected)
        viewModel.toggleSelection(-1L)
        assertEquals(2, viewModel.state.value.selectedCount)

        viewModel.setColumns(2)
        viewModel.exportPdf { }
        waitFor { written != null }
        val exported = written!!
        assertEquals(2, exported.size)
        assertEquals(setOf("语文甲", "语文乙"), exported.map { it.stemText }.toSet())
        assertEquals(2, writtenColumns)

        written = null
        viewModel.toggleSelectAll()
        assertEquals(3, viewModel.state.value.selectedCount)
        assertTrue(viewModel.state.value.allSelected)

        viewModel.toggleSelectAll()
        assertEquals(0, viewModel.state.value.selectedCount)
        assertFalse(viewModel.state.value.allSelected)
        viewModel.exportPdf { }
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(written)
    }
}
