package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for loading the owner's campsites (US 02.03.01) and saving one only once (US 02.01.01). */
@RunWith(AndroidJUnit4::class)
class OwnerCampsitesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aFailedLoadIsNotCalledEmpty() {
        composeRule.setContent { RegisteredCampsitesScreen(ownerId = "own1", loadCampsites = { _, onFailure, _ -> onFailure() }) }
        composeRule.onNodeWithTag("campsites_status")
            .assertTextEquals("Could not load your campsites. Check your connection and try again.")
        composeRule.onNodeWithTag("empty_message").assertDoesNotExist()
    }

    @Test
    fun noCampsites_saysSo() {
        composeRule.setContent { RegisteredCampsitesScreen(ownerId = "own1", loadCampsites = { _, _, onResult -> onResult(emptyList()) }) }
        composeRule.onNodeWithTag("empty_message").assertIsDisplayed()
    }

    private fun register(worked: Boolean, saved: MutableList<CampsiteModel>) {
        composeRule.setContent {
            RegisterCampsiteScreen(ownerId = "own1", save = { campsite, onDone -> saved.add(campsite); onDone(worked) })
        }
        composeRule.onNodeWithTag("name_field").performScrollTo().performTextInput("Site 56A")
        composeRule.onNodeWithTag("location_field").performScrollTo().performTextInput("Jasper, Alberta")
        composeRule.onNodeWithTag("occupancy_field").performScrollTo().performTextInput("6")
        composeRule.onNodeWithTag("save_button").performClick()
    }

    @Test
    fun aNewCampsiteIsSavedOnce() {
        val saved = mutableListOf<CampsiteModel>()
        register(worked = true, saved = saved)
        composeRule.onNodeWithTag("message_text").assertTextEquals("Listing created")
        composeRule.onNodeWithTag("save_button").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(1, saved.size) }
    }

    @Test
    fun aFailedSaveCanBeTriedAgain() {
        val saved = mutableListOf<CampsiteModel>()
        register(worked = false, saved = saved)
        composeRule.onNodeWithTag("message_text").assertTextEquals("Could not save, please try again.")
        composeRule.onNodeWithTag("save_button").assertIsEnabled()
    }
}
