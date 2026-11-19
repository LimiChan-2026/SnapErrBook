package com.cuotiben.app.image

import android.graphics.Bitmap
import com.cuotiben.image.GrayImage
import com.cuotiben.image.ImageEnhancer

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
