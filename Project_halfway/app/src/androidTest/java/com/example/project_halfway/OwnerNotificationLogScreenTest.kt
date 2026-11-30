package com.example.project_halfway

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * UI tests for the owner's list of sent notifications (US 02.10.02).
 * Loading is replaced, so nothing here talks to Firestore.
 */
class OwnerNotificationLogScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun day(day: Int): Long =
        LocalDate.of(2026, 11, day).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val sent = EntrantNotification(
        id = "n1",
        entrantId = "",
        campsiteId = "",
        type = EntrantNotification.TYPE_OWNER_MESSAGE,
        message = "Hello: the lake is open",
        sentAt = 1000L,
        senderId = "owner1",
        lotteryId = "lottery-doc-id"
    )

    private val lottery = Lottery(
        id = "lottery-doc-id", campsiteId = "c1", startDate = day(1), endDate = day(21), name = "Summer draw"
    )

    private fun open(
        logs: List<EntrantNotification> = listOf(sent),
        error: String? = null,
        lotteries: Map<String, Lottery?> = mapOf("lottery-doc-id" to lottery)
    ) {
        composeTestRule.setContent {
            OwnerNotificationLogScreen(
                onBack = {},
                ownerId = "owner1",
                loadLogs = { id, onResult, onError ->
                    assertEquals("owner1", id)
                    if (error == null) onResult(logs) else onError(error)
                },
                loadNames = { it(mapOf("c1" to "Lake Site")) },
                loadLotteries = { _, onResult -> onResult(lotteries) }
            )
        }
    }

    /** The row says what was sent, when, and to which lottery, without its Firestore id. */
    @Test
    fun rowNamesTheLottery() {
        open()
        composeTestRule.onNodeWithText("Hello: the lake is open").assertIsDisplayed()
        composeTestRule.onNodeWithText(sent.sentAtText()).assertIsDisplayed()
        composeTestRule.onNodeWithText("To: Lake Site, Summer draw (registration Nov 1 to Nov 21, 2026)").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("lottery-doc-id", substring = true).assertCountEquals(0)
    }

    /** A message to a lottery that was deleted is still listed. */
    @Test
    fun deletedLotteryIsStillListed() {
        open(lotteries = mapOf("lottery-doc-id" to null))
        composeTestRule.onNodeWithText("Hello: the lake is open").assertIsDisplayed()
        composeTestRule.onNodeWithText("To: a lottery that no longer exists").assertIsDisplayed()
    }

    /** With nothing sent, the screen says so. */
    @Test
    fun nothingSentYet() {
        open(logs = emptyList())
        composeTestRule.onNodeWithText("Nothing has been sent yet").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("log_row").assertCountEquals(0)
    }

    /** A failed load shows the error, not the empty message. */
    @Test
    fun failedLoadShowsTheError() {
        open(error = "Could not load owner messages")
        composeTestRule.onNodeWithText("Could not load owner messages").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Nothing has been sent yet").assertCountEquals(0)
    }
}
