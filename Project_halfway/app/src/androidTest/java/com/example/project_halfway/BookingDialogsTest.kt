package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for reviewing a booking (US 01.04.02), its confirmation (US 01.05.01)
 * and declining an offer (US 01.04.03). They use fake data, so no Firestore is used.
 */
@RunWith(AndroidJUnit4::class)
class BookingDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val campsite = CampsiteModel(
        campsiteName = "Site 56A", campgroundName = "Whistlers", location = "Jasper, Alberta",
        longitude = 0.0, latitude = 0.0, occupancy = 6, description = "", imageUrl = "", pricePerNight = 65.0
    )
    private val reservation = Reservation(
        id = "r1", entrantId = "ent_amy", lotteryId = "lot1", campsiteId = "camp1",
        startDate = "2027-05-01", endDate = "2027-05-02", createdAt = 1L, guests = 3, totalCost = 136.5
    )
    private val pressed = mutableListOf<String>()

    private fun showBooking(saving: Boolean = false, error: String = "") = composeRule.setContent {
        BookCampsiteDialog(
            campsite = campsite, reservation = reservation, nights = 2L, subtotal = 130.0, gst = 6.5,
            saving = saving, error = error, onBook = { pressed.add("book") }, onBack = { pressed.add("back") }
        )
    }

    private fun pressedAre(vararg names: String) = composeRule.runOnIdle { assertEquals(names.toList(), pressed) }

    @Test
    fun theBookingShowsItsDetailsBeforeItIsMade() {
        showBooking()
        for (text in listOf("Site 56A", "Jasper, Alberta", "Guests: 3", "From: 2027-05-01", "To: 2027-05-02")) {
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        pressedAre()
    }

    @Test
    fun bookNow_booksOnce() {
        showBooking()
        composeRule.onNodeWithText("Book now").performClick()
        pressedAre("book")
    }

    @Test
    fun back_booksNothing() {
        showBooking()
        composeRule.onNodeWithText("Back").performClick()
        pressedAre("back")
    }

    @Test
    fun whileSaving_theButtonsAreOff() {
        showBooking(saving = true)
        composeRule.onNodeWithText("Booking...").assertIsNotEnabled()
        composeRule.onNodeWithText("Back").assertIsNotEnabled()
    }

    @Test
    fun anErrorIsShown() {
        showBooking(error = "Could not reserve, try again.")
        composeRule.onNodeWithText("Could not reserve, try again.").assertIsDisplayed()
    }

    @Test
    fun theConfirmationShowsTheReservation() {
        var closed = false
        composeRule.setContent { ReservationConfirmationDialog(reservation, "Site 56A") { closed = true } }
        for (text in listOf("Reservation confirmed!", "Campsite: Site 56A", "Number of guests: 3", "Total cost: \$136.50")) {
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        composeRule.onNodeWithText("OK").performClick()
        composeRule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun decliningAnOffer_canBeConfirmedOrKept() {
        composeRule.setContent {
            DeclineOfferConfirmationDialog(false, onDismiss = { pressed.add("keep") }, onConfirm = { pressed.add("decline") })
        }
        composeRule.onNodeWithTag("keep_offer").performClick()
        composeRule.onNodeWithTag("confirm_decline").performClick()
        pressedAre("keep", "decline")
    }

    @Test
    fun whileDeclining_theButtonsAreOff() {
        composeRule.setContent { DeclineOfferConfirmationDialog(true, onDismiss = {}, onConfirm = {}) }
        composeRule.onNodeWithTag("keep_offer").assertIsNotEnabled()
        composeRule.onNodeWithTag("confirm_decline").assertIsNotEnabled()
    }
}
