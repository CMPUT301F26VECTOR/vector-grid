package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for what removing campsites does to lotteries (US 03.01.01, 03.07.01),
 * profiles' roles (US 03.05.01) and image labels (US 03.06.01).
 */
class AdminRemovalPlanTest {

    private val now = 5_000L

    private fun lottery(campsites: List<String>, end: Long = 9_000L, drawn: Boolean = false) = Lottery(
        "lot1", campsites.first(), 1_000L, end, listOf("amy"), isDrawn = drawn, campsiteIds = campsites
    )

    private fun changes(lottery: Lottery, vararg removed: String) = AdminRemoval.lotteryChanges(lottery, removed.toSet(), now)

    @Test
    fun aLotteryWithNoCampsitesLeftIsClosedAndEmptied() {
        assertEquals(
            mapOf("endDate" to now, "waitingList" to emptyList<String>(), "drawn" to true),
            changes(lottery(listOf("c1")), "c1")
        )
        assertEquals(3_000L, changes(lottery(listOf("c1"), end = 3_000L), "c1")["endDate"])
        assertEquals(true, changes(lottery(listOf("c1", "c2")), "c1", "c2")["drawn"])
    }

    @Test
    fun aClosedLotteryCantBeJoinedOrDrawn() {
        val after = Lottery("lot1", "c1", 1_000L, now, emptyList(), isDrawn = true)
        assertFalse(after.joinWaitingList("ben", now + 1))
        assertFalse(after.drawWinners(now + 1))
        assertFalse(after.canForceDraw(now + 1))
    }

    @Test
    fun aLotteryWithOtherCampsitesGoesOnWithThose() {
        assertEquals(
            mapOf("campsiteId" to "c2", "campsiteIds" to listOf("c2", "c3")),
            changes(lottery(listOf("c1", "c2", "c3")), "c1")
        )
    }

    @Test
    fun drawnAndUnrelatedLotteriesAreLeftAlone() {
        assertTrue(changes(lottery(listOf("c1"), drawn = true), "c1").isEmpty())
        assertTrue(changes(lottery(listOf("c2")), "c1").isEmpty())
    }

    @Test
    fun everyRoleHasALabel() {
        fun label(role: String) = AdminProfile.fromMap("u1", mapOf("role" to role)).roleLabel()
        assertEquals(listOf("Entrant", "Campsite owner", "Admin", "No role"), listOf("entrant", "owner", "admin", "").map { label(it) })
    }

    @Test
    fun missingProfileValuesBecomeBlank() {
        assertEquals(AdminProfile("u1", "", "", "", ""), AdminProfile.fromMap("u1", emptyMap()))
    }

    @Test
    fun imagesSayWhatTheyBelongTo() {
        assertEquals("Campsite: Site 56A", AdminRepository.imageLabel("Campsite", "Site 56A", "c1"))
        assertEquals("Profile: u1", AdminRepository.imageLabel("Profile", " ", "u1"))
        assertEquals("Profile: u1", AdminRepository.imageLabel("Profile", null, "u1"))
    }
}
