package com.example.data.media

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/**
 * Pengekod GIF89a Kotlin tulen untuk mengeksport animasi Flipbook photobooth.
 * Menggunakan palet warna pastel-adaptif 256 warna (6x7x6 + kelabu) & pemampatan LZW pantas.
 */
object GifEncoder {

    fun encode(frames: List<Bitmap>, delayMs: Long, loopForever: Boolean = true): ByteArray {
        require(frames.isNotEmpty()) { "Sekurang-kurangnya satu bingkai diperlukan untuk GIF." }
        val out = ByteArrayOutputStream()
        val width = frames.first().width
        val height = frames.first().height
        val palette = buildGlobalPalette()

        // Header GIF89a
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor
        writeShort(out, width)
        writeShort(out, height)
        out.write(0xF7) // Global Color Table flag=1, color res=7, sort=0, size=7 (256 colors)
        out.write(0x00) // Background color index
        out.write(0x00) // Pixel aspect ratio

        // Global Color Table (256 * 3 bytes)
        for (color in palette) {
            out.write((color shr 16) and 0xFF)
            out.write((color shr 8) and 0xFF)
            out.write(color and 0xFF)
        }

        // Netscape 2.0 Application Extension untuk ulangan tanpa had
        if (loopForever) {
            out.write(0x21)
            out.write(0xFF)
            out.write(11)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(3)
            out.write(1)
            writeShort(out, 0) // 0 = loop forever
            out.write(0)
        }

        val delayCs = (delayMs / 10L).coerceIn(5L, 500L).toInt()
        val pixels = IntArray(width * height)
        val indexed = ByteArray(width * height)

        for (raw in frames) {
            val frame = if (raw.width == width && raw.height == height) {
                raw
            } else {
                Bitmap.createScaledBitmap(raw, width, height, true)
            }
            frame.getPixels(pixels, 0, width, 0, 0, width, height)

            // Quantize setiap piksel ke indeks palet 256 warna dengan ordered Bayer dither ringan
            for (y in 0 until height) {
                val rowOffset = y * width
                for (x in 0 until width) {
                    val idx = rowOffset + x
                    val argb = pixels[idx]
                    val dither = BAYER_2X2[(y and 1) * 2 + (x and 1)]
                    val r = (Color.red(argb) + dither).coerceIn(0, 255)
                    val g = (Color.green(argb) + dither).coerceIn(0, 255)
                    val b = (Color.blue(argb) + dither).coerceIn(0, 255)
                    indexed[idx] = mapRgbToPaletteIndex(r, g, b, palette).toByte()
                }
            }

            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x04) // disposal = do not dispose
            writeShort(out, delayCs)
            out.write(0x00) // transparent index
            out.write(0x00)

            // Image Descriptor
            out.write(0x2C)
            writeShort(out, 0)
            writeShort(out, 0)
            writeShort(out, width)
            writeShort(out, height)
            out.write(0x00) // Use Global Color Table, no interlace

            // LZW Image Data
            lzwEncode(out, indexed, minCodeSize = 8)

            if (frame !== raw && !frame.isRecycled) {
                frame.recycle()
            }
        }

        // Trailer
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun buildGlobalPalette(): IntArray {
        val palette = IntArray(256)
        var idx = 0
        // 6 x 7 x 6 = 252 warna RGB sekata (sangat cantik untuk tona kulit & pastel)
        for (r in 0 until 6) {
            val rv = (r * 255 + 2) / 5
            for (g in 0 until 7) {
                val gv = (g * 255 + 3) / 6
                for (b in 0 until 6) {
                    val bv = (b * 255 + 2) / 5
                    palette[idx++] = Color.rgb(rv, gv, bv)
                }
            }
        }
        // Baki 4 warna pastel & kelabu bonus
        palette[252] = Color.rgb(255, 248, 252) // cream milk
        palette[253] = Color.rgb(255, 196, 222) // cotton pink
        palette[254] = Color.rgb(215, 194, 255) // lavender cloud
        palette[255] = Color.rgb(51, 24, 48)    // plum ink
        return palette
    }

    private fun mapRgbToPaletteIndex(r: Int, g: Int, b: Int, palette: IntArray): Int {
        // Kira indeks kiub 6x7x6 secara O(1) — pantas dan bebas lag!
        val ri = ((r * 5) + 127) / 255
        val gi = ((g * 6) + 127) / 255
        val bi = ((b * 5) + 127) / 255
        val baseIdx = ri * 42 + gi * 6 + bi

        // Semak jika hampir dengan warna pastel bonus
        if (r > 240 && g > 235 && b > 240) return 252
        if (r > 235 && g in 180..215 && b in 205..238 && abs(r - g) > 35) return 253
        return baseIdx.coerceIn(0, 251)
    }

    private val BAYER_2X2 = intArrayOf(-12, 6, 12, -6)

    private fun writeShort(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    private fun lzwEncode(out: ByteArrayOutputStream, data: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1

        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val maxTableSize = 4096

        val hashKeys = IntArray(5003) { -1 }
        val hashCodes = IntArray(5003)

        fun resetTable() {
            hashKeys.fill(-1)
            codeSize = minCodeSize + 1
            nextCode = eoiCode + 1
        }

        val bitBuf = BitWriter(out)
        bitBuf.writeBits(clearCode, codeSize)

        var prefix = data[0].toInt() and 0xFF
        for (i in 1 until data.size) {
            val k = data[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            var slot = ((key * 2654435761L) ushr 19).toInt() % 5003
            if (slot < 0) slot += 5003
            var found = -1
            while (hashKeys[slot] != -1) {
                if (hashKeys[slot] == key) {
                    found = hashCodes[slot]
                    break
                }
                slot++
                if (slot >= 5003) slot = 0
            }

            if (found != -1) {
                prefix = found
            } else {
                bitBuf.writeBits(prefix, codeSize)
                if (nextCode < maxTableSize) {
                    hashKeys[slot] = key
                    hashCodes[slot] = nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    bitBuf.writeBits(clearCode, codeSize)
                    resetTable()
                }
                prefix = k
            }
        }

        bitBuf.writeBits(prefix, codeSize)
        bitBuf.writeBits(eoiCode, codeSize)
        bitBuf.flush()
        out.write(0) // Block terminator
    }

    private class BitWriter(private val out: ByteArrayOutputStream) {
        private var curAccum = 0
        private var curBits = 0
        private val block = ByteArray(255)
        private var blockCount = 0

        fun writeBits(code: Int, bits: Int) {
            curAccum = curAccum or (code shl curBits)
            curBits += bits
            while (curBits >= 8) {
                emitByte(curAccum and 0xFF)
                curAccum = curAccum shr 8
                curBits -= 8
            }
        }

        private fun emitByte(b: Int) {
            block[blockCount++] = b.toByte()
            if (blockCount == 254) {
                flushBlock()
            }
        }

        private fun flushBlock() {
            if (blockCount > 0) {
                out.write(blockCount)
                out.write(block, 0, blockCount)
                blockCount = 0
            }
        }

        fun flush() {
            if (curBits > 0) {
                emitByte(curAccum and 0xFF)
                curAccum = 0
                curBits = 0
            }
            flushBlock()
        }
    }
}
