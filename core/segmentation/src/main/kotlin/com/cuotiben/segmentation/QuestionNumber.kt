package com.cuotiben.segmentation

enum class QuestionNumberStyle {
    ARABIC,   // 1. / 1、 / 1． / 1) / 1）
    PAREN,    // (1) / （1）
    CIRCLED,  // ①..⑩
    CHINESE,  // 一、 / 十二．
    DI_NUMBER // 第N题
}

data class QuestionNumber(
    val style: QuestionNumberStyle,
    val value: Int,
    val matchEnd: Int,
)

/**
 * 题号识别 v0。只判断行首，不做上下文合法性检查（那属于切题器）。
 */
object QuestionNumberParser {

    private val circled = "①②③④⑤⑥⑦⑧⑨⑩"

    private val arabic = Regex("""^\s*(\d{1,3})\s*[.、．)）]""")
    private val paren = Regex("""^\s*[（(]\s*(\d{1,3})\s*[)）]""")
    private val chinese = Regex("""^\s*([一二三四五六七八九十]{1,3})\s*[、.．]""")
    private val diNumber = Regex("""^\s*第\s*(\d{1,3})\s*题""")

    fun detect(text: String): QuestionNumber? {
        arabic.find(text)?.let { m ->
            return QuestionNumber(QuestionNumberStyle.ARABIC, m.groupValues[1].toInt(), m.range.last + 1)
        }
        paren.find(text)?.let { m ->
            return QuestionNumber(QuestionNumberStyle.PAREN, m.groupValues[1].toInt(), m.range.last + 1)
        }
        Regex("""^\s*([$circled])""").find(text)?.let { m ->
            val idx = circled.indexOf(m.groupValues[1].single())
            if (idx >= 0) {
                return QuestionNumber(QuestionNumberStyle.CIRCLED, idx + 1, m.range.last + 1)
            }
        }
        chinese.find(text)?.let { m ->
            return QuestionNumber(
                QuestionNumberStyle.CHINESE,
                chineseToInt(m.groupValues[1]),
                m.range.last + 1,
            )
        }
        diNumber.find(text)?.let { m ->
            return QuestionNumber(QuestionNumberStyle.DI_NUMBER, m.groupValues[1].toInt(), m.range.last + 1)
        }
        return null
    }

    internal fun chineseToInt(s: String): Int {
        if (s.isEmpty()) return 0
        val digits = mapOf(
            '一' to 1, '二' to 2, '三' to 3, '四' to 4, '五' to 5,
            '六' to 6, '七' to 7, '八' to 8, '九' to 9,
        )
        if (s == "十") return 10
        val tenIndex = s.indexOf('十')
        if (tenIndex >= 0) {
            val tens = if (tenIndex == 0) 1 else digits[s[tenIndex - 1]] ?: 0
            val ones = if (tenIndex == s.lastIndex) 0 else digits[s[tenIndex + 1]] ?: 0
            return tens * 10 + ones
        }
        return digits[s[0]] ?: 0
    }
}
