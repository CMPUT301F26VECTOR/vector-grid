package com.example.project_halfway

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Device tests for importing a picture of a campsite's QR code (US 02.02.01):
 * the same picture the owner's screen draws is saved as a file and read back.
 * Uses only the app's cache folder, no Firestore.
 */
@RunWith(AndroidJUnit4::class)
class QrImageImportTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun withFile(write: (File) -> Unit, check: (Uri) -> Unit) {
        val file = File.createTempFile("qr_test", null, context.cacheDir)
        try {
            write(file)
            check(Uri.fromFile(file))
        } finally {
            file.delete()
        }
    }

    private fun read(picture: Uri): String? = runBlocking { QrImageReader.read(context, picture) }

    private fun codeFor(id: String, size: Int): Bitmap =
        CampsiteQr.toBitmap(CampsiteQr.matrixFor(CampsiteQr.linkFor(id), size))

    @Test
    fun aPngOfTheOwnersCodeIsRead() = withFile(
        write = { f -> f.outputStream().use { codeFor("Xy7Kp2LmQ9", 600).compress(Bitmap.CompressFormat.PNG, 100, it) } },
        check = { assertEquals("Xy7Kp2LmQ9", CampsiteQr.campsiteIdFrom(read(it))) }
    )

    @Test
    fun aLargeJpegIsShrunkAndStillRead() = withFile(
        write = { f -> f.outputStream().use { codeFor("Xy7Kp2LmQ9", 3600).compress(Bitmap.CompressFormat.JPEG, 70, it) } },
        check = { assertEquals("Xy7Kp2LmQ9", CampsiteQr.campsiteIdFrom(read(it))) }
    )

    @Test
    fun aFileThatIsNotAPictureGivesNothing() = withFile(
        write = { it.writeText("not a picture") },
        check = { assertNull(read(it)) }
    )

    @Test
    fun aMissingFileGivesNothing() {
        assertNull(read(Uri.fromFile(File(context.cacheDir, "no_such_picture.png"))))
    }

    @Test
    fun theAppAsksForTheCameraInItsManifest() {
        val asked = context.packageManager
            .getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
        assertEquals(true, android.Manifest.permission.CAMERA in asked)
    }
}
