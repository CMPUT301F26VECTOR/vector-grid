package com.example.project_halfway

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Checks whether a selected date range is available.
 * US 01.04.01
 *
 * Cancelled and rejected reservations do not block dates.
 * Start and end dates are inclusive.
 *
 * Only looks at reservations; isOfferedByOwner looks at the owner's dates.
 *
 * Outstanding issues: none known.
 *
 * @param startDate first day of the stay, as YYYY-MM-DD
 * @param endDate last day of the stay, as YYYY-MM-DD
 * @param reservations the campsite's reservations
 * @return true if no reservation overlaps the stay; false if it ends before it starts
 */
fun isDateRangeAvailable(
    startDate: String,
    endDate: String,
    reservations: List<Reservation>
): Boolean {
    if (startDate > endDate) return false

    return reservations.none { reservation ->
        !reservation.isCancelled() &&
                startDate <= reservation.endDate &&
                endDate >= reservation.startDate
    }
}
/**
 * Checks that the owner made the campsite available for every day of a stay (US 01.04.01).
 * A campsite whose owner set no dates is available on any day.
 *
 * @param startDate first day of the stay, as YYYY-MM-DD
 * @param endDate last day of the stay, as YYYY-MM-DD
 * @param ranges the campsite's available dates, each with "start" and "end"
 * @return true if every day is inside one of the ranges; false if the stay ends before it starts
 */
fun isOfferedByOwner(startDate: String, endDate: String, ranges: List<Map<String, String>>): Boolean {
    if (startDate > endDate) return false
    if (ranges.isEmpty()) return true

    var day = try { LocalDate.parse(startDate) } catch (e: DateTimeParseException) { return false }
    val last = try { LocalDate.parse(endDate) } catch (e: DateTimeParseException) { return false }
    while (!day.isAfter(last)) {
        val text = day.toString()
        val offered = ranges.any { range ->
            val start = range["start"]
            val end = range["end"]
            start != null && end != null && text >= start && text <= end
        }
        if (!offered) return false
        day = day.plusDays(1)
    }
    return true
}

/**
 * Says whether another reservation stops this one from being made (US 01.04.01).
 * Used right before saving and again right after.
 *
 * @param wanted the reservation being made
 * @param others reservations at the same campsite, or by the same entrant
 * @return true if one that isn't called off overlaps it at the same campsite, or
 * already uses the entrant's win in the same lottery
 */
fun isBlockedBy(wanted: Reservation, others: List<Reservation>): Boolean = others.any { other ->
    val sameDocument = wanted.id.isNotEmpty() && other.id == wanted.id
    val sameWin = other.entrantId == wanted.entrantId && other.lotteryId == wanted.lotteryId
    val overlaps = other.campsiteId == wanted.campsiteId &&
        !isDateRangeAvailable(wanted.startDate, wanted.endDate, listOf(other))
    !sameDocument && !other.isCancelled() && (sameWin || overlaps)
}
