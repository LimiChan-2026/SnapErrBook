package com.cuotiben.export

import kotlin.math.ceil
import kotlin.math.max

/**
 * A4 竖版排版参数（单位 point）。
 */
data class PageSpec(
    val width: Float = 595f,
    val height: Float = 842f,
    val margin: Float = 45f,
    val columns: Int = 1,
    val columnGap: Float = 14f,
    val footerHeight: Float = 18f,
) {
    init {
        require(columns >= 1) { "columns 至少 1" }
        require(width > margin * 2) { "页宽不足以容纳边距" }
    }

    val contentWidth: Float get() = width - margin * 2
    val contentHeight: Float get() = height - margin * 2 - footerHeight
    val columnWidth: Float
        get() = if (columns == 1) contentWidth
        else (contentWidth - columnGap * (columns - 1)) / columns
}

data class PrintQuestion(
    val text: String,
    val imageAspect: Float? = null,
    val answerText: String? = null,
)

data class PlacedBlock(
    val questionIndex: Int,
    val isAnswer: Boolean,
    val page: Int,
    val column: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val imageHeight: Float,
    val textHeight: Float,
) {
    val height: Float get() = imageHeight + textHeight
}

data class PageLayout(
    val index: Int,
    val blocks: List<PlacedBlock>,
)

data class LayoutPlan(
    val pages: List<PageLayout>,
    val spec: PageSpec,
) {
    val pageCount: Int get() = pages.size
}

class PrintLayoutEngine(
    private val spec: PageSpec = PageSpec(),
    private val fontSize: Float = 11f,
    private val lineHeight: Float = 16f,
    private val blockGap: Float = 14f,
    private val imageTextGap: Float = 6f,
) {

    fun layout(questions: List<PrintQuestion>): LayoutPlan {
        val pages = mutableListOf<MutableList<PlacedBlock>>()
        var page = 0
        var column = 0
        var y = 0f
        fun newPage() {
            pages.add(mutableListOf())
            page = pages.size - 1
            column = 0
            y = 0f
        }
        newPage()

        fun place(block: (page: Int, column: Int, y: Float) -> PlacedBlock, height: Float) {
            if (y > 0f && y + height > spec.contentHeight) {
                column++
                y = 0f
                if (column >= spec.columns) {
                    newPage()
                }
            }
            pages[page] += block(page, column, y)
            y += height + blockGap
        }

        questions.forEachIndexed { index, q ->
            val imageHeight = imageHeight(q.imageAspect, spec.columnWidth)
            val textHeight = estimateTextHeight(q.text, spec.columnWidth)
            val height = imageHeight + (if (imageHeight > 0f) imageTextGap else 0f) + textHeight
            place(
                { p, c, yy -> PlacedBlock(index, false, p, c, columnX(c), yy, spec.columnWidth, imageHeight, textHeight) },
                height,
            )
        }

        val answers = questions.mapIndexedNotNull { index, q ->
            val answer = q.answerText?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            index to answer
        }
        if (answers.isNotEmpty()) {
            // 答案独立成页：先换页
            newPage()
            answers.forEach { (index, answer) ->
                val text = "#${index + 1} 答案：$answer"
                val textHeight = estimateTextHeight(text, spec.columnWidth)
                place(
                    { p, c, yy -> PlacedBlock(index, true, p, c, columnX(c), yy, spec.columnWidth, 0f, textHeight) },
                    textHeight,
                )
            }
        }

        return LayoutPlan(
            pages = pages.mapIndexed { i, blocks -> PageLayout(i, blocks) },
            spec = spec,
        )
    }

    fun columnX(column: Int): Float = spec.margin + column * (spec.columnWidth + spec.columnGap)

    fun imageHeight(aspect: Float?, columnWidth: Float): Float {
        if (aspect == null || aspect <= 0f) return 0f
        val h = columnWidth / aspect
        return h.coerceAtMost(spec.contentHeight * 0.6f)
    }

    fun estimateTextHeight(text: String, width: Float): Float {
        if (text.isBlank()) return 0f
        val perLine = max(1, (width / (fontSize * 0.95f)).toInt())
        var lines = 0
        text.split('\n').forEach { line ->
            lines += max(1, ceil(line.length.toFloat() / perLine).toInt())
        }
        return lines * lineHeight
    }
}
