package com.example.project_halfway

import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for reservation cancellation (US 01.07.01).
 *
 * AI assistance (Deepali Ladhar):
 * Implemented with assistance from OpenAI ChatGPT, was reviewed and tested by Deepali.
 * OpenAI. (2026). ChatGPT [Large language model].
 * https://chatgpt.com/
 */
class ReservationCancellationTest {

    private fun createReservation(): Reservation {
        return Reservation(
            id = "reservation1",
            entrantId = "entrant1",
            lotteryId = "lottery1",
            campsiteId = "campsite1",
            startDate = "2026-12-10",
            endDate = "2026-12-12",
            createdAt = 1000L,
            guests = 2,
            rulesAgreed = true,
            totalCost = 135.0
        )
    }

    @Test
    fun reservationIsInitiallyActive() {
        val reservation = createReservation()

        assertTrue(reservation.isActive("2026-12-01"))
        assertFalse(reservation.isCancelled())
    }

    @Test
    fun cancelledReservationHasCancelledStatus() {
        val reservation = createReservation().copy(
            status = Reservation.STATUS_CANCELLED
        )

        assertTrue(reservation.isCancelled())
    }

    @Test
    fun cancelledReservationIsNotActive() {
        val reservation = createReservation().copy(
            status = Reservation.STATUS_CANCELLED
        )

        assertFalse(reservation.isActive("2026-12-01"))
    }

    @Test
    fun cancelledReservationRemovedFromActiveList() {
        val reservation = createReservation().copy(
            status = Reservation.STATUS_CANCELLED
        )

        val activeReservations = listOf(reservation)
            .filter { it.isActive("2026-12-01") }

        assertTrue(activeReservations.isEmpty())
    }

    @Test
    fun bookedDatesAreUnavailableBeforeCancellation() {
        val reservation = createReservation()

        assertFalse(
            isDateRangeAvailable(
                "2026-12-10",
                "2026-12-12",
                listOf(reservation)
            )
        )
    }

    @Test
    fun bookedDatesBecomeAvailableAfterCancellation() {
        val reservation = createReservation().copy(
            status = Reservation.STATUS_CANCELLED
        )

        assertTrue(
            isDateRangeAvailable(
                "2026-12-10",
                "2026-12-12",
                listOf(reservation)
            )
        )
    }

    @Test
    fun cancellationDetailsPreservedInMap() {
        val reservation = createReservation().copy(
            status = Reservation.STATUS_CANCELLED,
            cancelledAt = 2000L
        )

        val restored = Reservation.fromMap(
            reservation.id,
            Reservation.toMap(reservation)
        )

        assertEquals(
            Reservation.STATUS_CANCELLED,
            restored.status
        )
        assertEquals(2000L, restored.cancelledAt)
        assertTrue(restored.isCancelled())
    }

    @Test
    fun cancellationDoesNotRemoveReservationDetails() {
        val original = createReservation()

        val cancelled = original.copy(
            status = Reservation.STATUS_CANCELLED,
            cancelledAt = 2000L
        )

        assertEquals(original.id, cancelled.id)
        assertEquals(original.entrantId, cancelled.entrantId)
        assertEquals(original.campsiteId, cancelled.campsiteId)
        assertEquals(original.startDate, cancelled.startDate)
        assertEquals(original.endDate, cancelled.endDate)
        assertEquals(original.guests, cancelled.guests)
        assertEquals(original.totalCost, cancelled.totalCost, 0.001)
    }
}