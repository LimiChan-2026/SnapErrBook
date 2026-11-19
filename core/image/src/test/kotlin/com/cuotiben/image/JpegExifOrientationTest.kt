package com.cuotiben.image

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream

class JpegExifOrientationTest {

    private fun u16(out: ByteArrayOutputStream, v: Int, little: Boolean) {
        if (little) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        } else {
            out.write((v shr 8) and 0xFF)
            out.write(v and 0xFF)
        }
    }

    private fun u32(out: ByteArrayOutputStream, v: Long, little: Boolean) {
        if (little) {
            out.write((v and 0xFF).toInt())
            out.write(((v shr 8) and 0xFF).toInt())
            out.write(((v shr 16) and 0xFF).toInt())
            out.write(((v shr 24) and 0xFF).toInt())
        } else {
            out.write(((v shr 24) and 0xFF).toInt())
            out.write(((v shr 16) and 0xFF).toInt())
            out.write(((v shr 8) and 0xFF).toInt())
            out.write((v and 0xFF).toInt())
        }
    }

    private fun jpegWithOrientation(orientation: Int, little: Boolean): ByteArray {
        val tiff = ByteArrayOutputStream()
        tiff.write("II".toByteArray(Charsets.US_ASCII).let { if (little) it else "MM".toByteArray(Charsets.US_ASCII) })
        u16(tiff, 42, little)
        u32(tiff, 8, little)
        u16(tiff, 1, little)
        u16(tiff, 0x0112, little)
        u16(tiff, 3, little)
        u32(tiff, 1, little)
        u16(tiff, orientation, little)
        u16(tiff, 0, little)
        u32(tiff, 0, little)

        val out = ByteArrayOutputStream()
        out.write(0xFF)
        out.write(0xD8)
        out.write(0xFF)
        out.write(0xE1)
        val segLen = 2 + 6 + tiff.size()
        u16(out, segLen, little = false)
        out.write("Exif".toByteArray(Charsets.US_ASCII))
        out.write(0)
        out.write(0)
        out.write(tiff.toByteArray())
        out.write(0xFF)
        out.write(0xD9)
        return out.toByteArray()
    }

    @Test
    fun readsLittleEndianOrientation() {
        assertEquals(6, JpegExifOrientation.read(jpegWithOrientation(6, little = true)))
    }

    @Test
    fun readsBigEndianOrientation() {
        assertEquals(8, JpegExifOrientation.read(jpegWithOrientation(8, little = false)))
    }

    @Test
    fun allValidOrientations() {
        for (o in 1..8) {
            assertEquals(o, JpegExifOrientation.read(jpegWithOrientation(o, little = true)))
        }
    }

    @Test
    fun noExifReturnsOne() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        assertEquals(1, JpegExifOrientation.read(jpeg))
    }

    @Test
    fun garbageReturnsOne() {
        assertEquals(1, JpegExifOrientation.read(ByteArray(16)))
        assertEquals(1, JpegExifOrientation.read(ByteArray(0)))
    }

    @Test
    fun truncatedExifReturnsOne() {
        val full = jpegWithOrientation(6, little = true)
        val truncated = full.copyOfRange(0, 12)
        assertEquals(1, JpegExifOrientation.read(truncated))
    }

    @Test
    fun pngReturnsOne() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertEquals(1, JpegExifOrientation.read(png))
    }
}
