package com.cuotiben.app.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.File
import java.util.UUID

data class SavedImage(
    val mainRelativePath: String,
    val thumbRelativePath: String,
)

/**
 * 题目图片存储：files/images/ 原图（长边 ≤1600，WebP 80）、files/thumbs/ 缩略图（长边 256）。
 * 数据库只存相对 filesDir 的路径。
 */
class ImageStore(private val context: Context) {

    private val filesDir: File get() = context.filesDir
    private val imagesDir: File get() = File(filesDir, IMAGES_DIR)
    private val thumbsDir: File get() = File(filesDir, THUMBS_DIR)

    fun saveQuestionImage(bitmap: Bitmap): SavedImage {
        imagesDir.mkdirs()
        thumbsDir.mkdirs()

        val id = "q_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val mainName = "$id.webp"
        val thumbName = "$id.webp"

        val main = bitmap.scaledToMaxEdge(MAX_MAIN_EDGE)
        writeWebp(main, File(imagesDir, mainName))
        if (main !== bitmap) main.recycle()

        val thumb = bitmap.scaledToMaxEdge(MAX_THUMB_EDGE)
        writeWebp(thumb, File(thumbsDir, thumbName))
        if (thumb !== bitmap) thumb.recycle()

        return SavedImage(
            mainRelativePath = "$IMAGES_DIR/$mainName",
            thumbRelativePath = "$THUMBS_DIR/$thumbName",
        )
    }

    fun load(relativePath: String): Bitmap? {
        val file = resolve(relativePath) ?: return null
        return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }

    fun resolveFile(relativePath: String): File? = resolve(relativePath)

    fun delete(relativePath: String) {
        resolve(relativePath)?.delete()
    }

    private fun resolve(relativePath: String): File? {
        val root = filesDir.canonicalFile
        val file = File(filesDir, relativePath).canonicalFile
        return if (file.path.startsWith(root.path)) file else null
    }

    private fun writeWebp(bitmap: Bitmap, file: File) {
        file.outputStream().use { out ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, WEBP_QUALITY, out)
        }
    }

    companion object {
        const val IMAGES_DIR = "images"
        const val THUMBS_DIR = "thumbs"
        const val MAX_MAIN_EDGE = 1600
        const val MAX_THUMB_EDGE = 256
        const val WEBP_QUALITY = 80

        /** 由原图相对路径推出缩略图相对路径；非 images/ 下返回 null。 */
        fun thumbPathFor(imagePath: String?): String? {
            if (imagePath == null) return null
            val prefix = "$IMAGES_DIR/"
            if (!imagePath.startsWith(prefix)) return null
            return "$THUMBS_DIR/" + imagePath.removePrefix(prefix)
        }
    }
}
