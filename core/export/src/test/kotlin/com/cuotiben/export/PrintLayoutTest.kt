package com.cuotiben.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintLayoutTest {

    private fun questions(count: Int, textLen: Int = 40, withAnswers: Boolean = false) =
        (0 until count).map { i ->
            PrintQuestion(
                text = ("第${i + 1}题 " + "题".repeat(textLen)),
                imageAspect = null,
                answerText = if (withAnswers) "答${i + 1}" else null,
            )
        }

    @Test
    fun singleColumnUsesFullContentWidth() {
        val spec = PageSpec()
        val engine = PrintLayoutEngine(spec)
        val plan = engine.layout(questions(1))
        val block = plan.pages.first().blocks.first()
        assertEquals(45f, block.x, 0.01f)
        assertEquals(spec.contentWidth, block.width, 0.01f)
    }

    @Test
    fun twoColumnsSplitContentWidthWithGap() {
        val spec = PageSpec(columns = 2)
        val engine = PrintLayoutEngine(spec)
        val plan = engine.layout(questions(12, textLen = 120))
        val first = plan.pages.first()
        assertTrue("should use at least 2 columns on page 1", first.blocks.any { it.column == 1 })
        val col0 = first.blocks.first { it.column == 0 }
        val col1 = first.blocks.first { it.column == 1 }
        assertEquals(col0.width, col1.width, 0.01f)
        assertEquals(
            spec.contentWidth,
            col0.width * 2 + spec.columnGap,
            0.01f,
        )
        assertEquals(col0.x + col0.width + spec.columnGap, col1.x, 0.01f)
    }

    @Test
    fun longContentOverflowsToNextPage() {
        val spec = PageSpec()
        val engine = PrintLayoutEngine(spec)
        val plan = engine.layout(questions(30, textLen = 200))
        assertTrue(plan.pageCount >= 2)
        assertTrue(plan.pages[1].blocks.isNotEmpty())
    }

    @Test
    fun blocksNeverExceedContentHeight() {
        val spec = PageSpec(columns = 2)
        val engine = PrintLayoutEngine(spec)
        val plan = engine.layout(questions(20, textLen = 60))
        plan.pages.forEach { page ->
            page.blocks.forEach { block ->
                assertTrue(
                    "block bottom ${block.y + block.height} > ${spec.contentHeight}",
                    block.y + block.height <= spec.contentHeight + 0.01f,
                )
            }
        }
    }

    @Test
    fun answersStartOnNewPageAfterQuestions() {
        val engine = PrintLayoutEngine(PageSpec())
        val plan = engine.layout(questions(3, withAnswers = true))
        val answerPages = plan.pages.filter { p -> p.blocks.any { it.isAnswer } }
        val questionPages = plan.pages.filter { p -> p.blocks.any { !it.isAnswer } }
        assertTrue(answerPages.isNotEmpty())
        val maxQuestionPage = questionPages.maxOf { it.index }
        assertTrue(answerPages.minOf { it.index } > maxQuestionPage)
        assertTrue(answerPages.flatMap { it.blocks }.all { it.isAnswer })
    }

    @Test
    fun imageHeightFollowsAspectRatioAndIsCapped() {
        val spec = PageSpec()
        val engine = PrintLayoutEngine(spec)
        val h = engine.imageHeight(aspect = 2f, columnWidth = spec.columnWidth)
        assertEquals(spec.columnWidth / 2f, h, 0.01f)

        val tall = engine.imageHeight(aspect = 0.2f, columnWidth = spec.columnWidth)
        assertEquals(spec.contentHeight * 0.6f, tall, 0.01f)
        assertEquals(0f, engine.imageHeight(null, spec.columnWidth), 0.01f)
    }

    @Test
    fun textHeightGrowsWithLength() {
        val engine = PrintLayoutEngine(PageSpec())
        val short = engine.estimateTextHeight("短", PageSpec().columnWidth)
        val long = engine.estimateTextHeight("题".repeat(500), PageSpec().columnWidth)
        assertTrue(long > short)
        assertEquals(16f, short, 0.01f)
    }

    @Test
    fun emptyQuestionsStillProduceOnePage() {
        val plan = PrintLayoutEngine().layout(emptyList())
        assertEquals(1, plan.pageCount)
        assertTrue(plan.pages.first().blocks.isEmpty())
    }

    @Test
    fun marginsAreRespectedOnBothSides() {
        val spec = PageSpec(columns = 2)
        val plan = PrintLayoutEngine(spec).layout(questions(8, textLen = 80))
        plan.pages.flatMap { it.blocks }.forEach { b ->
            assertTrue(b.x >= spec.margin - 0.01f)
            assertTrue(b.x + b.width <= spec.width - spec.margin + 0.01f)
            assertTrue(b.y >= 0f)
        }
    }
}
