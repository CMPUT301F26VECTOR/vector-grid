package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for reserving a stay step by step (US 01.04.01, 01.04.02, 01.05.01, 02.11.01). Nothing is loaded or saved. */
@RunWith(AndroidJUnit4::class)
class BookingFormTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.parse("2026-11-29")
    private val saved = mutableListOf<Reservation>()
    private val reserved = mutableListOf<Reservation>()

    private fun day(text: String) = LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun show(
        start: String? = null, end: String? = null, worked: Boolean = true,
        ranges: List<Map<String, String>> = emptyList(), lottery: Lottery = Lottery("lot1", "camp1", 1L, 2L)
    ) = composeRule.setContent {
        BookingForm(
            lottery = lottery,
            campsite = CampsiteModel(
                campsiteName = "Site 56A", campgroundName = "Whistlers", location = "Jasper, Alberta",
                longitude = 0.0, latitude = 0.0, occupancy = 4, description = "", imageUrl = "", id = "camp1",
                pricePerNight = 50.0, availableDateRanges = ranges
            ),
            reservations = emptyList(), entrantId = "ent_amy", campsiteId = "camp1",
            onDismiss = {}, onReserved = { reserved.add(it) }, today = today,
            initialStart = start?.let { day(it) }, initialEnd = end?.let { day(it) },
            save = { reservation, onDone -> saved.add(reservation); onDone(if (worked) reservation.copy(id = "r1") else null) }
        )
    }

    private fun problemIs(text: String) = composeRule.onNodeWithTag("booking_problem").assertTextEquals(text)

    private fun next() = composeRule.onNodeWithTag("booking_next").performClick()

    @Test
    fun beforeAnyDayIsPicked_itSaysSo() {
        show()
        problemIs("Choose your first day.")
        composeRule.onNodeWithTag("booking_next").assertIsNotEnabled()
    }

    @Test
    fun daysCanBeTapped_onTheMonthTheCampsiteOpens() {
        show(ranges = listOf(mapOf("start" to "2027-07-02", "end" to "2027-07-09")))
        composeRule.onNodeWithText("Friday, July 2, 2027", substring = true).performClick()
        composeRule.onNodeWithText("Sunday, July 4, 2027", substring = true).performClick()
        problemIs("2027-07-02 to 2027-07-04")
        composeRule.onNodeWithTag("booking_next").assertIsEnabled()
    }

    @Test
    fun whenNoDayFits_itSaysWhy() {
        show(
            ranges = listOf(mapOf("start" to "2027-07-02", "end" to "2027-07-09")),
            lottery = Lottery("lot1", "camp1", 1L, 2L, bookingStartDate = day("2026-12-01"), bookingEndDate = day("2026-12-20"))
        )
        problemIs(BookingRules.NO_FREE_DAYS)
        composeRule.onNodeWithTag("booking_next").assertIsNotEnabled()
    }

    @Test
    fun theRulesBoxIsInSight_andMustBeTicked() {
        show("2026-12-01", "2026-12-08")
        next()
        composeRule.onNodeWithTag("rules_checkbox").assertIsDisplayed()
        problemIs("Agree to the campsite rules to continue.")
        composeRule.onNodeWithTag("booking_continue").assertIsNotEnabled()
        composeRule.onNodeWithTag("rules_checkbox").performClick()
        composeRule.onNodeWithTag("booking_continue").assertIsEnabled()
    }

    @Test
    fun tooManyGuestsAreRefused() {
        show("2026-12-01", "2026-12-08")
        next()
        composeRule.onNodeWithTag("rules_checkbox").performClick()
        composeRule.onNodeWithTag("guests_field").performTextClearance()
        composeRule.onNodeWithTag("guests_field").performTextInput("5")
        problemIs("Enter 1 to 4 guests.")
        composeRule.onNodeWithTag("booking_continue").assertIsNotEnabled()
    }

    private fun book() {
        next()
        composeRule.onNodeWithTag("rules_checkbox").performClick()
        composeRule.onNodeWithTag("booking_continue").performClick()
        composeRule.onNodeWithText("Book now").performClick()
    }

    @Test
    fun theWholeBookingSavesWhatWasChosen() {
        show("2026-12-01", "2026-12-02")
        book()
        composeRule.runOnIdle {
            val made = saved.single()
            assertEquals(listOf("2026-12-01", "2026-12-02"), listOf(made.startDate, made.endDate))
            assertEquals(1, made.guests)
            assertTrue(made.rulesAgreed)
            assertEquals(105.0, made.totalCost, 0.001)
            assertEquals("r1", reserved.single().id)
        }
    }

    @Test
    fun aFailedSaveIsReported() {
        show("2026-12-01", "2026-12-02", worked = false)
        book()
        composeRule.onNodeWithText("Could not reserve.", substring = true).assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(reserved.isEmpty()) }
    }
}
