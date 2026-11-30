package com.example.project_halfway

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for the messages about a reservation (US 01.14.01). Loading and sending are replaced. */
@RunWith(AndroidJUnit4::class)
class MessagingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val thread = mutableListOf<Message>()

    private fun show(onBack: () -> Unit = {}, loads: Boolean = true) = composeRule.setContent {
        MessagingScreen(
            reservationId = "res1", isOwner = true, onBackClick = onBack,
            load = { _, onResult -> onResult(if (loads) thread.toList() else null) },
            send = { message, onDone -> thread.add(message); onDone(true) }
        )
    }

    @Test
    fun theFirstMessageCanBeWritten_andThenShows() {
        show()
        composeRule.onNodeWithTag("messages_status").assertTextEquals("No messages yet.")
        composeRule.onNodeWithTag("message_text").performTextInput("The gate code is 4821")
        composeRule.onNodeWithTag("message_send").performClick()
        composeRule.onNodeWithText("The gate code is 4821").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_status").assertDoesNotExist()
    }

    @Test
    fun itSaysWhoWroteEachMessage() {
        thread.add(Message("m1", "res1", "ent_amy", "When can we arrive?", 1L))
        show()
        composeRule.onNodeWithText("campsite booker said:", substring = true).assertIsDisplayed()
    }

    @Test
    fun aFailedLoadSaysSo() {
        show(loads = false)
        composeRule.onNodeWithTag("messages_status").assertTextEquals("Could not load the messages.")
    }

    @Test
    fun theBackArrowLeaves() {
        var left = false
        show(onBack = { left = true })
        composeRule.onNodeWithTag("messages_back").performClick()
        composeRule.runOnIdle { assertTrue(left) }
    }

    // Reservation cards are in lists that scroll, so they give no height limit
    private fun showInsideACard(content: @Composable (@Composable () -> Unit) -> Unit) {
        thread.add(Message("m1", "res1", "ent_amy", "When can we arrive?", 1L))
        composeRule.setContent {
            content {
                MessagingScreen(
                    reservationId = "res1", isOwner = true,
                    load = { _, onResult -> onResult(thread.toList()) }, send = { _, onDone -> onDone(true) }
                )
            }
        }
        composeRule.onNodeWithText("When can we arrive?").assertIsDisplayed()
    }

    @Test
    fun pastMessagesShow_insideAScrollingColumn() =
        showInsideACard { screen -> Column(Modifier.verticalScroll(rememberScrollState())) { screen() } }

    @Test
    fun pastMessagesShow_insideALazyListCard() =
        showInsideACard { screen -> LazyColumn { item { Card { screen() } } } }

    @Test
    fun aLongThreadOpensOnTheNewestMessage() {
        for (i in 1..40) thread.add(Message("m$i", "res1", "ent_amy", "Message number $i", i.toLong()))
        show()
        composeRule.onNodeWithText("Message number 40").assertIsDisplayed()
    }

    @Test
    fun anActiveReservationCardOpensItsMessages() {
        composeRule.setContent {
            ActiveReservationCard(
                reservation = Reservation("res1", "ent_amy", "lot1", "camp1", "2099-05-01", "2099-05-03", 1L),
                campsiteName = "Site 56A", onCancel = {}
            )
        }
        composeRule.onNodeWithTag("message_owner").performClick()
        composeRule.onNodeWithTag("messages_back").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_back").performClick()
        composeRule.onNodeWithTag("messages_back").assertDoesNotExist()
    }

    @Test
    fun anOwnersReservationCardOpensItsMessages() {
        composeRule.setContent {
            OwnerReservationsList(
                rows = listOf(
                    OwnerReservationRow(
                        Reservation("res1", "ent_amy", "lot1", "camp1", "2099-05-01", "2099-05-03", 1L), "Amy Lee", "Site 56A"
                    )
                )
            )
        }
        composeRule.onNodeWithTag("message_entrant").performClick()
        composeRule.onNodeWithText("Message campsite booker").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_back").performClick()
        composeRule.onNodeWithTag("messages_back").assertDoesNotExist()
    }
}
