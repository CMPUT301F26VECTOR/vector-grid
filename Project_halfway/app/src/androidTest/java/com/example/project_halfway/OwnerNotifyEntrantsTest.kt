package com.example.project_halfway

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for writing to a lottery's waitlist (US 02.10.01). Sending is replaced. */
@RunWith(AndroidJUnit4::class)
class OwnerNotifyEntrantsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sent = mutableListOf<String>()

    private fun show(answer: Int?) = composeRule.setContent {
        OwnerNotifyEntrantsScreen(
            onBackClick = {},
            lottery = Lottery("lot1", "camp1", 1L, 2L, listOf("amy", "ben")),
            send = { _, title, message, onDone -> sent.add("$title/$message"); onDone(answer) }
        )
    }

    private fun fill() {
        composeRule.onNodeWithText("Title").performTextInput("Fire ban")
        composeRule.onNodeWithText("Message body").performTextInput("No campfires.")
    }

    private fun statusIs(text: String) = composeRule.onNodeWithTag("notify_status").assertTextEquals(text)

    @Test
    fun aBlankMessageIsNotSent() {
        show(2)
        composeRule.onNodeWithText("Send").performClick()
        statusIs("Please enter a title.")
        composeRule.runOnIdle { assertTrue(sent.isEmpty()) }
    }

    @Test
    fun sendingSaysHowManyGotIt() {
        show(2)
        fill()
        composeRule.onNodeWithText("Send").performClick()
        statusIs("Message sent to 2 entrants.")
        composeRule.runOnIdle { assertEquals(listOf("Fire ban/No campfires."), sent) }
    }

    @Test
    fun aFailureIsNotCalledSent() {
        show(null)
        fill()
        composeRule.onNodeWithText("Send").performClick()
        statusIs("Could not send, please try again.")
    }
}
