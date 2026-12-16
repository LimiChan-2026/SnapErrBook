package com.cuotiben.segmentation

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionTextTest {

    @Test
    fun wrappedSubQuestionMergesIntoOneLine() {
        val lines = listOf(
            "（2）当 x 取何值时，y 随 x 的增大而减小？并求出函数",
            "的最大值或最小值。",
        )
        assertEquals("（2）当 x 取何值时，y 随 x 的增大而减小？并求出函数的最大值或最小值。", QuestionText.join(lines))
    }

    @Test
    fun subQuestionsAndOptionsKeepTheirOwnLines() {
        val lines = listOf(
            "5. 已知二次函数 f(x) = ax² + bx + c 的图象经过",
            "点 A(−1, 0)、B(3, 0)。",       // 上一行未以句末标点结尾 → 合并
            "（1）求这个二次函数的解析式；", // 上一行以「。」结尾 → 另起一行
            "（2）求最大值。",               // 小问编号开头 → 另起一行
            "A. 第一项",                    // 选项开头 → 另起一行
            "B. 第二项",
        )
        assertEquals(
            "5. 已知二次函数 f(x) = ax² + bx + c 的图象经过点 A(−1, 0)、B(3, 0)。\n" +
                "（1）求这个二次函数的解析式；\n" +
                "（2）求最大值。\n" +
                "A. 第一项\n" +
                "B. 第二项",
            QuestionText.join(lines),
        )
    }

    @Test
    fun englishWrappedLinesJoinWithSpace() {
        assertEquals("Not yet. I am doing it right now.", QuestionText.join(listOf("Not yet. I am doing", "it right now.")))
    }

    @Test
    fun blankLinesAreDropped() {
        assertEquals("只有一行", QuestionText.join(listOf("", "  只有一行  ", "")))
    }

    @Test
    fun circledNumbersStartNewLines() {
        assertEquals("①价值决定价格\n②供求关系影响价格", QuestionText.join(listOf("①价值决定价格", "②供求关系影响价格")))
    }
}
