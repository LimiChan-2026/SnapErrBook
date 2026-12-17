package com.cuotiben.segmentation

/**
 * 把 OCR 行拼成题干文本：被排版折行的句子合并为一行，小问 / 选项 / 段落仍各自成行。
 *
 * 判断依据全部来自 OCR 本身（文字、标点、文字框位置），与具体题目无关：
 * 1. 上一行以句末标点结尾，或下一行以小问、选项等编号开头 → 另起一行；
 * 2. 两行之间的空隙明显大于行高（段落间距）→ 另起一行；
 * 3. 下一行行首明显缩进（新小问）→ 另起一行；
 * 4. 上一行是完整的公式行且不以运算符、逗号结尾（如 "x² + y² = 1"）→ 另起一行，避免把两个方程粘在一起。
 * 其余情况视为同一句被折行，直接拼接（中文之间不加空格，英文单词之间补一个空格）。
 */
object QuestionText {

    private val itemStart = Regex(
        "^(?:[（(]\\s*(?:[一二三四五六七八九十\\d]+|[A-Ha-h])\\s*[)）]|\\d+\\s*[)）.．、]|[①-⑳]|[A-Ha-h]\\s*[.．、)）]|" +
            "第\\s*[一二三四五六七八九十\\d]+\\s*[问小题题]|(?:答|解|证明|分析|解析|注|提示)\\s*[：:])",
    )
    private val lineEnders = "。？！；：!?;:".toSet()
    private val formulaChars = "=+×÷≥≤≠^√±∞".toSet()
    private val formulaTailConnectors = "=+−-×÷≥≤≠^√±,，(（[【".toSet()

    /** 仅凭文字判断（没有行位置信息时使用）。 */
    fun join(lines: List<String>): String {
        val cleaned = lines.map { it.trim() }.filter { it.isNotEmpty() }
        val out = StringBuilder()
        cleaned.forEachIndexed { index, line ->
            if (index > 0) {
                val prev = cleaned[index - 1]
                if (startsNewLine(prev, line)) out.append('\n') else out.append(separator(prev.last(), line.first()))
            }
            out.append(line)
        }
        return out.toString()
    }

    /** 结合文字框位置判断。调用方需按阅读顺序（top, left）传入。 */
    fun joinLocated(lines: List<OcrLine>): String {
        val cleaned = lines.filter { it.text.isNotBlank() }
        val heights = cleaned.map { it.box.height }.filter { it > 0f }.sorted()
        val lineHeight = if (heights.isEmpty()) 0f else heights[heights.size / 2]
        val out = StringBuilder()
        cleaned.forEachIndexed { index, line ->
            if (index > 0) {
                val prev = cleaned[index - 1]
                val text = line.text.trim()
                val prevText = prev.text.trim()
                val gap = line.box.top - prev.box.bottom
                val paragraphGap = lineHeight > 0f && gap > lineHeight * 0.7f
                val indented = lineHeight > 0f && line.box.left - prev.box.left > lineHeight * 1.2f
                val formulaBreak = isFormulaLine(prevText) && prevText.last() !in formulaTailConnectors
                if (paragraphGap || indented || formulaBreak || startsNewLine(prevText, text)) {
                    out.append('\n')
                } else {
                    out.append(separator(prevText.last(), text.first()))
                }
            }
            out.append(line.text.trim())
        }
        return out.toString()
    }

    private fun startsNewLine(prev: String, line: String): Boolean =
        prev.last() in lineEnders || itemStart.containsMatchIn(line)

    /** 公式行：不含中文，且含等号/运算符或以数字为主。 */
    private fun isFormulaLine(text: String): Boolean {
        if (text.isEmpty() || text.any { isCjk(it) && it !in "，、" }) return false
        return text.any { it in formulaChars } || text.count { it.isDigit() } * 2 >= text.count { !it.isWhitespace() }
    }

    private fun separator(prev: Char, next: Char): String =
        if (isCjk(prev) || isCjk(next)) "" else " "

    /** 中日韩文字及全角标点。 */
    private fun isCjk(c: Char): Boolean {
        val code = c.code
        return code in 0x2E80..0x9FFF || code in 0xF900..0xFAFF || code in 0xFE30..0xFE4F || code in 0xFF00..0xFFEF
    }
}
