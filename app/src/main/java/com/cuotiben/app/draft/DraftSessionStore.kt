package com.cuotiben.app.draft

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.cuotiben.domain.model.OcrJob
import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrPage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DraftItem(
    val bbox: Box,
    val stemText: String,
    val answerText: String = "",
    val analysisText: String = "",
    val lineIndices: List<Int> = emptyList(),
    val confidence: Float = 0f,
    val number: Int? = null,
)

/**
 * 当前切题会话（单例）：页面位图 + OCR 行 + 草稿列表。
 * 草稿变化时由 ViewModel 写入 ocr_jobs.rawJson，页面图落盘到 files/drafts/，用于杀进程恢复。
 */
class DraftSessionStore(private val context: Context) {

    var jobId: Long? = null
        private set
    var source: String = ""
        private set
    var ocrPage: OcrPage? = null
        private set
    var pageBitmap: Bitmap? = null
        private set
    var drafts: List<DraftItem> = emptyList()
        private set

    private val draftsDir: File get() = File(context.filesDir, DRAFTS_DIR)

    fun start(jobId: Long, source: String, bitmap: Bitmap, page: OcrPage, drafts: List<DraftItem>) {
        this.jobId = jobId
        this.source = source
        this.pageBitmap = bitmap
        this.ocrPage = page
        this.drafts = drafts
        savePageImage(jobId, bitmap)
    }

    fun updateDrafts(drafts: List<DraftItem>) {
        this.drafts = drafts
    }

    fun clear() {
        jobId = null
        source = ""
        ocrPage = null
        pageBitmap = null
        drafts = emptyList()
    }

    fun deletePersisted(jobId: Long) {
        File(draftsDir, "${jobId}_page.jpg").delete()
    }

    fun restoreFromJob(job: OcrJob): Boolean {
        val json = job.rawJson ?: return false
        val restored = runCatching { draftsFromJson(json) }.getOrNull() ?: return false
        if (restored.isEmpty()) return false
        val file = File(draftsDir, "${job.id}_page.jpg")
        val bitmap = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        this.jobId = job.id
        this.source = job.imageUri
        this.pageBitmap = bitmap
        this.ocrPage = null
        this.drafts = restored
        return true
    }

    private fun savePageImage(jobId: Long, bitmap: Bitmap) {
        draftsDir.mkdirs()
        File(draftsDir, "${jobId}_page.jpg").outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
    }

    companion object {
        const val DRAFTS_DIR = "drafts"

        fun draftsToJson(drafts: List<DraftItem>): String {
            val arr = JSONArray()
            drafts.forEach { d ->
                val o = JSONObject()
                o.put("l", d.bbox.left.toDouble())
                o.put("t", d.bbox.top.toDouble())
                o.put("r", d.bbox.right.toDouble())
                o.put("b", d.bbox.bottom.toDouble())
                o.put("stem", d.stemText)
                o.put("answer", d.answerText)
                o.put("analysis", d.analysisText)
                o.put("lines", JSONArray(d.lineIndices))
                o.put("conf", d.confidence.toDouble())
                d.number?.let { o.put("number", it) }
                arr.put(o)
            }
            return arr.toString()
        }

        fun draftsFromJson(json: String): List<DraftItem> {
            val arr = JSONArray(json)
            val out = mutableListOf<DraftItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val linesArr = o.optJSONArray("lines") ?: JSONArray()
                val lines = (0 until linesArr.length()).map { linesArr.getInt(it) }
                out += DraftItem(
                    bbox = Box(
                        o.getDouble("l").toFloat(),
                        o.getDouble("t").toFloat(),
                        o.getDouble("r").toFloat(),
                        o.getDouble("b").toFloat(),
                    ),
                    stemText = o.optString("stem", ""),
                    answerText = o.optString("answer", ""),
                    analysisText = o.optString("analysis", ""),
                    lineIndices = lines,
                    confidence = o.optDouble("conf", 0.0).toFloat(),
                    number = if (o.has("number")) o.getInt("number") else null,
                )
            }
            return out
        }
    }
}
