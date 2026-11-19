package com.cuotiben.image

/**
 * 读取 JPEG 的 EXIF Orientation（1..8）。不依赖 Android，用于导入图片时旋正。
 * 解析失败一律返回 1（不旋转）。
 */
object JpegExifOrientation {

    fun read(bytes: ByteArray): Int {
        if (bytes.size < 4) return 1
        if ((bytes[0].toInt() and 0xFF) != 0xFF || (bytes[1].toInt() and 0xFF) != 0xD8) return 1

        var i = 2
        while (i + 4 <= bytes.size) {
            if ((bytes[i].toInt() and 0xFF) != 0xFF) {
                i++
                continue
            }
            val marker = bytes[i + 1].toInt() and 0xFF
            if (marker == 0x00 || marker == 0x01 || marker in 0xD0..0xD8) {
                i += 2
                continue
            }
            if (marker == 0xDA || marker == 0xD9) break

            val length = u16be(bytes, i + 2)
            if (length < 2 || i + 2 + length > bytes.size) break

            if (marker == 0xE1) {
                val segStart = i + 4
                if (segStart + 6 <= bytes.size && isExifHeader(bytes, segStart)) {
                    val tiffStart = segStart + 6
                    val tiffEnd = i + 2 + length
                    val orientation = readTiffOrientation(bytes, tiffStart, tiffEnd)
                    if (orientation != null) return orientation
                }
            }
            i += 2 + length
        }
        return 1
    }

    private fun isExifHeader(bytes: ByteArray, at: Int): Boolean =
        bytes[at] == 'E'.code.toByte() &&
            bytes[at + 1] == 'x'.code.toByte() &&
            bytes[at + 2] == 'i'.code.toByte() &&
            bytes[at + 3] == 'f'.code.toByte() &&
            bytes[at + 4] == 0.toByte() &&
            bytes[at + 5] == 0.toByte()

    private fun readTiffOrientation(bytes: ByteArray, start: Int, end: Int): Int? {
        if (start + 8 > end) return null
        val little = when {
            bytes[start] == 'I'.code.toByte() && bytes[start + 1] == 'I'.code.toByte() -> true
            bytes[start] == 'M'.code.toByte() && bytes[start + 1] == 'M'.code.toByte() -> false
            else -> return null
        }
        val magic = u16(bytes, start + 2, little)
        if (magic != 42) return null

        val ifdOffset = u32(bytes, start + 4, little).toInt()
        val ifd = start + ifdOffset
        if (ifd + 2 > end) return null
        val count = u16(bytes, ifd, little)
        if (count <= 0 || count > 512) return null

        for (n in 0 until count) {
            val entry = ifd + 2 + n * 12
            if (entry + 12 > end) return null
            val tag = u16(bytes, entry, little)
            if (tag == 0x0112) {
                val type = u16(bytes, entry + 2, little)
                val valueCount = u32(bytes, entry + 4, little)
                if (type != 3 || valueCount < 1) return null
                val value = u16(bytes, entry + 8, little)
                return if (value in 1..8) value else null
            }
        }
        return null
    }

    private fun u16be(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0xFF) shl 8) or (bytes[at + 1].toInt() and 0xFF)

    private fun u16(bytes: ByteArray, at: Int, little: Boolean): Int =
        if (little) {
            (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)
        } else {
            ((bytes[at].toInt() and 0xFF) shl 8) or (bytes[at + 1].toInt() and 0xFF)
        }

    private fun u32(bytes: ByteArray, at: Int, little: Boolean): Long {
        val b0 = (bytes[at].toInt() and 0xFF).toLong()
        val b1 = (bytes[at + 1].toInt() and 0xFF).toLong()
        val b2 = (bytes[at + 2].toInt() and 0xFF).toLong()
        val b3 = (bytes[at + 3].toInt() and 0xFF).toLong()
        return if (little) b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        else (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }
}
