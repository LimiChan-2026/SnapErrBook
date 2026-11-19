package com.cuotiben.segmentation.fixtures

import com.cuotiben.segmentation.QuestionNumberParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureSanityTest {

    @Test
    fun hasTenFixturesWithUniqueIds() {
        assertEquals(10, OcrFixtures.all.size)
        assertEquals(10, OcrFixtures.all.map { it.id }.toSet().size)
    }

    @Test
    fun allLinesAreInsidePage() {
        OcrFixtures.all.forEach { f ->
            f.page.lines.forEachIndexed { i, line ->
                assertTrue("${f.id} line $i left", line.box.left >= 0f)
                assertTrue("${f.id} line $i top", line.box.top >= 0f)
                assertTrue("${f.id} line $i right", line.box.right <= f.page.width)
                assertTrue("${f.id} line $i bottom", line.box.bottom <= f.page.height)
                assertTrue("${f.id} line $i width", line.box.width > 0f)
            }
        }
    }

    @Test
    fun numberLinesParseWithExpectedStyle() {
        OcrFixtures.all.forEach { f ->
            f.expectedNumberLines.forEach { (index, style) ->
                val n = QuestionNumberParser.detect(f.page.lines[index].text)
                assertEquals("${f.id} line $index style", style, n?.style)
            }
        }
    }

    @Test
    fun nonNumberLinesAreRejected() {
        val fixtures = OcrFixtures.all
        // 页码页脚
        assertNull(QuestionNumberParser.detect(fixtures[3].page.lines[3].text))
        // 年份行
        assertNull(QuestionNumberParser.detect(fixtures[9].page.lines[0].text))
        // 选项行
        assertNull(QuestionNumberParser.detect(fixtures[9].page.lines[2].text))
        // 无题号页首行
        assertNull(QuestionNumberParser.detect(fixtures[2].page.lines[0].text))
    }

    @Test
    fun questionLineCountsMatchExpectations() {
        OcrFixtures.all.forEach { f ->
            val marked = f.expectedNumberLines.size
            assertTrue(
                "${f.id}: expectedQuestionCount=${f.expectedQuestionCount} but ${marked} number lines marked",
                marked <= f.expectedQuestionCount,
            )
        }
    }
}
