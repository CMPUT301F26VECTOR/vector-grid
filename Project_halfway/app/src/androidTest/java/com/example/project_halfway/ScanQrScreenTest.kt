package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for ScanQrScreen (US 02.02.01, US 01.12.01): asking for the camera,
 * scanning, importing an image and the error messages. The camera, the photo
 * picker and the campsite lookup are all replaced, so no Firestore is used.
 */
@RunWith(AndroidJUnit4::class)
class ScanQrScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var opened: String? = null
    private var asked = false
    private var scanned = false
    private var lookedUp = false

    private fun show(
        cameraAllowed: Boolean = true,
        allowWhenAsked: Boolean = true,
        scan: ScanResult = ScanResult.Cancelled,
        import: ScanResult = ScanResult.Cancelled,
        exists: Boolean? = true
    ) {
        composeRule.setContent {
            ScanQrScreen(
                onBackClick = {},
                onCampsiteFound = { opened = it },
                findCampsite = { _, onResult -> lookedUp = true; onResult(exists) },
                cameraAllowed = { cameraAllowed },
                askForCamera = { answer -> asked = true; answer(allowWhenAsked) },
                startScan = { _, onResult -> scanned = true; onResult(scan) },
                importImage = { onResult -> onResult(import) }
            )
        }
    }

    private fun click(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    private fun assertMessage(text: String) =
        composeRule.onNodeWithTag("scan_message").assertTextEquals(text)

    private val code = ScanResult.Read(CampsiteQr.linkFor("Xy7Kp2LmQ9"))

    @Test
    fun bothWaysToScanAreShown() {
        show()
        composeRule.onNodeWithTag("scan_camera_button").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_import_button").assertIsDisplayed()
    }

    @Test
    fun scanningAsksForTheCameraFirst_thenOpensTheCampsite() {
        show(cameraAllowed = false, allowWhenAsked = true, scan = code)
        click("scan_camera_button")
        composeRule.runOnIdle {
            assertTrue(asked)
            assertEquals("Xy7Kp2LmQ9", opened)
        }
    }

    @Test
    fun withPermissionAlready_itScansWithoutAsking() {
        show(scan = code)
        click("scan_camera_button")
        composeRule.runOnIdle {
            assertFalse(asked)
            assertEquals("Xy7Kp2LmQ9", opened)
        }
    }

    @Test
    fun refusingTheCamera_explainsAndDoesNotScan() {
        show(cameraAllowed = false, allowWhenAsked = false, scan = code)
        click("scan_camera_button")
        assertMessage(CAMERA_REFUSED)
        composeRule.runOnIdle { assertFalse(scanned) }
    }

    @Test
    fun importingStillWorksAfterRefusingTheCamera() {
        show(cameraAllowed = false, allowWhenAsked = false, import = code)
        click("scan_camera_button")
        click("scan_import_button")
        composeRule.runOnIdle { assertEquals("Xy7Kp2LmQ9", opened) }
    }

    @Test
    fun importingNeverAsksForTheCamera() {
        show(cameraAllowed = false, import = code)
        click("scan_import_button")
        composeRule.runOnIdle {
            assertFalse(asked)
            assertEquals("Xy7Kp2LmQ9", opened)
        }
    }

    @Test
    fun anImageWithoutACode_showsAnError() {
        show(import = ScanResult.Failed(NO_CODE_IN_IMAGE))
        click("scan_import_button")
        assertMessage(NO_CODE_IN_IMAGE)
    }

    @Test
    fun anotherKindOfCode_showsAnErrorWithoutLookingItUp() {
        show(scan = ScanResult.Read("https://www.ualberta.ca/events"))
        click("scan_camera_button")
        assertMessage(NOT_A_CAMPSITE_CODE)
        composeRule.runOnIdle { assertFalse(lookedUp) }
    }

    @Test
    fun aRemovedCampsite_showsAnError() {
        show(scan = code, exists = false)
        click("scan_camera_button")
        assertMessage(CAMPSITE_NOT_FOUND)
        composeRule.runOnIdle { assertNull(opened) }
    }

    @Test
    fun noConnection_showsAnError() {
        show(scan = code, exists = null)
        click("scan_camera_button")
        assertMessage(COULD_NOT_CHECK)
    }

    @Test
    fun cancellingTheScan_showsNothingAndCanBeTriedAgain() {
        show(scan = ScanResult.Cancelled)
        click("scan_camera_button")
        composeRule.onNodeWithTag("scan_message").assertDoesNotExist()
        click("scan_camera_button")
        composeRule.runOnIdle { assertNull(opened) }
    }
}
