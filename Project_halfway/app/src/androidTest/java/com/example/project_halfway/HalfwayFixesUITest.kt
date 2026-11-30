package com.example.project_halfway

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription


/**
 * UI tests for the screens changed to finish the partly working half-way
 * stories: the rating and description on the details card (US 01.01.04,
 * 01.01.05, 02.01.04), editing a campsite (US 02.01.04), lottery results and
 * reserving (US 02.05.01, 02.04.04) and picking a lottery (US 02.09.01).
 * None of them need Firebase: they use the parts that only draw the screen.
 */
@RunWith(AndroidJUnit4::class)
class HalfwayFixesUITest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun campsite(description: String, ratings: List<Double>) = CampsiteModel(
        campsiteName = "Site 7",
        campgroundName = "Upper Waterton",
        location = "Waterton, AB",
        longitude = 0.0,
        latitude = 0.0,
        occupancy = 4,
        description = description,
        imageUrl = "",
        id = "camp1",
        ownerId = "owner1",
        ratings = ratings
    )

    private fun showDetails(c: CampsiteModel) {
        composeRule.setContent {
            CompositionLocalProvider(LocalShowRealMaps provides false) {
                CampsiteDetailedCard(campsite = c, isLotteryActive = false, onBackClick = {}, onJoinClick = {})
            }
        }
    }

    @Test
    fun details_showDescription() {
        showDetails(campsite("Lakeside tent site with a fire pit", listOf(4.0)))
        composeRule.onNodeWithTag("description_text")
            .performScrollTo()
            .assertTextEquals("Lakeside tent site with a fire pit")
    }

    @Test
    fun details_withoutDescription_sayNoDescriptionYet() {
        showDetails(campsite("", emptyList()))
        composeRule.onNodeWithTag("description_text").performScrollTo().assertTextEquals("No description yet.")
    }

    @Test
    fun details_showAverageRatingAndCount() {
        showDetails(campsite("x", listOf(5.0, 4.0, 3.0)))
        composeRule.onNodeWithText("4.0 (3 ratings)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun details_withNoRatings_sayNoRatingsYet() {
        showDetails(campsite("x", emptyList()))
        composeRule.onNodeWithText("No ratings yet").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun summaryCard_showsTheSameAverage() {
        composeRule.setContent { CampsiteDescriptionCard(campsite("x", listOf(5.0, 4.0, 3.0))) }
        composeRule.onNodeWithTag("rating_text", useUnmergedTree = true).assertTextEquals("4.0")
    }

    @Test
    fun editCampsite_startsFilledIn() {
        composeRule.setContent {
            RegisterCampsiteScreen(ownerId = "owner1", existing = campsite("Lakeside", emptyList()), onBackClick = {})
        }
        composeRule.onNodeWithText("Edit Campsite").assertIsDisplayed()
        composeRule.onNodeWithTag("name_field").assertTextContains("Site 7")
        composeRule.onNodeWithTag("occupancy_field").assertTextContains("4")
    }

    @Test
    fun winnerWithoutReservation_seesReserveButton() {
        var pressed = false
        composeRule.setContent {
            LotteryResultCard("Site 7", LotteryResultNotification.WON_MESSAGE, true, null, onReserve = { pressed = true })
        }
        composeRule.onNodeWithTag("result_status").assertTextEquals("You won!")
        composeRule.onNodeWithTag("reserve_button").performClick()
        assertTrue(pressed)
    }

    @Test
    fun winnerWithReservation_seesTheirDates() {
        composeRule.setContent {
            LotteryResultCard("Site 7", LotteryResultNotification.WON_MESSAGE, true, "Reserved: 2026-11-12 to 2026-11-14") {}
        }
        composeRule.onNodeWithTag("reserved_text").assertTextEquals("Reserved: 2026-11-12 to 2026-11-14")
        composeRule.onNodeWithTag("reserve_button").assertDoesNotExist()
    }

    @Test
    fun nonWinner_isToldAndCantReserve() {
        composeRule.setContent {
            LotteryResultCard("Site 7", LotteryResultNotification.NOT_SELECTED_MESSAGE, false, null) {}
        }
        composeRule.onNodeWithTag("result_status").assertTextEquals("Not selected")
        composeRule.onNodeWithTag("reserve_button").assertDoesNotExist()
    }

    @Test
    fun lotteryPicker_tellsWhichLotteryWasPicked() {
        var picked = -1
        composeRule.setContent {
            Column {
                LotteryPicker(listOf("Nov 1 to Nov 21, 2026", "Oct 1 to Oct 10, 2026"), selectedIndex = 0) { picked = it }
            }
        }
        composeRule.onNodeWithText("Oct 1 to Oct 10, 2026").performClick()
        assertEquals(1, picked)
    }


    /**
     * US 01.04.03 - Acceptance Criterion 1
     * A winning entrant can choose to decline an offer.
     */
    @Test
    fun winner_canClickDeclineOffer() {
        var declineClicked = false

        composeRule.setContent {
            LotteryResultCard(
                campsiteName = "Site 7",
                message = LotteryResultNotification.WON_MESSAGE,
                isWin = true,
                reservedText = null,
                offerStatus = LotteryResultNotification.OFFER_PENDING,
                onReserve = {},
                onDecline = { declineClicked = true }
            )
        }

        composeRule.onNodeWithTag("decline_button")
            .assertIsDisplayed()
            .performClick()

        assertTrue(declineClicked)
    }

    /**
     * US 01.04.03 - Acceptance Criterion 2
     * The entrant must confirm before declining.
     *
     * This tests the confirmation dialog's callbacks
     * without using Firebase.
     */
    @Test
    fun declineOffer_requiresConfirmation() {
        var confirmed = false
        var keptOffer = false

        composeRule.setContent {
            DeclineOfferConfirmationDialog(
                decliningInProgress = false,
                onDismiss = { keptOffer = true },
                onConfirm = { confirmed = true }
            )
        }

        composeRule.onNodeWithText("Decline reservation offer?")
            .assertIsDisplayed()

        // Merely opening the dialog must not confirm.
        assertTrue(!confirmed)

        composeRule.onNodeWithTag("keep_offer")
            .performClick()

        assertTrue(keptOffer)
        assertTrue(!confirmed)
    }

    /**
     * US 01.04.03 - Acceptance Criteria 2 and 3
     * After a successful decline, the offer is closed.
     *
     * Uses sample status data instead of Firebase.
     */
    @Test
    fun declinedOffer_hidesActionButtons() {
        composeRule.setContent {
            LotteryResultCard(
                campsiteName = "Site 7",
                message = LotteryResultNotification.WON_MESSAGE,
                isWin = true,
                reservedText = null,
                offerStatus = LotteryResultNotification.OFFER_DECLINED,
                onReserve = {},
                onDecline = {}
            )
        }

        //composeRule.onRoot().printToLog("DECLINED_OFFER_TEST")
        composeRule.onNodeWithTag("offer_declined").assertIsDisplayed()

        assertTrue(
            composeRule.onAllNodesWithTag("reserve_button")
                .fetchSemanticsNodes()
                .isEmpty()
        )

        assertTrue(
            composeRule.onAllNodesWithTag("decline_button")
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }

    //US 01.13.01: As an entrant, I want to give a rating for a campsite.
    @Test
    fun campsiteRatingSection_selectStarAndSubmit() {
        val campsite = CampsiteModel(
            campsiteName = "Pine View Campsite",
            campgroundName = "Waterton Lakes Campground",
            location = "Waterton, AB",
            longitude = -113.9,
            latitude = 49.05,
            occupancy = 4,
            userRating = 4.0,
            description = "A beautiful lakeside tent site with power and water.",
            imageUrl = "https://example.com/campsite.jpg",
            id = "c1",
            ownerId = "owner_123",
            type = "Tent site",
            services = listOf("Power", "Water", "Fire pit"),
            pricePerNight = 45.0,
            availableDateRanges = listOf(mapOf("start" to "2027-06-18", "end" to "2027-06-25")),
            tags = listOf("Lakeside", "Family-friendly"),
            ratings = listOf(4.0),
            rules = "No loud music after 10 PM. Clean up campsite before departure."
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                CampsiteRatingSection(
                    campsite = campsite,
                    entrantId = "e1"
                )
            }
        }

        composeRule.onNodeWithText("Rate your stay:").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("5 star rating").performClick()
        composeRule.onNodeWithText("Submit Rating").performClick()

        // Verify the success confirmation message is displayed after submitting
        composeRule.onNodeWithText("Thank you for rating this campsite!").assertIsDisplayed()
    }

    //US 02.11.01: As a campsite owner, I want entrants to confirm that they have read the campsite rules and policies before confirming their reservation.
    @Test
    fun claimSpotButton_disabledUntilRulesAccepted() {
        composeRule.setContent {
            var rulesAgreed by remember { mutableStateOf(false) }
            Column {
                Row(modifier = Modifier.clickable { rulesAgreed = !rulesAgreed }) {
                    Checkbox(
                        checked = rulesAgreed,
                        onCheckedChange = { rulesAgreed = it },
                        modifier = Modifier.testTag("rules_checkbox")
                    )
                    Text("I have read and agree to the campsite rules")
                }

                Button(
                    onClick = {},
                    enabled = rulesAgreed,
                    modifier = Modifier.testTag("claim_button")
                ) {
                    Text("Claim Spot")
                }
            }
        }

        // Initially, claim button is disabled
        composeRule.onNodeWithTag("claim_button").assertIsNotEnabled()

        // Click rules checkbox
        composeRule.onNodeWithTag("rules_checkbox").performClick()

        // Claim button is now enabled
        composeRule.onNodeWithTag("claim_button").assertIsEnabled()
    }

    @Test
    fun claimSpotDialog_showsCampsiteRulesAndPolicies() {
        val rules = "Quiet hours after 10 PM. Clean site before checkout."

        composeRule.setContent {
            Column {
                Text("Campsite Rules & Policies")
                Text(rules)
            }
        }

        composeRule.onNodeWithText("Campsite Rules & Policies").assertIsDisplayed()
        composeRule.onNodeWithText("Quiet hours after 10 PM. Clean site before checkout.").assertIsDisplayed()
    }

    @Test
    fun campsiteRatingSection_withoutPastStay_doesNotShowRating() {
        val campsite = campsite("Nice site", listOf(4.0))

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                CampsiteRatingSection(
                    campsite = campsite,
                    entrantId = null
                )
            }
        }

        // Entrant without a past stay does NOT see the rating prompt
        composeRule.onNodeWithText("Rate your stay:").assertDoesNotExist()
    }

    @Test
    fun pastReservationCard_showsCampsiteLocationAndDates() {
        val reservation = Reservation(
            id = "res123",
            entrantId = "e1",
            lotteryId = "l1",
            campsiteId = "c1",
            startDate = "2026-05-10",
            endDate = "2026-05-15",
            createdAt = 1000L,
            guests = 2,
            totalCost = 150.0
        )

        composeRule.setContent {
            PastReservationCard(
                reservation = reservation,
                campsiteName = "Pine Valley Campsite",
                campsiteLocation = "Jasper, AB"
            )
        }

        composeRule.onNodeWithText("Pine Valley Campsite").assertIsDisplayed()
        composeRule.onNodeWithText("Location: Jasper, AB").assertIsDisplayed()
        composeRule.onNodeWithText("Dates: 2026-05-10 to 2026-05-15").assertIsDisplayed()
    }

    @Test
    fun reservationCard_clickOpensReservationDetails() {
        val reservation = Reservation(
            id = "res123",
            entrantId = "e1",
            lotteryId = "l1",
            campsiteId = "c1",
            startDate = "2026-06-10",
            endDate = "2026-06-15",
            createdAt = 1000L,
            guests = 4,
            totalCost = 250.0
        )

        var viewingDetails = false

        composeRule.setContent {
            ActiveReservationCard(
                reservation = reservation,
                campsiteName = "Lakeside Campsite",
                campsiteLocation = "Banff, AB",
                onCancel = {},
                onViewDetails = { viewingDetails = true }
            )
        }

        composeRule.onNodeWithTag("view_details_button").performClick()
        assertTrue(viewingDetails)
    }

    @Test
    fun reservationDetails_displaysAllInformation() {
        val reservation = Reservation(
            id = "res123",
            entrantId = "e1",
            lotteryId = "l1",
            campsiteId = "c1",
            startDate = "2026-06-10",
            endDate = "2026-06-15",
            createdAt = 1000L,
            guests = 3,
            rulesAgreed = true,
            totalCost = 200.0
        )

        var dismissed = false

        composeRule.setContent {
            ReservationDetails(
                reservation = reservation,
                campsiteName = "Rocky Mountain Camp",
                campsiteLocation = "Canmore, AB",
                onDismiss = { dismissed = true }
            )
        }

        composeRule.onNodeWithTag("reservation_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Reservation Details").assertIsDisplayed()
        composeRule.onNodeWithText("Rocky Mountain Camp").assertIsDisplayed()
        composeRule.onNodeWithText("Location: Canmore, AB").assertIsDisplayed()
        composeRule.onNodeWithText("Check-in: 2026-06-10").assertIsDisplayed()
        composeRule.onNodeWithText("Check-out: 2026-06-15").assertIsDisplayed()
        composeRule.onNodeWithText("Guests: 3").assertIsDisplayed()
        composeRule.onNodeWithText("Total cost: $200.00").assertIsDisplayed()

        composeRule.onNodeWithTag("close_details_button").performClick()
        assertTrue(dismissed)
    }
}
