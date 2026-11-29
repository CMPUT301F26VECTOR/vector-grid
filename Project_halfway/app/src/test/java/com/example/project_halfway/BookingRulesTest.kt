package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for which stays can be reserved (US 01.04.01, 01.04.02) and how a
 * reservation is loaded and shown (US 02.11.01, 01.07.01, 02.08.01).
 */
class BookingRulesTest {

    private val ranges = listOf(
        mapOf("start" to "2027-05-01", "end" to "2027-05-03"),
        mapOf("start" to "2027-05-04", "end" to "2027-05-05"),
        mapOf("start" to "2027-05-10", "end" to "2027-05-12")
    )

    private fun stay(
        id: String, entrant: String = "amy", lottery: String = "lot1", campsite: String = "camp1",
        start: String = "2027-05-01", end: String = "2027-05-03", status: String = Reservation.STATUS_ACTIVE
    ) = Reservation(id, entrant, lottery, campsite, start, end, 1L, status)

    @Test
    fun aStayMustBeInsideTheOwnersDates() {
        assertTrue(isOfferedByOwner("2027-05-01", "2027-05-03", ranges))
        assertTrue(isOfferedByOwner("2027-05-02", "2027-05-05", ranges))
        assertFalse(isOfferedByOwner("2027-04-30", "2027-05-01", ranges))
        assertFalse(isOfferedByOwner("2027-05-05", "2027-05-10", ranges))
        assertFalse(isOfferedByOwner("2027-05-12", "2027-05-13", ranges))
    }

    @Test
    fun noDatesMeansAnyDay_andBadStaysAreRefused() {
        assertTrue(isOfferedByOwner("2027-05-01", "2027-05-03", emptyList()))
        assertFalse(isOfferedByOwner("2027-05-03", "2027-05-01", ranges))
        assertFalse(isOfferedByOwner("soon", "today", ranges))
    }

    @Test
    fun overlappingStaysAtTheSameCampsiteAreBlocked() {
        val wanted = stay("new", entrant = "ben", lottery = "lot2")
        assertTrue(isBlockedBy(wanted, listOf(stay("old", start = "2027-05-03", end = "2027-05-04"))))
        assertFalse(isBlockedBy(wanted, listOf(stay("old", start = "2027-05-04", end = "2027-05-05"))))
        assertFalse(isBlockedBy(wanted, listOf(stay("old", campsite = "camp2"))))
    }

    @Test
    fun calledOffStaysAndTheReservationItselfDontBlock() {
        val wanted = stay("new")
        assertFalse(isBlockedBy(wanted, listOf(stay("a", status = Reservation.STATUS_CANCELLED))))
        assertFalse(isBlockedBy(wanted, listOf(stay("b", status = Reservation.STATUS_REJECTED))))
        assertFalse(isBlockedBy(wanted, listOf(wanted)))
    }

    @Test
    fun aWinIsUsedOnlyOnce() {
        val wanted = stay("new", campsite = "camp2", start = "2027-06-01", end = "2027-06-02")
        assertTrue(isBlockedBy(wanted, listOf(stay("old"))))
        assertFalse(isBlockedBy(wanted, listOf(stay("old", lottery = "lot9"))))
    }

    @Test
    fun whenTwoSaveTheSameDates_eachSeesTheOther() {
        val amy = stay("a", entrant = "amy")
        val ben = stay("b", entrant = "ben")
        assertTrue(isBlockedBy(amy, listOf(amy, ben)))
        assertTrue(isBlockedBy(ben, listOf(amy, ben)))
    }

    @Test
    fun agreeingToTheRulesSurvivesASaveAndLoad() {
        val saved = Reservation.toMap(stay("r1").copy(rulesAgreed = true))
        assertTrue(Reservation.fromMap("r1", saved).rulesAgreed)
        assertTrue(Reservation.fromMap("r1", saved - "rulesAgreed" + ("agreedToRules" to true)).rulesAgreed)
        assertFalse(Reservation.fromMap("r1", saved - "rulesAgreed").rulesAgreed)
    }

    @Test
    fun theResultCardSaysWhenAReservationWasCalledOff() {
        assertEquals("Reserved: 2027-05-01 to 2027-05-03", WaitlistHelper.reservedText(stay("a")))
        assertEquals(
            "Cancelled: 2027-05-01 to 2027-05-03",
            WaitlistHelper.reservedText(stay("a", status = Reservation.STATUS_CANCELLED))
        )
        assertEquals(
            "Rejected by the owner: 2027-05-01 to 2027-05-03",
            WaitlistHelper.reservedText(stay("a", status = Reservation.STATUS_REJECTED))
        )
    }
}
