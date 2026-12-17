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

class QuestionTextGeometryTest {

    /** 生成一行：高 40，行距 gap，左边距 left。 */
    private fun line(text: String, top: Float, left: Float = 100f, height: Float = 40f) =
        OcrLine(text, Box(left, top, left + 600f, top + height), 0.9f)

    @Test
    fun tightWrappedLinesMergeEvenWithoutPunctuation() {
        val lines = listOf(
            line("（2）当 x 取何值时，y 随 x 的增大而减小？并求出函数", 100f),
            line("的最大值或最小值。", 150f), // 间距 10 < 0.7 行高
        )
        assertEquals("（2）当 x 取何值时，y 随 x 的增大而减小？并求出函数的最大值或最小值。", QuestionText.joinLocated(lines))
    }

    @Test
    fun paragraphGapKeepsLinesSeparate() {
        val lines = listOf(
            line("已知函数 f(x) = x² - 2x + 1", 100f),
            line("求函数的最小值", 200f), // 空隙 60 > 0.7 × 40
        )
        assertEquals("已知函数 f(x) = x² - 2x + 1\n求函数的最小值", QuestionText.joinLocated(lines))
    }

    @Test
    fun indentedLineStartsNewItem() {
        val lines = listOf(
            line("根据材料回答下列问题", 100f, left = 100f),
            line("谈谈你的理解", 150f, left = 180f), // 缩进 80 > 1.2 × 40
        )
        assertEquals("根据材料回答下列问题\n谈谈你的理解", QuestionText.joinLocated(lines))
    }

    @Test
    fun separateEquationsAreNotGlued() {
        val lines = listOf(
            line("x² + y² = 1", 100f),
            line("y = kx + 2", 150f),
        )
        assertEquals("x² + y² = 1\ny = kx + 2", QuestionText.joinLocated(lines))
    }

    @Test
    fun equationWrappedAfterOperatorStillMerges() {
        val lines = listOf(
            line("(x - a)² + 1 - a² = x² - 2ax +", 100f),
            line("1 - a²", 150f),
        )
        assertEquals("(x - a)² + 1 - a² = x² - 2ax + 1 - a²", QuestionText.joinLocated(lines))
    }

    @Test
    fun answerMarkerStartsNewLine() {
        assertEquals("1. 计算 2+3 的值\n答：5", QuestionText.join(listOf("1. 计算 2+3 的值", "答：5")))
        assertEquals("已知 x = 1\n解：代入得 y = 2", QuestionText.join(listOf("已知 x = 1", "解：代入得 y = 2")))
    }

    @Test
    fun halfWidthParenthesisNumberingStartsNewLine() {
        assertEquals("第一问\n1) 第二问", QuestionText.join(listOf("第一问", "1) 第二问")))
        assertEquals("第一问\n(A) 选项", QuestionText.join(listOf("第一问", "(A) 选项")))
    }
}
