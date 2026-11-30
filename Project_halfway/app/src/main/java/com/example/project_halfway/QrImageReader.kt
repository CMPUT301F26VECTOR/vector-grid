package com.example.project_halfway

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Finds the QR code in a picture, so an entrant can import a screenshot or
 * photo of a campsite's code instead of using the camera (US 02.02.01).
 *
 * Uses the ZXing core library (Apache 2.0, https://github.com/zxing/zxing),
 * the same one CampsiteQrScreen draws the codes with.
 *
 * Outstanding issues: a picture with several QR codes gives only one of them.
 */
object QrImageReader {

    /** Pictures are shrunk so neither side is much longer than this, to save memory. */
    private const val MAX_SIDE = 1600

    /**
     * Opens a picture the entrant picked and reads its QR code, off the main thread.
     *
     * @param context used to open the picture
     * @param picture the picked picture
     * @return the text in the code, or null if the picture has none or can't be opened
     */
    suspend fun read(context: Context, picture: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = load(context, picture) ?: return@withContext null
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            readPixels(pixels, bitmap.width, bitmap.height)
        } catch (e: java.io.IOException) {
            println("Could not open the picture: ${e.message}")
            null
        } catch (e: SecurityException) {
            println("Not allowed to open the picture: ${e.message}")
            null
        }
    }

    /**
     * Reads a QR code from a picture's pixels. Light codes on a dark
     * background are tried too. It has no Android code, so it is unit tested.
     *
     * @param pixels the colours, row by row, as 0xAARRGGBB
     * @param width pixels in one row
     * @param height number of rows
     * @return the text in the code, or null if there is no readable code
     */
    fun readPixels(pixels: IntArray, width: Int, height: Int): String? {
        val source = RGBLuminanceSource(width, height, pixels)
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true
        )

        for (attempt in listOf(source, source.invert())) {
            try {
                return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(attempt)), hints).text
            } catch (e: ReaderException) {
                // No readable code this way, so try the next one
            }
        }
        return null
    }

    /**
     * How much to shrink a picture, as a power of two.
     *
     * @param width the picture's width
     * @param height the picture's height
     * @return 1 for no change, 2 for half size, and so on
     */
    fun sampleSizeFor(width: Int, height: Int): Int {
        var size = 1
        while (maxOf(width, height) / (size * 2) >= MAX_SIDE) size *= 2
        return size
    }

    // Reads the picture's size first, then loads it shrunk
    private fun load(context: Context, picture: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(picture)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
        }
        return context.contentResolver.openInputStream(picture)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
