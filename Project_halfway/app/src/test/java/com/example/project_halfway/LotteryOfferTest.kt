package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for opening a win's offer from its notification (US 01.03.01). */
class LotteryOfferTest {

    private fun result(lotteryId: String) = LotteryResultNotification(
        id = "n_$lotteryId", entrantId = "ent_amy", lotteryId = lotteryId, campsiteId = "camp1",
        type = LotteryResultNotification.TYPE_WON, message = "", sentAt = 1L
    )

    private val results = listOf(result("a"), result("b"), result("c"))

    private fun order(lotteryId: String) = offerFirst(results, lotteryId).map { it.lotteryId }

    /** The tapped win is first, and the rest stay in order. */
    @Test
    fun theTappedOfferIsFirst() {
        assertEquals(listOf("c", "a", "b"), order("c"))
    }

    /** Without a lottery, or with an unknown one, nothing moves. */
    @Test
    fun otherwiseTheOrderStays() {
        assertEquals(listOf("a", "b", "c"), order(""))
        assertEquals(listOf("a", "b", "c"), order("gone"))
    }

    /** Only a win has an offer, and it knows its lottery. */
    @Test
    fun onlyAWinHasAnOffer() {
        val win = EntrantNotification.fromMap("n1", LotteryResultNotification.toMap(result("a")))
        assertTrue(win.isWin())
        assertEquals("a", win.lotteryId)
        assertFalse(win.copy(type = EntrantNotification.TYPE_NOT_SELECTED).isWin())
        assertFalse(win.copy(type = EntrantNotification.TYPE_OWNER_MESSAGE).isWin())
    }
}
