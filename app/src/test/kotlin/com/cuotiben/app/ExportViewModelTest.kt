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
 * 导出选择逻辑：默认全选、单题开关、全选/取消全选；导出只把勾选的题目交给 PDF 写出，
 * 空选择不触发写出。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
class ExportViewModelTest {

    private val container get() = (RuntimeEnvironment.getApplication() as SnapErrBookApplication).container
    private val now = 1_700_000_000_000L

    private fun seed(): Map<String, Long> = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjectId = container.subjectRepository.all().first().id
        listOf("导出题甲", "导出题乙", "导出题丙").associateWith { stem ->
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
    fun exportPdfPassesOnlySelectedQuestions() {
        val ids = seed()
        var written: List<Question>? = null
        var writtenColumns = -1
        val viewModel = ExportViewModel(container) { questions, columns ->
            written = questions
            writtenColumns = columns
            File("fake-export.pdf")
        }

        waitFor { viewModel.state.value.questions.size == 3 }
        assertEquals(3, viewModel.state.value.selectedCount)
        assertTrue(viewModel.state.value.allSelected)

        viewModel.toggleSelection(ids.getValue("导出题甲"))
        assertEquals(2, viewModel.state.value.selectedCount)
        assertFalse(viewModel.state.value.allSelected)

        // 不存在的 id 不改变选择
        viewModel.toggleSelection(-1L)
        assertEquals(2, viewModel.state.value.selectedCount)

        viewModel.setColumns(2)
        viewModel.exportPdf { }
        waitFor { written != null }
        val exported = written!!
        assertEquals(2, exported.size)
        assertEquals(setOf("导出题乙", "导出题丙"), exported.map { it.stemText }.toSet())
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
