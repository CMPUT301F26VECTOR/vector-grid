package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for an admin browsing every profile (US 03.05.01) and opening a
 * campsite's details (US 03.04.01). Loading is replaced.
 */
@RunWith(AndroidJUnit4::class)
class AdminBrowseTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyProfileShowsItsRole_andOpensItsDetails() {
        composeRule.setContent {
            AdminProfilesScreen(toback = {}, listen = { onList ->
                onList(
                    listOf(
                        AdminProfile("u1", "Amy Lee", "amy@example.com", "", "entrant"),
                        AdminProfile("u2", "Olive Grant", "olive@example.com", "", "owner"),
                        AdminProfile("u3", "Ada Admin", "ada@example.com", "", "admin")
                    )
                );
                {}
            })
        }
        composeRule.onNodeWithText("Entrant").assertIsDisplayed()
        composeRule.onNodeWithText("Campsite owner").assertIsDisplayed()
        composeRule.onNodeWithText("Admin").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_profile_u1").performClick()
        composeRule.onNodeWithText("Email: amy@example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Phone: Not set").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithTag("admin_profile_details").assertDoesNotExist()
    }

    @Test
    fun aCampsiteShowsItsOwner_andOpensItsDetails() {
        composeRule.setContent {
            CampsiteListUI(
                toback = {},
                load = { onResult ->
                    onResult(
                        listOf(
                            CampsiteModel(
                                campsiteName = "Site 12", campgroundName = "Whistlers", location = "Jasper, Alberta",
                                longitude = 0.0, latitude = 0.0, occupancy = 6, description = "", imageUrl = "",
                                id = "c1", ownerId = "own_olive"
                            )
                        )
                    )
                },
                delete = { _, _ -> },
                loadNames = { onResult -> onResult(mapOf("own_olive" to "Olive Grant")) }
            )
        }
        composeRule.onNodeWithText("Owner: Olive Grant").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_campsite_c1").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.onNodeWithTag("admin_campsite_c1").assertIsDisplayed()
    }
}
