package com.cuotiben.app.image

import android.graphics.BitmapFactory

import android.graphics.Bitmap
import android.graphics.Matrix
import com.cuotiben.image.GrayImage
import com.cuotiben.image.ImageEnhancer
import com.cuotiben.image.JpegExifOrientation
import com.cuotiben.segmentation.Box

fun Bitmap.toGrayImage(): GrayImage {
    val w = width
    val h = height
    val pixels = IntArray(w * h)
    getPixels(pixels, 0, w, 0, 0, w, h)
    val gray = ByteArray(w * h)
    for (i in pixels.indices) {
        val c = pixels[i]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        gray[i] = ((r * 299 + g * 587 + b * 114) / 1000).toByte()
    }
    return GrayImage(w, h, gray)
}

fun Bitmap.scaledToMaxEdge(maxEdge: Int): Bitmap {
    val longest = maxOf(width, height)
    if (longest <= maxEdge) return this
    val scale = maxEdge.toFloat() / longest
    val w = (width * scale).toInt().coerceAtLeast(1)
    val h = (height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(this, w, h, true)
}

/**
 * 生成给 OCR 用的增强图：灰度 + 去阴影。原图另存，不参与覆盖。
 */
fun Bitmap.enhancedForOcr(): Bitmap {
    val w = width
    val h = height
    val pixels = IntArray(w * h)
    getPixels(pixels, 0, w, 0, 0, w, h)
    val gray = ImageEnhancer.toGray(pixels, w, h)
    val block = (minOf(w, h) / 12).coerceIn(24, 96)
    val flat = ImageEnhancer.removeShadow(gray, blockSize = block)
    val out = IntArray(w * h)
    for (i in out.indices) {
        val v = flat.pixels[i].toInt() and 0xFF
        out[i] = (255 shl 24) or (v shl 16) or (v shl 8) or v
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

/** 解码 JPEG 并按 EXIF Orientation 旋正（PNG/其他无 EXIF 时保持原样）。 */
fun decodeOriented(bytes: ByteArray): Bitmap? {
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    return bitmap.applyOrientation(JpegExifOrientation.read(bytes))
}

fun Bitmap.applyOrientation(orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        2 -> matrix.setScale(-1f, 1f)
        3 -> matrix.setRotate(180f)
        4 -> matrix.setScale(1f, -1f)
        5 -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
        6 -> matrix.setRotate(90f)
        7 -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
        8 -> matrix.setRotate(-90f)
        else -> return this
    }
    val rotated = Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    if (rotated !== this) recycle()
    return rotated
}

/** 按页面坐标裁剪（已夹取到图像范围内）。 */
fun Bitmap.cropTo(box: Box): Bitmap {
    val left = box.left.toInt().coerceIn(0, width - 1)
    val top = box.top.toInt().coerceIn(0, height - 1)
    val right = box.right.toInt().coerceIn(left + 1, width)
    val bottom = box.bottom.toInt().coerceIn(top + 1, height)
    return Bitmap.createBitmap(this, left, top, right - left, bottom - top)
}

/** 裁剪并限制长边，用于列表/结果页缩略预览（避免持有大图）。 */
fun Bitmap.cropToThumb(box: Box, maxEdge: Int = 256): Bitmap {
    val crop = cropTo(box)
    val scaled = crop.scaledToMaxEdge(maxEdge)
    if (scaled !== crop) crop.recycle()
    return scaled
}
