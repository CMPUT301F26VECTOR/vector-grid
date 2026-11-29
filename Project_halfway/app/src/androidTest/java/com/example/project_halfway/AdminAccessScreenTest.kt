package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
 * in, and the admin home opens the entrant and owner screens. Signing in is
 * replaced, so no Firebase is used.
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
}
