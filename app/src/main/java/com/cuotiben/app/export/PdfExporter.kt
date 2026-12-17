package com.cuotiben.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import com.cuotiben.app.image.ImageStore
import com.cuotiben.domain.model.Question
import com.cuotiben.export.PageSpec
import com.cuotiben.export.PrintLayoutEngine
import com.cuotiben.export.PrintQuestion
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A4 PDF 导出：题目区图片 + 可选文本，答案独立成页，页脚页码/日期。
 */
class PdfExporter(
    private val context: Context,
    private val imageStore: ImageStore,
) {

    suspend fun export(
        questions: List<Question>,
        columns: Int = 1,
        title: String? = null,
    ): File {
        val spec = PageSpec(columns = columns)
        val engine = PrintLayoutEngine(spec)
        val printQuestions = questions.map { q ->
            PrintQuestion(
                text = q.stemText,
                imageAspect = aspectOf(q.imagePath),
                answerText = buildAnswer(q),
            )
        }
        val plan = engine.layout(printQuestions)
        val scale = context.resources.displayMetrics.densityDpi / 72f

        val document = PdfDocument()
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f
            color = android.graphics.Color.BLACK
        }
        val imageGap = 6f

        try {
            plan.pages.forEach { pageLayout ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    spec.width.toInt(),
                    spec.height.toInt(),
                    pageLayout.index + 1,
                ).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(android.graphics.Color.WHITE)

                pageLayout.blocks.forEach { block ->
                    if (block.imageHeight > 0f) {
                        val bitmap = loadScaled(questions[block.questionIndex].imagePath, block.width * scale)
                        if (bitmap != null) {
                            val dst = Rect(
                                block.x.toInt(),
                                block.y.toInt(),
                                (block.x + block.width).toInt(),
                                (block.y + block.imageHeight).toInt(),
                            )
                            canvas.drawBitmap(bitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG))
                            bitmap.recycle()
                        }
                    }
                    val textTop = block.y + block.imageHeight + (if (block.imageHeight > 0f) imageGap else 0f)
                    drawText(canvas, block.textFor(questions), block.x, textTop, block.width, textPaint)
                }

                drawFooter(canvas, spec, pageLayout.index + 1, plan.pageCount, title)
                document.finishPage(page)
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "cuotiben_$stamp.pdf")
            file.outputStream().use { document.writeTo(it) }
            return file
        } finally {
            document.close()
        }
    }

    private fun com.cuotiben.export.PlacedBlock.textFor(
        questions: List<Question>,
    ): String {
        val q = questions[questionIndex]
        return if (isAnswer) {
            buildString {
                append("#${questionIndex + 1}")
                q.answerText?.takeIf { it.isNotBlank() }?.let { append(" 答案：").append(it) }
                q.analysisText?.takeIf { it.isNotBlank() }?.let { append("\n解析：").append(it) }
            }
        } else {
            q.stemText
        }
    }

    private fun buildAnswer(q: Question): String? {
        val answer = q.answerText?.takeIf { it.isNotBlank() } ?: return null
        val analysis = q.analysisText?.takeIf { it.isNotBlank() }
        return if (analysis == null) answer else "$answer\n$analysis"
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        top: Float,
        width: Float,
        paint: TextPaint,
    ) {
        if (text.isBlank()) return
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
            .setLineSpacing(2f, 1f)
            .build()
        canvas.save()
        canvas.translate(x, top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawFooter(
        canvas: Canvas,
        spec: PageSpec,
        page: Int,
        total: Int,
        title: String?,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = android.graphics.Color.GRAY
        }
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val left = listOfNotNull(title, date).joinToString(" · ")
        val y = spec.height - 22f
        canvas.drawText(left, spec.margin, y, paint)
        val right = "$page / $total"
        val width = paint.measureText(right)
        canvas.drawText(right, spec.width - spec.margin - width, y, paint)
    }

    private fun aspectOf(imagePath: String?): Float? {
        if (imagePath == null) return null
        val file = imageStore.resolveFile(imagePath) ?: return null
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        return options.outWidth.toFloat() / options.outHeight
    }

    private fun loadScaled(imagePath: String?, targetWidth: Float): Bitmap? {
        if (imagePath == null) return null
        val file = imageStore.resolveFile(imagePath) ?: return null
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }
}
