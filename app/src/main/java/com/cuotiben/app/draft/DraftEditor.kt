package com.cuotiben.app.draft

import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrPage
import com.cuotiben.segmentation.QuestionDraft

/**
 * 草稿的几何/文本重算与编辑操作（合并、拆分、边界移动）。可纯 JVM 测试。
 */
object DraftEditor {

    private const val PADDING = 8f

    fun fromQuestionDraft(draft: QuestionDraft): DraftItem = DraftItem(
        bbox = draft.bbox,
        stemText = draft.text,
        lineIndices = draft.lineIndices,
        confidence = draft.confidence,
        number = draft.number,
    )

    fun recompute(item: DraftItem, page: OcrPage?, lineIndices: List<Int>): DraftItem {
        if (page == null || lineIndices.isEmpty()) return item.copy(lineIndices = lineIndices)
        val boxes = lineIndices.map { page.lines[it].box }
        val union = boxes.reduce { a, b -> a.union(b) }.pad(PADDING)
        val text = lineIndices.sortedBy { page.lines[it].box.top }.joinToString("\n") { page.lines[it].text }
        return item.copy(
            bbox = union,
            stemText = text,
            lineIndices = lineIndices.sorted(),
        )
    }

    /** 把 i / i+1 的边界移到 y（页面坐标），按行中心分配。 */
    fun moveBoundary(
        drafts: List<DraftItem>,
        page: OcrPage?,
        index: Int,
        y: Float,
    ): List<DraftItem> {
        if (page == null) return drafts
        if (index !in 0 until drafts.size - 1) return drafts
        val a = drafts[index]
        val b = drafts[index + 1]
        val all = (a.lineIndices + b.lineIndices).distinct().sorted()
        if (all.size < 2) return drafts
        val above = all.filter { page.lines[it].box.centerY < y }
        val below = all.filterNot { it in above }
        if (above.isEmpty() || below.isEmpty()) return drafts
        val newA = recompute(a, page, above)
        val newB = recompute(b, page, below)
        return drafts.toMutableList().apply {
            this[index] = newA
            this[index + 1] = newB
        }
    }

    fun mergeWithPrevious(drafts: List<DraftItem>, page: OcrPage?, index: Int): List<DraftItem> {
        if (index !in 1 until drafts.size) return drafts
        val prev = drafts[index - 1]
        val cur = drafts[index]
        val mergedLines = (prev.lineIndices + cur.lineIndices).distinct()
        val merged = recompute(prev, page, mergedLines).copy(
            stemText = listOf(prev.stemText, cur.stemText).filter { it.isNotBlank() }.joinToString("\n"),
            answerText = listOf(prev.answerText, cur.answerText).filter { it.isNotBlank() }.joinToString("\n"),
            number = prev.number ?: cur.number,
        )
        return drafts.toMutableList().apply {
            this[index - 1] = merged
            removeAt(index)
        }
    }

    /** 在草稿内部最大行间距处拆成两题；行数据缺失时按文本框中心水平/垂直折半。 */
    fun split(drafts: List<DraftItem>, page: OcrPage?, index: Int): List<DraftItem> {
        if (index !in drafts.indices) return drafts
        val item = drafts[index]
        if (page == null || item.lineIndices.size < 2) {
            val mid = (item.bbox.top + item.bbox.bottom) / 2f
            val first = item.copy(bbox = Box(item.bbox.left, item.bbox.top, item.bbox.right, mid))
            val second = item.copy(bbox = Box(item.bbox.left, mid, item.bbox.right, item.bbox.bottom))
            return drafts.toMutableList().apply {
                this[index] = first
                add(index + 1, second)
            }
        }

        val sorted = item.lineIndices.sortedBy { page.lines[it].box.top }
        var splitAt = -1
        var bestGap = 0f
        for (i in 0 until sorted.size - 1) {
            val gap = page.lines[sorted[i + 1]].box.top - page.lines[sorted[i]].box.bottom
            if (gap > bestGap) {
                bestGap = gap
                splitAt = i
            }
        }
        val cut = if (splitAt >= 0 && bestGap > 0f) splitAt + 1 else sorted.size / 2
        val first = sorted.subList(0, cut).toList()
        val second = sorted.subList(cut, sorted.size).toList()
        if (first.isEmpty() || second.isEmpty()) return drafts

        val a = recompute(item, page, first)
        val b = recompute(item.copy(stemText = ""), page, second)
        return drafts.toMutableList().apply {
            this[index] = a
            add(index + 1, b)
        }
    }

    fun delete(drafts: List<DraftItem>, index: Int): List<DraftItem> {
        if (index !in drafts.indices) return drafts
        return drafts.toMutableList().apply { removeAt(index) }
    }

    /** 只有纵向相邻（不重叠）的草稿才允许拖边界。 */
    fun draggableBoundaries(drafts: List<DraftItem>): List<Int> =
        (0 until drafts.size - 1).filter { i ->
            val a = drafts[i].bbox
            val b = drafts[i + 1].bbox
            val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
            b.top > a.bottom && overlapX > 0f
        }
}
