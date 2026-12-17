package com.cuotiben.segmentation

import com.cuotiben.segmentation.fixtures.Fixture
import com.cuotiben.segmentation.fixtures.OcrFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionSegmenterTest {

    private val segmenter = QuestionSegmenter()

    private fun segment(f: Fixture) = segmenter.segment(f.page)

    @Test
    fun allFixturesProduceExpectedQuestionCounts() {
        OcrFixtures.all.forEach { f ->
            val drafts = segment(f)
            assertEquals("${f.id} ${f.title} count", f.expectedQuestionCount, drafts.size)
        }
    }

    @Test
    fun numberedQuestionsCarryTheirNumbers() {
        val drafts = segment(OcrFixtures.normal)
        assertEquals(listOf(1, 2, 3), drafts.map { it.number })
    }

    @Test
    fun twoColumnIsReadLeftThenRight() {
        val drafts = segment(OcrFixtures.twoColumn)
        assertEquals(4, drafts.size)
        assertTrue("first two from left column", drafts[0].bbox.centerX < 500f && drafts[1].bbox.centerX < 500f)
        assertTrue("last two from right column", drafts[2].bbox.centerX > 500f && drafts[3].bbox.centerX > 500f)
        assertEquals(listOf(1, 2, 3, 4), drafts.map { it.number })
    }

    @Test
    fun noNumberPageFallsBackToSingleDraft() {
        val drafts = segment(OcrFixtures.noNumbers)
        assertEquals(1, drafts.size)
        assertEquals(null, drafts[0].number)
        assertTrue("low confidence", drafts[0].confidence < 0.5f)
        assertTrue(drafts[0].text.contains("春天来了"))
    }

    @Test
    fun pageFurnitureIsExcluded() {
        val drafts = segment(OcrFixtures.pageFurniture)
        assertEquals(2, drafts.size)
        drafts.forEach {
            assertTrue("no footer text", !it.text.contains("共 8 页"))
            assertTrue("no header text", !it.text.contains("2023 年"))
        }
    }

    @Test
    fun spanningLineDoesNotCreateExtraQuestion() {
        val drafts = segment(OcrFixtures.crossColumn)
        assertEquals(2, drafts.size)
        assertTrue(drafts.last().text.contains("以上所有条件"))
    }

    @Test
    fun indentedFormulaLinesStayWithQuestion() {
        val drafts = segment(OcrFixtures.formulaLines)
        assertEquals(2, drafts.size)
        assertTrue(drafts[0].text.contains("f(2)=4+1=5"))
        assertTrue(drafts[1].text.contains("x=±2"))
    }

    @Test
    fun bboxContainsAllItsLinesAndIsClampedToPage() {
        OcrFixtures.all.forEach { f ->
            segment(f).forEach { d ->
                assertTrue("${f.id} bbox width", d.bbox.width > 0f)
                assertTrue("${f.id} bbox height", d.bbox.height > 0f)
                assertTrue("${f.id} left", d.bbox.left >= 0f)
                assertTrue("${f.id} top", d.bbox.top >= 0f)
                assertTrue("${f.id} right", d.bbox.right <= f.page.width)
                assertTrue("${f.id} bottom", d.bbox.bottom <= f.page.height)
                d.lineIndices.forEach { i ->
                    val line = f.page.lines[i].box
                    assertTrue("${f.id} line $i inside bbox", d.bbox.left <= line.left && d.bbox.right >= line.right)
                }
            }
        }
    }

    @Test
    fun lineIndicesCoverEveryNonFurnitureLine() {
        OcrFixtures.all.forEach { f ->
            val drafts = segment(f)
            val covered = drafts.flatMap { it.lineIndices }.toSet()
            f.page.lines.forEachIndexed { i, line ->
                val furniture = line.text.contains("共") && line.text.contains("页") ||
                    line.text.trim().startsWith("第 3 页")
                // 允许丢弃页首的页眉区文本（y 落于页面顶部 10%）
                val header = line.box.bottom < f.page.height * 0.1f
                if (!furniture && !header) {
                    assertTrue("${f.id} line $i not covered", i in covered)
                }
            }
        }
    }

    @Test
    fun emptyPageYieldsNoDrafts() {
        val page = OcrPage(1000, 1400, emptyList(), "test")
        assertTrue(segmenter.segment(page).isEmpty())
    }

    @Test
    fun singleLineYieldsOneDraft() {
        val line = OcrLine("1. 只有一行", Box(80f, 100f, 400f, 128f), 0.9f)
        val drafts = segmenter.segment(OcrPage(1000, 1400, listOf(line), "test"))
        assertEquals(1, drafts.size)
        assertEquals(1, drafts[0].number)
        assertNotNull(drafts[0].text)
    }
}
