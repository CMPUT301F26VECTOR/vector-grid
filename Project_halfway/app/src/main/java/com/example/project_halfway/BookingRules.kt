package com.example.project_halfway

import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Decides which days a winner can reserve and says why a booking can't go on yet
 * (US 01.04.01, 01.05.01, 02.11.01). It has no Android or Firestore code, so it is
 * unit tested. Days are in milliseconds at midnight UTC, as the calendar gives them.
 *
 * Outstanding issues: firstFreeDay looks at most three years ahead.
 */
object BookingRules {

    /** Shown when no day can be reserved at all. */
    const val NO_FREE_DAYS =
        "No days can be reserved. The campsite's dates don't fit the booking period, or every day is taken."

    private const val DAYS_TO_SEARCH = 3 * 366

    /**
     * Checks whether one day can be picked.
     *
     * @param lottery the lottery that was won
     * @param ranges the dates the owner made the campsite available; empty means any
     * @param reservations the campsite's reservations
     * @param day the day
     * @param today the first day that can be reserved
     * @return true if it can be picked
     */
    fun canPick(
        lottery: Lottery,
        ranges: List<Map<String, String>>,
        reservations: List<Reservation>,
        day: Long,
        today: LocalDate
    ): Boolean = dateProblem(lottery, ranges, reservations, day, day, today) == null

    /**
     * Finds the first day that can be picked, so the calendar can open on it.
     *
     * @param lottery the lottery that was won
     * @param ranges the dates the owner made the campsite available; empty means any
     * @param reservations the campsite's reservations
     * @param today the first day that can be reserved
     * @return the day, or null if there is none
     */
    fun firstFreeDay(
        lottery: Lottery,
        ranges: List<Map<String, String>>,
        reservations: List<Reservation>,
        today: LocalDate
    ): Long? = (0 until DAYS_TO_SEARCH).asSequence()
        .map { today.plusDays(it.toLong()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        .firstOrNull { canPick(lottery, ranges, reservations, it, today) }

    /**
     * Says what is wrong with the chosen days.
     *
     * @param lottery the lottery that was won
     * @param ranges the dates the owner made the campsite available; empty means any
     * @param reservations the campsite's reservations
     * @param start the first day, or null if it isn't chosen
     * @param end the last day, or null if it isn't chosen
     * @param today the first day that can be reserved
     * @return the message, or null if the days can be reserved
     */
    fun dateProblem(
        lottery: Lottery,
        ranges: List<Map<String, String>>,
        reservations: List<Reservation>,
        start: Long?,
        end: Long?,
        today: LocalDate
    ): String? {
        if (start == null) return "Choose your first day."
        if (end == null) return "Choose your last day. For one day, tap it again."
        val first = CampsiteForm.millisToDate(start)
        val last = CampsiteForm.millisToDate(end)
        return when {
            first < today.toString() -> "Choose today or a later day."
            !lottery.isWithinBookingPeriod(start, end) -> "Those days are outside the booking period."
            !isOfferedByOwner(first, last, ranges) -> "The campsite isn't open on all of those days."
            !isDateRangeAvailable(first, last, reservations) -> "Some of those days are already booked."
            else -> null
        }
    }

    /**
     * Says what is missing after the days are chosen.
     *
     * @param guests what the entrant typed
     * @param maximum the most guests the campsite allows
     * @param rulesAgreed true if they agreed to the rules
     * @return the message, or null if the booking can go on
     */
    fun guestProblem(guests: String, maximum: Int, rulesAgreed: Boolean): String? = when {
        (guests.toIntOrNull() ?: 0) !in 1..maximum ->
            if (maximum < 1) "This campsite has no maximum number of guests yet." else "Enter 1 to $maximum guests."
        !rulesAgreed -> "Agree to the campsite rules to continue."
        else -> null
    }
}
