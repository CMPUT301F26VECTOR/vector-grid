package com.example.project_halfway

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

/**
 * Lets an entrant open a campsite from its QR code (US 02.02.01, US 01.12.01),
 * either with the camera or by importing a picture of the code.
 *
 * Scan with camera asks Android for the camera permission first, then opens
 * the Google code scanner (com.google.android.gms:play-services-code-scanner,
 * https://developers.google.com/ml-kit/vision/barcode-scanning/code-scanner).
 * Import image opens Android's photo picker, which needs no permission, and
 * reads the picture with QrImageReader.
 *
 * Outstanding issues: the camera needs Google Play services, and the first
 * scan can be slow while the scanner downloads.
 *
 * @param onBackClick called when the back arrow is pressed
 * @param onCampsiteFound called with the campsite's id once it is known to exist
 * @param findCampsite says whether a campsite id exists; Firestore by default.
 * It gives true, false, or null if it couldn't be checked
 * @param cameraAllowed says whether the app already has the camera permission
 * @param askForCamera asks for the permission; Android's dialog when null
 * @param startScan opens the camera scanner; the Google code scanner by default
 * @param importImage picks a picture and gives its QR text; the photo picker when null
 */
@Composable
fun ScanQrScreen(
    onBackClick: () -> Unit,
    onCampsiteFound: (String) -> Unit,
    findCampsite: (String, (Boolean?) -> Unit) -> Unit = ::campsiteExists,
    cameraAllowed: (Context) -> Boolean = ::hasCameraPermission,
    askForCamera: (((Boolean) -> Unit) -> Unit)? = null,
    startScan: (Context, (ScanResult) -> Unit) -> Unit = ::scanWithCamera,
    importImage: (((ScanResult) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // Turns what was read into an open campsite or an error
    fun handle(result: ScanResult) {
        busy = false
        when (result) {
            is ScanResult.Cancelled -> message = ""
            is ScanResult.Failed -> message = result.message
            is ScanResult.Read -> {
                val id = CampsiteQr.campsiteIdFrom(result.text)
                if (id == null) {
                    message = NOT_A_CAMPSITE_CODE
                } else {
                    busy = true
                    message = "Opening campsite..."
                    findCampsite(id) { exists ->
                        busy = false
                        when (exists) {
                            true -> { message = ""; onCampsiteFound(id) }
                            false -> message = CAMPSITE_NOT_FOUND
                            null -> message = COULD_NOT_CHECK
                        }
                    }
                }
            }
        }
    }

    fun scan() {
        message = ""
        showSettings = false
        busy = true
        startScan(context) { handle(it) }
    }

    fun permissionAnswer(allowed: Boolean) {
        if (allowed) {
            scan()
        } else {
            message = CAMERA_REFUSED
            // Android won't show its dialog again after "don't allow" twice
            val activity = context as? Activity
            showSettings = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }

    val permissionDialog = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionAnswer(it)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picture ->
        if (picture == null) {
            handle(ScanResult.Cancelled)
        } else {
            message = "Reading image..."
            scope.launch {
                val text = QrImageReader.read(context, picture)
                handle(if (text == null) ScanResult.Failed(NO_CODE_IN_IMAGE) else ScanResult.Read(text))
            }
        }
    }

    LightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        GreenScreenHeader(title = "Scan QR Code", onBackClick = onBackClick)
        Spacer(Modifier.height(HeaderGap))

        WhitePanel(scrollable = true) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = AppGreen, modifier = Modifier.size(72.dp))
                PanelGap()
                Text(
                    "Scan the QR code on a campsite's poster, or import a picture of it, to see the campsite's details.",
                    color = Color(0xFF5F6368),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                Button(
                    enabled = !busy,
                    onClick = {
                        if (cameraAllowed(context)) {
                            scan()
                        } else {
                            val ask = askForCamera
                            if (ask != null) ask { permissionAnswer(it) }
                            else permissionDialog.launch(Manifest.permission.CAMERA)
                        }
                    },
                    colors = greenButtonColors(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scan_camera_button")
                ) {
                    Text("Scan with camera")
                }
                PanelGap()
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        showSettings = false
                        busy = true
                        message = ""
                        val import = importImage
                        if (import != null) {
                            import { handle(it) }
                        } else {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    colors = greenOutlinedButtonColors(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scan_import_button")
                ) {
                    Text("Import image")
                }

                if (message.isNotEmpty()) {
                    PanelGap()
                    Text(message, textAlign = TextAlign.Center, modifier = Modifier.testTag("scan_message"))
                }
                if (showSettings) {
                    TextButton(
                        onClick = { context.startActivity(appSettingsIntent(context)) },
                        modifier = Modifier.testTag("scan_settings_button")
                    ) {
                        Text("Open settings", color = AppGreen)
                    }
                }
            }
        }
    }
}

/** What came back from the camera or the imported picture. */
sealed interface ScanResult {
    /** A QR code was read. @property text what it says */
    data class Read(val text: String?) : ScanResult

    /** The entrant closed the scanner or the photo picker. */
    data object Cancelled : ScanResult

    /** Nothing was read. @property message what to tell the entrant */
    data class Failed(val message: String) : ScanResult
}

/** Shown for a QR code that isn't one of the app's. */
const val NOT_A_CAMPSITE_CODE = "This QR code is not a campsite code."

/** Shown when the code's campsite isn't in the app any more. */
const val CAMPSITE_NOT_FOUND = "This campsite could not be found. It may have been removed."

/** Shown when the campsite can't be looked up, for example with no internet. */
const val COULD_NOT_CHECK = "Could not open the campsite. Check your connection and try again."

/** Shown when the imported picture has no readable QR code. */
const val NO_CODE_IN_IMAGE = "No QR code was found in this image."

/** Shown when the entrant doesn't allow the camera. */
const val CAMERA_REFUSED = "Camera access is needed to scan. You can import an image instead."

/**
 * Says whether the app may use the camera.
 *
 * @param context the screen that wants to scan
 * @return true if the entrant has allowed it
 */
fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/**
 * Opens the Google code scanner and gives back what it read.
 *
 * @param context the screen that starts the scan
 * @param onResult gets the code's text, a cancel, or an error message
 */
fun scanWithCamera(context: Context, onResult: (ScanResult) -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()

    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { code -> onResult(ScanResult.Read(code.rawValue)) }
        .addOnCanceledListener { onResult(ScanResult.Cancelled) }
        .addOnFailureListener { onResult(ScanResult.Failed("Could not scan: ${it.message}")) }
}

/**
 * Checks in Firestore that a campsite exists, signed in as the entrant.
 *
 * @param id the campsite id from the QR code
 * @param onResult gets true or false, or null if it couldn't be checked
 */
fun campsiteExists(id: String, onResult: (Boolean?) -> Unit) {
    FirebaseSecurity.db.collection("campsites").document(id).get()
        .addOnSuccessListener { onResult(it.exists()) }
        .addOnFailureListener {
            println("Looking up campsite $id failed: ${it.message}")
            onResult(null)
        }
}

// Opens this app's page in Android's settings, where the camera can be allowed
private fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
