package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Unit tests for which days a winner can pick and why a booking can't go on (US 01.04.01, 01.05.01, 02.11.01). */
class BookingStepsTest {

    private val today = LocalDate.parse("2026-11-29")

    private fun day(text: String) = LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun lottery(from: String? = null, to: String? = null) = Lottery(
        "lot1", "camp1", 1L, 2L, bookingStartDate = from?.let { day(it) } ?: 0L, bookingEndDate = to?.let { day(it) } ?: 0L
    )

    private val summer = listOf(mapOf("start" to "2027-07-02", "end" to "2027-07-09"))

    private fun booked(start: String, end: String) = Reservation("r1", "ben", "lot2", "camp1", start, end, 1L)

    private fun problem(
        start: String?, end: String?, lottery: Lottery = lottery(), ranges: List<Map<String, String>> = emptyList(),
        reservations: List<Reservation> = emptyList()
    ) = BookingRules.dateProblem(lottery, ranges, reservations, start?.let { day(it) }, end?.let { day(it) }, today)

    @Test
    fun anyFutureDayIsFineWithNoLimits() {
        assertNull(problem("2026-12-01", "2026-12-08"))
        assertNull(problem("2026-11-29", "2026-11-29"))
    }

    @Test
    fun eachProblemHasItsOwnMessage() {
        assertEquals("Choose your first day.", problem(null, null))
        assertEquals("Choose your last day. For one day, tap it again.", problem("2026-12-01", null))
        assertEquals("Choose today or a later day.", problem("2026-11-28", "2026-12-01"))
        assertEquals("Those days are outside the booking period.", problem("2026-12-01", "2026-12-08", lottery("2026-12-02", "2026-12-20")))
        assertEquals("The campsite isn't open on all of those days.", problem("2026-12-01", "2026-12-08", ranges = summer))
        assertEquals("Some of those days are already booked.", problem("2026-12-01", "2026-12-08", reservations = listOf(booked("2026-12-08", "2026-12-09"))))
    }

    @Test
    fun theCalendarOpensOnTheFirstFreeDay_evenNextYear() {
        assertEquals(day("2027-07-02"), BookingRules.firstFreeDay(lottery(), summer, emptyList(), today))
        assertEquals(day("2027-07-05"), BookingRules.firstFreeDay(lottery(), summer, listOf(booked("2027-07-01", "2027-07-04")), today))
        assertEquals(day("2026-11-29"), BookingRules.firstFreeDay(lottery(), emptyList(), emptyList(), today))
    }

    @Test
    fun datesThatDontFitTheBookingPeriodHaveNoFreeDay() {
        assertNull(BookingRules.firstFreeDay(lottery("2026-12-01", "2026-12-20"), summer, emptyList(), today))
        assertNull(BookingRules.firstFreeDay(lottery(), summer, listOf(booked("2027-07-01", "2027-07-31")), today))
    }

    @Test
    fun onlyFreeDaysCanBePicked() {
        assertTrue(BookingRules.canPick(lottery(), summer, emptyList(), day("2027-07-09"), today))
        assertFalse(BookingRules.canPick(lottery(), summer, emptyList(), day("2027-07-10"), today))
        assertFalse(BookingRules.canPick(lottery(), emptyList(), emptyList(), day("2026-11-28"), today))
    }

    @Test
    fun guestsAndRulesAreChecked() {
        assertNull(BookingRules.guestProblem("1", 4, true))
        assertNull(BookingRules.guestProblem("4", 4, true))
        for (bad in listOf("", "0", "5")) assertEquals("Enter 1 to 4 guests.", BookingRules.guestProblem(bad, 4, true))
        assertEquals("Agree to the campsite rules to continue.", BookingRules.guestProblem("2", 4, false))
        assertEquals("This campsite has no maximum number of guests yet.", BookingRules.guestProblem("1", 0, true))
    }
}
