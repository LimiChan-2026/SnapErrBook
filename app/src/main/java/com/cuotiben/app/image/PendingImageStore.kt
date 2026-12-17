package com.cuotiben.app.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * 待校正图片的临时落盘位（cache 内，单槽）。避免用 Intent 传大 Bitmap。
 */
open class PendingImageStore(private val context: Context) {

    private val file: File get() = File(context.cacheDir, "pending_import.jpg")

    fun save(bitmap: Bitmap): File {
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        return file
    }

    open fun load(): Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null

    fun clear() {
        if (file.exists()) file.delete()
    }
}
