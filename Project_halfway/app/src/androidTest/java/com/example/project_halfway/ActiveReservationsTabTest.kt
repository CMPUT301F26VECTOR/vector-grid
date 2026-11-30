package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * UI tests for the entrant's reservation list (US 01.06.01, 01.06.02) and cancelling from
 * it (US 01.07.01). Loading and cancelling are replaced, so no Firestore is used.
 */
@RunWith(AndroidJUnit4::class)
class ActiveReservationsTabTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.now()

    private fun reservation(id: String, startIn: Long, endIn: Long, campsite: String = "camp1", status: String = Reservation.STATUS_ACTIVE) =
        Reservation(
            id = id, entrantId = "ent_amy", lotteryId = "lot_$id", campsiteId = campsite,
            startDate = today.plusDays(startIn).toString(), endDate = today.plusDays(endIn).toString(),
            createdAt = 1L, status = status, guests = 3, totalCost = 130.0
        )

    private val names = mapOf("camp1" to "Site 56A", "camp2" to "Lakeside Loop")
    private val cancelled = mutableListOf<Pair<String, String>>()

    private fun show(reservations: List<Reservation>, entrantId: String = "ent_amy", worked: Boolean = true) {
        composeRule.setContent {
            ActiveReservationsTab(
                entrantId = entrantId,
                loadReservations = { _, onResult -> onResult(reservations) },
                loadCampsite = { id, onResult ->
                    onResult(
                        CampsiteModel(
                            campsiteName = names.getValue(id), campgroundName = "Whistlers", location = "Jasper, Alberta",
                            longitude = 0.0, latitude = 0.0, occupancy = 6, description = "", imageUrl = "", id = id
                        )
                    )
                },
                cancel = { id, entrant, onDone -> cancelled.add(id to entrant); onDone(worked) }
            )
        }
    }

    private fun pressCancelOnCard() = composeRule.onNodeWithText("Cancel").performClick()

    private fun confirm() =
        composeRule.onNode(hasText("Cancel reservation") and hasAnyAncestor(isDialog())).performClick()

    @Test
    fun aReservation_showsCampsiteDatesGuestsAndCost() {
        show(listOf(reservation("r1", 5, 7)))
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
        composeRule.onNodeWithText("Start date: ${today.plusDays(5)}").assertIsDisplayed()
        composeRule.onNodeWithText("End date: ${today.plusDays(7)}").assertIsDisplayed()
        composeRule.onNodeWithText("Guests: 3").assertIsDisplayed()
        composeRule.onNodeWithText("Total cost: \$130.00").assertIsDisplayed()
    }

    @Test
    fun pastStaysAreListedApart_andCalledOffOnesAreLeftOut() {
        show(
            listOf(
                reservation("past", -9, -1),
                reservation("cancelled", 2, 4, status = Reservation.STATUS_CANCELLED),
                reservation("rejected", 2, 4, status = Reservation.STATUS_REJECTED)
            )
        )
        composeRule.onNodeWithText("You have no active reservations").assertIsDisplayed()
        composeRule.onNodeWithTag("active_reservation_card").assertDoesNotExist()
        composeRule.onNodeWithTag("past_reservation_card").assertIsDisplayed()
        composeRule.onNodeWithText("Dates: ${today.minusDays(9)} to ${today.minusDays(1)}").assertIsDisplayed()
    }

    @Test
    fun aReservationOpensItsDetails() {
        show(listOf(reservation("r1", 5, 7)))
        composeRule.onNodeWithTag("view_details_button").performClick()
        composeRule.onNodeWithTag("reservation_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Check-in: ${today.plusDays(5)}").assertIsDisplayed()
        composeRule.onNodeWithTag("close_details_button").performClick()
        composeRule.onNodeWithTag("reservation_details_dialog").assertDoesNotExist()
    }

    @Test
    fun aStayEndingToday_isStillActive() {
        show(listOf(reservation("r1", -2, 0)))
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
    }

    @Test
    fun noReservations_saysSo() {
        show(emptyList())
        composeRule.onNodeWithText("You have no active reservations").assertIsDisplayed()
        composeRule.onNodeWithText("You have no past reservations").assertIsDisplayed()
    }

    @Test
    fun signedOut_asksToSignIn() {
        show(emptyList(), entrantId = "")
        composeRule.onNodeWithText("Please sign in first").assertIsDisplayed()
    }

    @Test
    fun keepingAReservation_cancelsNothing() {
        show(listOf(reservation("r1", 5, 7)))
        pressCancelOnCard()
        composeRule.onNodeWithText("Keep reservation").performClick()
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(cancelled.isEmpty()) }
    }

    @Test
    fun cancelling_asksFirst_thenRemovesTheReservation() {
        show(listOf(reservation("r1", 5, 7)))
        pressCancelOnCard()
        composeRule.onNodeWithText("Cancel reservation?").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(cancelled.isEmpty()) }

        confirm()
        composeRule.onNodeWithText("Reservation cancelled successfully.").assertIsDisplayed()
        composeRule.onNodeWithText("Site 56A").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf("r1" to "ent_amy"), cancelled) }
    }

    @Test
    fun aFailedCancel_keepsTheReservationAndSaysSo() {
        show(listOf(reservation("r1", 5, 7)), worked = false)
        pressCancelOnCard()
        confirm()
        composeRule.onNodeWithText("Could not cancel reservation. Try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
    }

    @Test
    fun severalReservations_areAllListed() {
        show(listOf(reservation("r1", 5, 7), reservation("r2", 20, 22, campsite = "camp2")))
        composeRule.onNodeWithText("Site 56A").assertIsDisplayed()
        composeRule.onNodeWithText("Lakeside Loop").performScrollTo().assertIsDisplayed()
    }
}
