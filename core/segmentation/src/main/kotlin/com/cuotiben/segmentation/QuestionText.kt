package com.cuotiben.segmentation

/**
 * 把 OCR 行拼成题干文本：被排版折行的句子合并为一行，小问 / 选项仍各自成行。
 *
 * 下一行另起一行需满足任一条件：上一行以句末标点结尾；下一行以小问、选项等编号开头。
 * 否则视为同一句被折行，直接拼接（中文之间不加空格，英文单词之间补一个空格）。
 */
object QuestionText {

    private val itemStart = Regex(
        "^(?:[（(]\\s*\\d+\\s*[)）]|\\d+\\s*[.．、]|[①-⑳]|[A-Ha-h]\\s*[.．、]|第\\s*[一二三四五六七八九十\\d]+\\s*[问小题])",
    )
    private val lineEnders = "。？！；：!?;:".toSet()

    fun join(lines: List<String>): String {
        val cleaned = lines.map { it.trim() }.filter { it.isNotEmpty() }
        val out = StringBuilder()
        cleaned.forEachIndexed { index, line ->
            if (index > 0) {
                val prev = cleaned[index - 1]
                val startsNewLine = prev.last() in lineEnders || itemStart.containsMatchIn(line)
                if (startsNewLine) {
                    out.append('\n')
                } else {
                    out.append(separator(prev.last(), line.first()))
                }
            }
            out.append(line)
        }
        return out.toString()
    }

    private fun separator(prev: Char, next: Char): String =
        if (isCjk(prev) || isCjk(next)) "" else " "

    /** 中日韩文字及全角标点。 */
    private fun isCjk(c: Char): Boolean {
        val code = c.code
        return code in 0x2E80..0x9FFF || code in 0xF900..0xFAFF || code in 0xFE30..0xFE4F || code in 0xFF00..0xFFEF
    }
}
