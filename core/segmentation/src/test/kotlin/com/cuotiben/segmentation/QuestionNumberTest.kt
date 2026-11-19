package com.cuotiben.segmentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestionNumberTest {

    @Test
    fun arabicDot() {
        val n = QuestionNumberParser.detect("1. 已知函数 f(x)")
        assertEquals(QuestionNumberStyle.ARABIC, n?.style)
        assertEquals(1, n?.value)
    }

    @Test
    fun arabicChineseDotAndParen() {
        assertEquals(12, QuestionNumberParser.detect("12、下列说法正确的是")?.value)
        assertEquals(3, QuestionNumberParser.detect("3）如图")?.value)
        assertEquals(4, QuestionNumberParser.detect("4．计算")?.value)
    }

    @Test
    fun fullWidthParen() {
        val n = QuestionNumberParser.detect("（8）求阴影面积")
        assertEquals(QuestionNumberStyle.PAREN, n?.style)
        assertEquals(8, n?.value)
    }

    @Test
    fun halfWidthParen() {
        val n = QuestionNumberParser.detect("(9) 解方程")
        assertEquals(QuestionNumberStyle.PAREN, n?.style)
        assertEquals(9, n?.value)
    }

    @Test
    fun circled() {
        val n = QuestionNumberParser.detect("⑤ 下列词语")
        assertEquals(QuestionNumberStyle.CIRCLED, n?.style)
        assertEquals(5, n?.value)
    }

    @Test
    fun chineseNumeral() {
        assertEquals(6, QuestionNumberParser.detect("六、阅读理解")?.value)
        assertEquals(10, QuestionNumberParser.detect("十、作文")?.value)
        assertEquals(12, QuestionNumberParser.detect("十二、附加题")?.value)
        assertEquals(20, QuestionNumberParser.detect("二十、综合题")?.value)
        assertEquals(21, QuestionNumberParser.detect("二十一、压轴")?.value)
    }

    @Test
    fun diNumber() {
        val n = QuestionNumberParser.detect("第7题 如图所示")
        assertEquals(QuestionNumberStyle.DI_NUMBER, n?.style)
        assertEquals(7, n?.value)
    }

    @Test
    fun leadingWhitespaceAllowed() {
        assertEquals(2, QuestionNumberParser.detect("   2. 选项")?.value)
    }

    @Test
    fun rejectsNonNumberLines() {
        assertNull(QuestionNumberParser.detect("如图所示，求阴影面积"))
        assertNull(QuestionNumberParser.detect("2023 年高考数学"))
        assertNull(QuestionNumberParser.detect("第 3 页 共 8 页"))
        assertNull(QuestionNumberParser.detect("A. 选项甲"))
    }

    @Test
    fun matchEndPointsAfterMarker() {
        val n = QuestionNumberParser.detect("1. 题目")
        assertEquals(QuestionNumberStyle.ARABIC, n?.style)
        assertEquals("1.".length, n?.matchEnd)
    }
}
