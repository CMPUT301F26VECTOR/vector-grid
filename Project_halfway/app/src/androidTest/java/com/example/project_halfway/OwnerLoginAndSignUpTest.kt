package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for the owner login and sign-up screens (US 02.01.01). Firebase is replaced. */
@RunWith(AndroidJUnit4::class)
class OwnerLoginAndSignUpTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sent = mutableListOf<String>()
    private var opened = 0

    private fun showLogin(answer: String?) = composeRule.setContent {
        LoginScreenUI(onLoginSuccess = { opened++ }, signIn = { email, _, onDone -> sent.add(email); onDone(answer) })
    }

    private fun showSignUp(answer: String? = null, finishes: Boolean = true) = composeRule.setContent {
        SignUpScreen(onSignUpSuccess = { opened++ }, signUp = { first, _, _, _, onDone ->
            sent.add(first)
            if (finishes) onDone(answer)
        })
    }

    private fun type(label: String, text: String) = composeRule.onNodeWithText(label).performScrollTo().performTextInput(text)

    private fun press(text: String) = composeRule.onNodeWithText(text).performScrollTo().performClick()

    private fun fillSignUp() {
        type("First Name", "Olive"); type("Last Name", "Grant"); type("Email", "olive@example.com"); type("Password", "secret1")
    }

    @Test
    fun aBlankLoginIsNotSent() {
        showLogin(null)
        press("SIGN IN ")
        composeRule.onNodeWithText("Please enter your email and password.").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(sent.isEmpty()); assertEquals(0, opened) }
    }

    @Test
    fun aGoodLoginOpensTheOwnerScreens() {
        showLogin(null)
        type("Email", "olive@example.com"); type("Password", "secret1")
        press("SIGN IN ")
        composeRule.runOnIdle { assertEquals(1, opened) }
    }

    @Test
    fun aRefusedLoginSaysWhy() {
        showLogin("This account has no profile. It may have been removed.")
        type("Email", "amy@example.com"); type("Password", "secret1")
        press("SIGN IN ")
        composeRule.onNodeWithText("This account has no profile. It may have been removed.").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(0, opened) }
    }

    @Test
    fun aBlankSignUpIsNotSent() {
        showSignUp()
        press("Create Account")
        composeRule.onNodeWithText("Please enter your first and last name.").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(sent.isEmpty()) }
    }

    @Test
    fun aGoodSignUpOpensTheOwnerScreens() {
        showSignUp()
        fillSignUp()
        press("Create Account")
        composeRule.runOnIdle { assertEquals(listOf("Olive"), sent); assertEquals(1, opened) }
    }

    @Test
    fun whileWaiting_signUpCantBePressedAgain() {
        showSignUp(finishes = false)
        fillSignUp()
        press("Create Account")
        composeRule.onNodeWithText("Create Account").assertIsNotEnabled()
        composeRule.onNodeWithText("Creating your account...").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(1, sent.size); assertEquals(0, opened) }
    }
}
