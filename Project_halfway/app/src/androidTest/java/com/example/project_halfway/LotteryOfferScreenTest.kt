package com.example.project_halfway

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for opening a win's offer from its notification (US 01.03.01). */
@RunWith(AndroidJUnit4::class)
class LotteryOfferScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun note(type: String) = EntrantNotification(
        id = "n1", entrantId = "ent_amy", campsiteId = "camp1", type = type, message = "", sentAt = 1L, lotteryId = "lot1"
    )

    private fun opened(type: String) = PhoneNotifier.intentFor(context, note(type))

    /** A win's pop-up opens My Entries on the Lottery tab, with that lottery. */
    @Test
    fun aWinsPopUpOpensItsOffer() {
        val intent = opened(EntrantNotification.TYPE_WON)
        assertEquals(MyEntriesActivity::class.java.name, intent.component?.className)
        assertEquals(MyEntriesActivity.LOTTERY_TAB, intent.getIntExtra("tab", -1))
        assertEquals("lot1", intent.getStringExtra("lotteryId"))
    }

    /** Every other pop-up opens the Notifications screen. */
    @Test
    fun otherPopUpsOpenNotifications() {
        for (type in listOf(
            EntrantNotification.TYPE_NOT_SELECTED, EntrantNotification.TYPE_RESERVED,
            EntrantNotification.TYPE_CANCELLED, EntrantNotification.TYPE_OWNER_MESSAGE
        )) {
            assertEquals(NotificationsActivity::class.java.name, opened(type).component?.className)
        }
    }

    /** The Lottery tab opens first, for the lottery that was won. */
    @Test
    fun theLotteryTabOpensFirst() {
        composeRule.setContent {
            MyEntriesScreen(
                onBackClick = {}, startTab = MyEntriesActivity.LOTTERY_TAB, offerLotteryId = "lot1",
                lotteryTab = { Text("Offer for $it") }
            )
        }
        composeRule.onNodeWithText("Offer for lot1").assertIsDisplayed()
    }

    /** A win's card can be tapped. */
    @Test
    fun aWinsCardOpensItsOffer() {
        var tapped = false
        composeRule.setContent { NotificationCard("You won the lottery!", "Site 56A", "Reserve", "", onClick = { tapped = true }) }
        composeRule.onNodeWithText("Tap to see your offer.").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_card").assertHasClickAction().performClick()
        composeRule.runOnIdle { assertTrue(tapped) }
    }

    /** A card with nothing to open can't be tapped. */
    @Test
    fun otherCardsCannotBeTapped() {
        composeRule.setContent { NotificationCard("Lottery result", "Site 56A", "Not selected", "") }
        composeRule.onNodeWithTag("notification_card").assertHasNoClickAction()
    }
}
