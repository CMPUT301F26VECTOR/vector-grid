package com.example.project_halfway

import com.google.zxing.common.BitMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for QrImageReader: reading a campsite's own QR code back out of
 * a picture, and pictures with no code (US 02.02.01). No Android needed.
 */
class QrImageReaderTest {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun pixelsOf(matrix: BitMatrix, dark: Int = black, light: Int = white) =
        IntArray(matrix.width * matrix.height) { i ->
            if (matrix[i % matrix.width, i / matrix.width]) dark else light
        }

    @Test
    fun aCampsitesCodeOpensThatCampsite() {
        for (id in listOf("Xy7Kp2LmQ9aBcD3eFgHi", "q8Rt5VwZ1nMkL0pOiUyT")) {
            val matrix = CampsiteQr.matrixFor(CampsiteQr.linkFor(id), 400)
            val text = QrImageReader.readPixels(pixelsOf(matrix), 400, 400)
            assertEquals(id, CampsiteQr.campsiteIdFrom(text))
        }
    }

    @Test
    fun aLightCodeOnADarkBackgroundIsRead() {
        val matrix = CampsiteQr.matrixFor(CampsiteQr.linkFor("abc123"), 400)
        val text = QrImageReader.readPixels(pixelsOf(matrix, dark = white, light = black), 400, 400)
        assertEquals("campermax://campsite/abc123", text)
    }

    @Test
    fun aCodeInsideABiggerPictureIsRead() {
        val matrix = CampsiteQr.matrixFor(CampsiteQr.linkFor("abc123"), 300)
        val width = 1080
        val height = 1920
        val pixels = IntArray(width * height) { white }
        for (y in 0 until 300) for (x in 0 until 300) {
            if (matrix[x, y]) pixels[(y + 700) * width + x + 400] = black
        }
        assertEquals("campermax://campsite/abc123", QrImageReader.readPixels(pixels, width, height))
    }

    @Test
    fun aPictureWithNoCodeGivesNothing() {
        assertNull(QrImageReader.readPixels(IntArray(200 * 200) { white }, 200, 200))
        assertNull(QrImageReader.readPixels(IntArray(200 * 200) { if (it % 7 == 0) black else white }, 200, 200))
    }

    @Test
    fun onlyBigPicturesAreShrunk() {
        assertEquals(1, QrImageReader.sampleSizeFor(1080, 1920))
        assertEquals(2, QrImageReader.sampleSizeFor(3024, 4032))
        assertEquals(4, QrImageReader.sampleSizeFor(12000, 4000))
    }
}
