package com.example.project_halfway

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for an admin browsing and removing campsites (US 03.01.01, 03.04.01),
 * profiles (US 03.02.01, 03.05.01, 03.07.01) and images (US 03.03.01, 03.06.01).
 * Loading and deleting are replaced, so nothing in Firebase is touched.
 */
@RunWith(AndroidJUnit4::class)
class AdminRemovalTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val deleted = mutableListOf<String>()

    private fun campsite(id: String, name: String) = CampsiteModel(
        campsiteName = name, campgroundName = "Whistlers", location = "Jasper, Alberta",
        longitude = 0.0, latitude = 0.0, occupancy = 6, description = "", imageUrl = "", id = id
    )

    private fun showCampsites(worked: Boolean = true) = composeRule.setContent {
        CampsiteListUI(
            toback = {},
            load = { onResult -> onResult(listOf(campsite("c1", "Site 12"), campsite("c2", "Site 56A"))) },
            delete = { id, onDone -> deleted.add(id); onDone(worked) },
            loadNames = { onResult -> onResult(emptyMap()) }
        )
    }

    private fun entrant(id: String, name: String) =
        EntrantProfile(Name = name, EmailAddress = "$id@example.com", PhoneNumber = "780-555-0142", ProfilePicture = "", uid = id, fcmToken = "")

    private val image1 = ImageAdmin("c1", "file:///not-there-1.jpg", "campsites", "imageUrl", "Campsite: Site 12")
    private val image2 = ImageAdmin("ent_amy", "file:///not-there-2.jpg", "Users", "ProfilePicture", "Profile: Amy")

    private fun showImages(worked: Boolean = true) = composeRule.setContent {
        ImagesListUI(
            toback = {},
            load = { onResult, _ -> onResult(listOf(image1, image2)) },
            delete = { image, onSuccess, onError ->
                deleted.add(image.documentId)
                if (worked) onSuccess() else onError("Image not deleted")
            }
        )
    }

    private fun pressFirst(description: String) =
        composeRule.onAllNodesWithContentDescription(description).onFirst().performClick()

    private fun count(description: String) =
        composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun click(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    // ---------- campsites ----------

    @Test
    fun everyCampsiteIsListed() {
        showCampsites()
        composeRule.onNodeWithText("Site 12").assertIsDisplayed()
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
    }

    @Test
    fun removingACampsite_asksFirst_thenRemovesOnlyThatOne() {
        showCampsites()
        pressFirst("delete Button")
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
        click("admin_delete_confirm")
        composeRule.onNodeWithText("Site 12").assertDoesNotExist()
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(listOf("c1"), deleted) }
    }

    @Test
    fun cancelling_keepsTheCampsite() {
        showCampsites()
        pressFirst("delete Button")
        click("admin_delete_cancel")
        composeRule.onNodeWithText("Site 12").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
    }

    @Test
    fun aCampsiteThatCouldNotBeDeleted_staysListed() {
        showCampsites(worked = false)
        pressFirst("delete Button")
        click("admin_delete_confirm")
        composeRule.onNodeWithText("Site 12").assertIsDisplayed()
    }

    // ---------- profiles ----------

    @Test
    fun removingAnEntrant_asksFirst_thenTheListUpdates() {
        composeRule.setContent {
            var update: (List<EntrantProfile>) -> Unit = {}
            ProfilesListUI(
                toback = {},
                listen = { onList -> update = onList; onList(listOf(entrant("ent_amy", "Amy"), entrant("ent_ben", "Ben"))); {} },
                delete = { id, onDone -> deleted.add(id); update(listOf(entrant("ent_ben", "Ben"))); onDone(true) }
            )
        }
        composeRule.onNodeWithText("Entrant Name: Amy").assertIsDisplayed()
        pressFirst("Delete Button")
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
        click("admin_delete_confirm")
        composeRule.onNodeWithText("Entrant Name: Amy").assertDoesNotExist()
        composeRule.onNodeWithText("Entrant Name: Ben").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(listOf("ent_amy"), deleted) }
    }

    @Test
    fun removingAnOwner_asksFirst_thenTheListUpdates() {
        val olive = Owner("Olive", "olive@example.com", "", "own_olive")
        val raj = Owner("Raj", "raj@example.com", "", "own_raj")
        composeRule.setContent {
            var update: (List<Owner>) -> Unit = {}
            OwnerProfileListUI(
                toback = {},
                listen = { onList -> update = onList; onList(listOf(olive, raj)); {} },
                delete = { id, onDone -> deleted.add(id); update(listOf(raj)); onDone(true) }
            )
        }
        composeRule.onNodeWithText("Email Address: olive@example.com").assertIsDisplayed()
        pressFirst("Delete Button")
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
        click("admin_delete_confirm")
        composeRule.onNodeWithText("Owner's Name: Olive").assertDoesNotExist()
        composeRule.onNodeWithText("Owner's Name: Raj").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(listOf("own_olive"), deleted) }
    }

    @Test
    fun cancelling_keepsTheEntrant() {
        composeRule.setContent {
            ProfilesListUI(
                toback = {},
                listen = { onList -> onList(listOf(entrant("ent_amy", "Amy"))); {} },
                delete = { id, _ -> deleted.add(id) }
            )
        }
        pressFirst("Delete Button")
        click("admin_delete_cancel")
        composeRule.onNodeWithText("Entrant Name: Amy").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
    }

    @Test
    fun leavingTheList_stopsListening() {
        var stopped = false
        val open = mutableStateOf(true)
        composeRule.setContent {
            if (open.value) ProfilesListUI(toback = {}, listen = { _ -> { stopped = true } })
        }
        composeRule.runOnIdle { open.value = false }
        composeRule.runOnIdle { assertTrue(stopped) }
    }

    // ---------- images ----------

    @Test
    fun everyImageIsListed() {
        showImages()
        composeRule.runOnIdle { }
        assertEquals(2, count("Delete Image"))
    }

    @Test
    fun removingAnImage_asksFirst_thenRemovesOnlyThatOne() {
        showImages()
        composeRule.onNodeWithText("Campsite: Site 12").assertIsDisplayed()
        pressFirst("Delete Image")
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
        click("admin_delete_confirm")
        composeRule.runOnIdle { assertEquals(listOf("c1"), deleted) }
        assertEquals(1, count("Delete Image"))
    }

    @Test
    fun anImageThatCouldNotBeDeleted_staysListed() {
        showImages(worked = false)
        pressFirst("Delete Image")
        click("admin_delete_confirm")
        assertEquals(2, count("Delete Image"))
    }

    @Test
    fun cancelling_keepsTheImage() {
        showImages()
        pressFirst("Delete Image")
        click("admin_delete_cancel")
        assertEquals(2, count("Delete Image"))
        composeRule.runOnIdle { assertTrue(deleted.isEmpty()) }
    }

    @Test
    fun noImages_saysSo() {
        composeRule.setContent { ImagesListUI(toback = {}, load = { onResult, _ -> onResult(emptyList()) }) }
        composeRule.onNodeWithText("No Uploaded images found").assertIsDisplayed()
    }
}
