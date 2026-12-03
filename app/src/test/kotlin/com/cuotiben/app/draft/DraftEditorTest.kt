package com.cuotiben.app.draft

import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DraftEditorTest {

    private fun line(text: String, top: Float, left: Float = 80f) =
        OcrLine(text, Box(left, top, 600f, top + 28f), 0.9f)

    private val page = OcrPage(
        width = 1000,
        height = 1400,
        lines = listOf(
            line("1. 第一题", 100f),
            line("答：A", 140f),
            line("2. 第二题", 300f),
            line("答：B", 340f),
        ),
        engineId = "test",
    )

    private fun draft(indices: List<Int>, number: Int? = null): DraftItem {
        val boxes = indices.map { page.lines[it].box }
        val union = boxes.reduce { a, b -> a.union(b) }
        return DraftItem(
            bbox = union,
            stemText = indices.joinToString("\n") { page.lines[it].text },
            lineIndices = indices,
            confidence = 0.9f,
            number = number,
        )
    }

    @Test
    fun moveBoundaryReassignsLines() {
        val drafts = listOf(draft(listOf(0, 1), 1), draft(listOf(2, 3), 2))
        val moved = DraftEditor.moveBoundary(drafts, page, 0, y = 200f)
        assertEquals(2, moved.size)
        assertEquals(listOf(0, 1), moved[0].lineIndices)
        assertEquals(listOf(2, 3), moved[1].lineIndices)

        val movedUp = DraftEditor.moveBoundary(drafts, page, 0, y = 120f)
        assertEquals(listOf(0), movedUp[0].lineIndices)
        assertEquals(listOf(1, 2, 3), movedUp[1].lineIndices)
        assertTrue(movedUp[1].stemText.contains("答：A"))
    }

    @Test
    fun moveBoundaryRejectsEmptySide() {
        val drafts = listOf(draft(listOf(0, 1), 1), draft(listOf(2, 3), 2))
        val same = DraftEditor.moveBoundary(drafts, page, 0, y = 5000f)
        assertTrue(same === drafts)
    }

    @Test
    fun movingWithinGapKeepsEditedDrafts() {
        val drafts = listOf(
            draft(listOf(0, 1)).copy(stemText = "校正后的第一题"),
            draft(listOf(2, 3)).copy(stemText = "校正后的第二题"),
        )
        val moved = DraftEditor.moveBoundary(drafts, page, 0, y = 200f)
        assertEquals(drafts, moved)
        assertTrue(moved === drafts)
    }

    @Test
    fun mergeKeepsBothAnalyses() {
        val first = draft(listOf(0, 1)).copy(analysisText = "先代入")
        val second = draft(listOf(2, 3)).copy(analysisText = "再化简")
        val merged = DraftEditor.mergeWithPrevious(listOf(first, second), 1).single()
        assertEquals("先代入\n再化简", merged.analysisText)
    }

    @Test
    fun mergingRestoredDraftsIncludesBothImageRegions() {
        val first = draft(listOf(0, 1)).copy(bbox = Box(15f, 50f, 580f, 170f))
        val second = draft(listOf(2, 3)).copy(bbox = Box(40f, 280f, 650f, 390f))
        val json = DraftSessionStore.draftsToJson(listOf(first, second))
        val restored = DraftSessionStore.draftsFromJson(json)
        val merged = DraftEditor.mergeWithPrevious(restored, 1).single()
        assertEquals(Box(15f, 50f, 650f, 390f), merged.bbox)
        assertEquals(listOf(0, 1, 2, 3), merged.lineIndices)
    }

    @Test
    fun mergeCombinesTextAndBounds() {
        val drafts = listOf(draft(listOf(0, 1), 1), draft(listOf(2, 3), 2))
        val merged = DraftEditor.mergeWithPrevious(drafts, 1)
        assertEquals(1, merged.size)
        assertEquals(listOf(0, 1, 2, 3), merged[0].lineIndices)
        assertTrue(merged[0].stemText.contains("1. 第一题"))
        assertTrue(merged[0].stemText.contains("2. 第二题"))
        assertEquals(1, merged[0].number)
    }

    @Test
    fun splitAtLargestGap() {
        val drafts = listOf(draft(listOf(0, 1, 2, 3)))
        val split = DraftEditor.split(drafts, page, 0)
        assertEquals(2, split.size)
        assertEquals(listOf(0, 1), split[0].lineIndices)
        assertEquals(listOf(2, 3), split[1].lineIndices)
        assertTrue(split[1].stemText.contains("2. 第二题"))
    }

    @Test
    fun splitRejectsSingleLineDraft() {
        val drafts = listOf(draft(listOf(0)))
        val same = DraftEditor.split(drafts, page, 0)
        assertTrue("should not split a single-line draft", same === drafts)
    }

    @Test
    fun deleteRemovesDraft() {
        val drafts = listOf(draft(listOf(0, 1), 1), draft(listOf(2, 3), 2))
        val after = DraftEditor.delete(drafts, 0)
        assertEquals(1, after.size)
        assertEquals(2, after[0].number)
    }

    @Test
    fun draggableBoundariesOnlyForVerticalNeighbours() {
        val vertical = listOf(draft(listOf(0, 1), 1), draft(listOf(2, 3), 2))
        assertEquals(listOf(0), DraftEditor.draggableBoundaries(vertical))

        val overlapping = listOf(
            draft(listOf(0), 1).copy(bbox = Box(60f, 100f, 460f, 200f)),
            draft(listOf(2), 2).copy(bbox = Box(540f, 100f, 940f, 200f)),
        )
        assertTrue(DraftEditor.draggableBoundaries(overlapping).isEmpty())
    }

    @Test
    fun jsonRoundTripKeepsDrafts() {
        val drafts = listOf(
            draft(listOf(0, 1), 1).copy(answerText = "A", analysisText = "因为"),
            draft(listOf(2, 3), 2),
        )
        val json = DraftSessionStore.draftsToJson(drafts)
        val restored = DraftSessionStore.draftsFromJson(json)
        assertEquals(2, restored.size)
        assertEquals("A", restored[0].answerText)
        assertEquals("因为", restored[0].analysisText)
        assertEquals(listOf(2, 3), restored[1].lineIndices)
        assertEquals(2, restored[1].number)
        assertEquals(drafts[1].bbox.left, restored[1].bbox.left, 0.01f)
        assertNotNull(restored[1].bbox)
    }
}
