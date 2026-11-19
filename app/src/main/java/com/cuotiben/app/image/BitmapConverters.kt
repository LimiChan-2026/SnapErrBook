package com.cuotiben.app.image

import android.graphics.Bitmap
import com.cuotiben.image.GrayImage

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
