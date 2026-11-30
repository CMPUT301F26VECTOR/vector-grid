package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the welcome screen's three choices (US 01.09.01, 02.01.01, 03.11.01)
 * and the app policy screen (US 01.11.01). No Firebase is used.
 */
@RunWith(AndroidJUnit4::class)
class WelcomeAndPolicyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val pressed = mutableListOf<String>()

    @Test
    fun eachWelcomeButtonOpensItsOwnRole() {
        composeRule.setContent {
            WelcomeScreen(
                onEntrantClick = { pressed.add("entrant") },
                onOwnerClick = { pressed.add("owner") },
                onAdminClick = { pressed.add("admin") }
            )
        }
        composeRule.onNodeWithText("Entrant").performClick()
        composeRule.onNodeWithText("Campsite Owner").performClick()
        composeRule.onNodeWithText("Admin").performClick()
        composeRule.runOnIdle { assertEquals(listOf("entrant", "owner", "admin"), pressed) }
    }

    @Test
    fun thePolicyIsShown_andBothBackButtonsLeaveIt() {
        composeRule.setContent { AppPolicyAndGuidelines(onBack = { pressed.add("back") }) }
        composeRule.onNodeWithText("2. Lottery Policy and Guidelines").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.onNodeWithText("Go back").performClick()
        composeRule.runOnIdle { assertEquals(2, pressed.size) }
    }
}
