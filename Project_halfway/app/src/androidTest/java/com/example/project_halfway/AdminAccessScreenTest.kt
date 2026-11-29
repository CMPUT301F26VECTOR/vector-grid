package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for admins using the app (US 03.11.01): the login only lets admins
 * in, the admin home opens the entrant and owner screens, and the admin screens
 * have back buttons and ask before deleting. Also checks that opening the owner
 * screens draws due lotteries (US 02.05.01). Nothing here uses Firebase.
 */
@RunWith(AndroidJUnit4::class)
class AdminAccessScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var loggedIn = false

    private fun logIn(answer: String?, email: String = "jordan.lee@example.com", password: String = "camp-pass-1") {
        composeRule.setContent {
            AdminLoginScreenUI(
                onLoginSuccess = { loggedIn = true },
                signIn = { _, _, onDone -> onDone(answer) }
            )
        }
        if (email.isNotEmpty()) composeRule.onNodeWithText("Email").performTextInput(email)
        if (password.isNotEmpty()) composeRule.onNodeWithText("Password").performTextInput(password)
        composeRule.onNodeWithText("SIGN IN ").performClick()
    }

    @Test
    fun anAdminGetsIn() {
        logIn(answer = null)
        composeRule.runOnIdle { assertTrue(loggedIn) }
    }

    @Test
    fun anAccountThatIsNotAnAdminIsRefused() {
        logIn(answer = AdminAccess.messageFor(AdminCheck.NOT_ADMIN))
        composeRule.onNodeWithText("This account is not an admin.").assertIsDisplayed()
        composeRule.runOnIdle { assertFalse(loggedIn) }
    }

    @Test
    fun anEmptyFormIsRefused() {
        logIn(answer = null, email = "", password = "")
        composeRule.onNodeWithText("Please enter your email and password.").assertIsDisplayed()
        composeRule.runOnIdle { assertFalse(loggedIn) }
    }

    @Test
    fun theAdminHomeOpensTheEntrantAndOwnerScreens() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            AdminHomeScreen(onUseAsEntrant = { opened.add("entrant") }, onUseAsOwner = { opened.add("owner") })
        }
        composeRule.onNodeWithTag("admin_use_as_entrant").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_use_as_owner").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf("entrant", "owner"), opened) }
    }

    @Test
    fun anAdminUsingTheOwnerScreensGoesBackToAdmin() {
        var back = false
        composeRule.setContent { OwnerScreens(ownerId = "admin1", onSignOut = { back = true }, adminActing = true) }
        composeRule.onNodeWithText("BACK TO ADMIN").performClick()
        composeRule.runOnIdle { assertTrue(back) }
    }

    @Test
    fun anOwnerDoesNotSeeTheAdminButton() {
        composeRule.setContent { OwnerScreens(ownerId = "owner1", onSignOut = {}) }
        composeRule.onNodeWithText("SIGN OUT").assertIsDisplayed()
        composeRule.onNodeWithText("BACK TO ADMIN").assertDoesNotExist()
    }

    @Test
    fun openingTheOwnerScreensDrawsDueLotteriesOnce() {
        val asked = mutableListOf<String>()
        composeRule.setContent { OwnerScreens(ownerId = "owner1", onSignOut = {}, drawDueLotteries = { asked.add(it) }) }
        composeRule.onNodeWithText("Register a Campsite").performClick()
        composeRule.onNodeWithTag("owner_back_button").performClick()
        composeRule.runOnIdle { assertEquals(listOf("owner1"), asked) }
    }

    @Test
    fun theLoginHasABackArrow() {
        var back = false
        composeRule.setContent { AdminLoginScreenUI(onBackClick = { back = true }, signIn = { _, _, _ -> }) }
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.runOnIdle { assertTrue(back) }
    }

    @Test
    fun anAdminScreenGoesBackWithTheArrowAndTheButton() {
        var back = 0
        composeRule.setContent { AdminScreen(title = "Reviews", toback = { back++ }) { AdminMessage("No reviews yet") } }
        composeRule.onNodeWithText("No reviews yet").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.onNodeWithText("Go Back").performClick()
        composeRule.runOnIdle { assertEquals(2, back) }
    }

    @Test
    fun deletingAnEntrantAsksFirst() {
        var deleted = 0
        composeRule.setContent {
            EntrantCardui(EntrantProfile("Priya Shah", "priya@example.com", "780-555-0142", "", "e1", "")) { deleted++ }
        }
        composeRule.onNodeWithContentDescription("Delete Button").performClick()
        composeRule.onNodeWithTag("admin_delete_cancel").performClick()
        composeRule.runOnIdle { assertEquals(0, deleted) }
        composeRule.onNodeWithContentDescription("Delete Button").performClick()
        composeRule.onNodeWithTag("admin_delete_confirm").performClick()
        composeRule.runOnIdle { assertEquals(1, deleted) }
    }

    @Test
    fun deletingAnOwnerAsksFirst() {
        var deleted = 0
        composeRule.setContent { OwnerCardUIlIST(Owner("Sam Lee", "sam@example.com", "", "o1")) { deleted++ } }
        composeRule.onNodeWithContentDescription("Delete Button").performClick()
        composeRule.onNodeWithTag("admin_delete_confirm").performClick()
        composeRule.runOnIdle { assertEquals(1, deleted) }
    }

    @Test
    fun deletingACampsiteAsksFirst() {
        var deleted = 0
        composeRule.setContent {
            CampsiteCardUI(
                CampsiteModel("Site 56A", "Elk Island", "Edmonton, AB", 0.0, 0.0, 4, 0.0, "Shady", "")
            ) { deleted++ }
        }
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("delete Button").performClick()
        composeRule.onNodeWithTag("admin_delete_confirm").performClick()
        composeRule.runOnIdle { assertEquals(1, deleted) }
    }
}
