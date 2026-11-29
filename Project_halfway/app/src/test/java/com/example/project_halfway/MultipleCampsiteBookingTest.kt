package com.example.project_halfway

import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for US 01.04.02.
 * Tests multiple campsite selection and reservation details.
 */
class MultipleCampsiteBookingTest {

    private fun createReservation(
        campsiteId: String = "siteB"
    ): Reservation {
        return Reservation(
            entrantId = "entrant1",
            lotteryId = "lottery1",
            campsiteId = campsiteId,
            startDate = "2026-12-10",
            endDate = "2026-12-12",
            createdAt = 0L,
            guests = 3,
            rulesAgreed = true,
            totalCost = 141.75
        )
    }

    @Test
    fun multipleCampsiteLotteryContainsAllSites() {
        val lottery = Lottery(
            id = "lottery1",
            campsiteId = "siteA",
            startDate = 0L,
            endDate = 1000L,
            campsiteIds = listOf("siteA", "siteB", "siteC")
        )

        assertEquals(
            listOf("siteA", "siteB", "siteC"),
            lottery.campsiteIds
        )
    }

    @Test
    fun singleCampsiteLotteryStillWorks() {
        val lottery = Lottery(
            id = "lottery1",
            campsiteId = "siteA",
            startDate = 0L,
            endDate = 1000L
        )

        assertEquals(listOf("siteA"), lottery.campsiteIds)
    }

    @Test
    fun reservationStoresSelectedCampsite() {
        val reservation = createReservation("siteB")

        assertEquals("siteB", reservation.campsiteId)
        assertNotEquals("siteA", reservation.campsiteId)
    }

    @Test
    fun reservationPreservesSelectedDates() {
        val reservation = createReservation()

        assertEquals("2026-12-10", reservation.startDate)
        assertEquals("2026-12-12", reservation.endDate)
    }

    @Test
    fun reservationPreservesGuestCount() {
        val reservation = createReservation()

        assertEquals(3, reservation.guests)
    }

    @Test
    fun selectedCampsiteIsSavedAndRestored() {
        val reservation = createReservation("siteB")

        val restored = Reservation.fromMap(
            "reservation1",
            Reservation.toMap(reservation)
        )

        assertEquals("siteB", restored.campsiteId)
        assertEquals(reservation.startDate, restored.startDate)
        assertEquals(reservation.endDate, restored.endDate)
        assertEquals(reservation.guests, restored.guests)
    }

    @Test
    fun bookingAtOneCampsiteDoesNotBlockAnother() {
        val reservations = listOf(
            createReservation("siteA")
        )

        val siteAReservations = reservations.filter {
            it.campsiteId == "siteA"
        }

        val siteBReservations = reservations.filter {
            it.campsiteId == "siteB"
        }

        assertFalse(
            isDateRangeAvailable(
                "2026-12-10",
                "2026-12-12",
                siteAReservations
            )
        )

        assertTrue(
            isDateRangeAvailable(
                "2026-12-10",
                "2026-12-12",
                siteBReservations
            )
        )
    }

    @Test
    fun cancellationReleasesSelectedCampsiteDates() {
        val reservation = createReservation("siteB")

        val cancelled = reservation.copy(
            status = Reservation.STATUS_CANCELLED
        )

        assertTrue(
            isDateRangeAvailable(
                "2026-12-10",
                "2026-12-12",
                listOf(cancelled)
            )
        )
    }
}