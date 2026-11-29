package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for an owner's notification to a lottery's waitlist (US 02.10.01, 01.10.01). */
class OwnerNotificationsTest {

    private val lottery = Lottery("lot1", "camp1", 1L, 2L, listOf("amy", "ben", "cho"))

    private fun made(optedOut: Set<String> = emptySet()) =
        ownerNotifications(lottery, optedOut, "own_olive", " Fire ban ", " No campfires. ", 1_700L)

    @Test
    fun everyoneOnTheWaitlistGetsOne() {
        assertEquals(listOf("amy", "ben", "cho"), made().map { it.entrantId })
        val first = made().first()
        assertTrue(first.isOwnerMessage())
        assertEquals("Fire ban: No campfires.", first.message)
        assertEquals("own_olive", first.senderId)
        assertEquals(1_700L, first.sentAt)
    }

    @Test
    fun entrantsWhoOptedOutAreSkipped() {
        assertEquals(listOf("amy", "cho"), made(setOf("ben")).map { it.entrantId })
        assertTrue(made(setOf("amy", "ben", "cho")).isEmpty())
    }

    @Test
    fun blankTitlesAndMessagesAreRefused() {
        assertNotNull(ownerNotificationError("", "No campfires."))
        assertNotNull(ownerNotificationError("Fire ban", "  "))
        assertNull(ownerNotificationError("Fire ban", "No campfires."))
    }
}
