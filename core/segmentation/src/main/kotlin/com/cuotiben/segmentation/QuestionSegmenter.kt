package com.cuotiben.segmentation

import kotlin.math.abs

/**
 * 切题器 v0。输入整页 OCR，输出题目草稿。
 *
 * 规则见执行书 §9.3：题号为主切点，大间距为次切点，缩进/小间距为续行；
 * 置信度低于阈值时整页一题。
 */
class QuestionSegmenter(
    private val paddingPx: Float = 8f,
    private val confidenceThreshold: Float = 0.5f,
) {

    private data class IdxLine(val index: Int, val line: OcrLine) {
        val box: Box get() = line.box
    }

    private class Group(val number: Int? = null) {
        val lines = mutableListOf<IdxLine>()
        val left: Float get() = lines.minOf { it.box.left }
        val top: Float get() = lines.minOf { it.box.top }
        val bottom: Float get() = lines.maxOf { it.box.bottom }
        val box: Box get() = lines.drop(1).fold(lines.first().box) { acc, l -> acc.union(l.box) }
    }

    fun segment(page: OcrPage): List<QuestionDraft> {
        val lines = page.lines.withIndex()
            .filterNot { isPageFurniture(it.value.text) }
            .map { IdxLine(it.index, it.value) }
        if (lines.isEmpty()) return emptyList()

        val hMed = medianHeight(lines)
        val split = detectColumnSplit(lines, page.width)

        val groups = if (split != null) {
            val left = groupColumn(split.left, page.width, hMed)
            val right = groupColumn(split.right, page.width, hMed)
            val all = (left + right).toMutableList()
            if (split.spanning.isNotEmpty()) {
                if (all.isEmpty()) all += Group()
                split.spanning.sortedBy { it.box.top }.forEach { all.last().lines += it }
            }
            all
        } else {
            groupColumn(lines, page.width, hMed).toMutableList()
        }

        dropLeadingUnnumbered(groups, hMed)
        if (groups.isEmpty()) return emptyList()

        val numbered = groups.count { it.number != null }
        val confidence = when {
            numbered == 0 -> 0.3f
            numbered == groups.size -> 0.9f
            else -> 0.5f + 0.4f * numbered / groups.size
        }

        if (confidence < confidenceThreshold) {
            val allLines = lines.sortedWith(compareBy({ it.box.top }, { it.box.left }))
            return listOf(toDraft(allLines, null, confidence, page))
        }

        return groups
            .filter { it.lines.isNotEmpty() }
            .map { toDraft(it.lines, it.number, confidence, page) }
    }

    // ---------------------------------------------------------------- 分组

    private fun groupColumn(lines: List<IdxLine>, pageWidth: Int, hMed: Float): List<Group> {
        if (lines.isEmpty()) return emptyList()
        val sorted = lines.sortedWith(compareBy({ it.box.top }, { it.box.left }))
        val groups = mutableListOf<Group>()
        var current: Group? = null
        var prevBottom = 0f
        var lastNumber: Int? = null

        for (item in sorted) {
            val number = legalNumber(item.line.text, lastNumber)
            val group = current
            val gap = if (group == null) Float.MAX_VALUE else item.box.top - prevBottom
            val startsNew = when {
                number != null -> true
                group == null -> true
                gap > 1.8f * hMed -> true
                else -> !isContinuation(item, group, gap, hMed, pageWidth)
            }
            if (startsNew) {
                val g = Group(number?.value)
                groups += g
                current = g
                if (number != null) lastNumber = number.value
            }
            current!!.lines += item
            prevBottom = item.box.bottom
        }
        return groups
    }

    private fun isContinuation(
        item: IdxLine,
        group: Group,
        gap: Float,
        hMed: Float,
        pageWidth: Int,
    ): Boolean {
        if (gap > 1.8f * hMed) return false
        val indent = item.box.left - group.left
        val closeIndent = abs(indent) <= 0.06f * pageWidth
        val indented = indent > 0.06f * pageWidth
        return closeIndent || indented
    }

    private fun dropLeadingUnnumbered(groups: MutableList<Group>, hMed: Float) {
        if (groups.size < 2) return
        val first = groups.first()
        if (first.number != null) return
        val gap = groups[1].top - first.bottom
        if (gap > hMed) groups.removeAt(0)
    }

    // ------------------------------------------------------------ 题号合法性

    private fun legalNumber(text: String, lastNumber: Int?): QuestionNumber? {
        val n = QuestionNumberParser.detect(text) ?: return null
        val rest = text.substring(n.matchEnd.coerceAtMost(text.length))
        if (rest.take(8).any { it in "页年月分共" }) return null
        if (rest.isBlank() && n.style == QuestionNumberStyle.ARABIC) return null
        if (lastNumber != null && n.value <= lastNumber) return null
        return n
    }

    // -------------------------------------------------------------- 分栏检测

    private data class ColumnSplit(
        val left: List<IdxLine>,
        val right: List<IdxLine>,
        val spanning: List<IdxLine>,
    )

    private fun detectColumnSplit(lines: List<IdxLine>, pageWidth: Int): ColumnSplit? {
        if (lines.size < 4) return null
        val minX = (pageWidth * 0.30f).toInt()
        val maxX = (pageWidth * 0.70f).toInt()
        if (maxX <= minX) return null

        val allowedCrossings = maxOf(1, lines.size / 10)
        val counts = IntArray(maxX - minX + 1) { offset ->
            val px = (minX + offset).toFloat()
            lines.count { it.box.left < px - 1f && it.box.right > px + 1f }
        }
        if (counts.min() > allowedCrossings) return null

        var bestStart = -1
        var bestWidth = 0
        var i = 0
        while (i < counts.size) {
            if (counts[i] <= allowedCrossings) {
                val start = i
                while (i < counts.size && counts[i] <= allowedCrossings) i++
                val width = i - start
                if (width > bestWidth) {
                    bestWidth = width
                    bestStart = start
                }
            } else {
                i++
            }
        }
        if (bestWidth < (pageWidth * 0.03f).toInt()) return null

        val splitX = minX + bestStart + bestWidth / 2f
        val left = mutableListOf<IdxLine>()
        val right = mutableListOf<IdxLine>()
        val spanning = mutableListOf<IdxLine>()
        lines.forEach { item ->
            when {
                item.box.left < splitX - 1f && item.box.right > splitX + 1f -> spanning += item
                item.box.centerX < splitX -> left += item
                else -> right += item
            }
        }
        val minSide = maxOf(2, (lines.size * 0.2f).toInt())
        if (left.size < minSide || right.size < minSide) return null
        return ColumnSplit(left, right, spanning)
    }

    // ------------------------------------------------------------------ 工具

    private fun medianHeight(lines: List<IdxLine>): Float {
        val heights = lines.map { it.box.height }.sorted()
        val mid = heights.size / 2
        return if (heights.size % 2 == 0) {
            (heights[mid - 1] + heights[mid]) / 2f
        } else {
            heights[mid]
        }
    }

    private fun isPageFurniture(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return true
        if (Regex("""^第\s*\d+\s*页""").containsMatchIn(t)) return true
        if (Regex("""共\s*\d+\s*页""").containsMatchIn(t)) return true
        if (Regex("""^[-—–\s]*\d{1,3}[-—–\s]*$""").matches(t)) return true
        return false
    }

    private fun toDraft(
        lines: List<IdxLine>,
        number: Int?,
        confidence: Float,
        page: OcrPage,
    ): QuestionDraft {
        val sorted = lines.sortedWith(compareBy({ it.box.top }, { it.box.left }))
        val union = sorted.drop(1).fold(sorted.first().box) { acc, l -> acc.union(l.box) }
        val padded = union.pad(paddingPx).clamp(0f, 0f, page.width.toFloat(), page.height.toFloat())
        return QuestionDraft(
            bbox = padded,
            text = QuestionText.joinLocated(sorted.map { it.line }),
            lineIndices = sorted.map { it.index }.sorted(),
            confidence = confidence,
            number = number,
        )
    }

    private fun Box.clamp(minL: Float, minT: Float, maxR: Float, maxB: Float): Box = Box(
        left = left.coerceIn(minL, maxR),
        top = top.coerceIn(minT, maxB),
        right = right.coerceIn(minL, maxR),
        bottom = bottom.coerceIn(minT, maxB),
    )
}
