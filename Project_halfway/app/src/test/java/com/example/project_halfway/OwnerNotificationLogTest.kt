package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Unit tests for lotterySentTo, which names the lottery on the owner's list of
 * sent notifications (US 02.10.02).
 */
class OwnerNotificationLogTest {

    private val names = mapOf("c1" to "Lake Site", "c2" to "Hill Site")

    private fun day(month: Int, day: Int): Long =
        LocalDate.of(2026, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun lottery(
        id: String = "l1",
        name: String = "",
        campsiteIds: List<String> = listOf("c1"),
        start: Long = day(11, 1),
        end: Long = day(11, 21)
    ) = Lottery(id = id, campsiteId = campsiteIds.first(), startDate = start, endDate = end, campsiteIds = campsiteIds, name = name)

    private fun label(lottery: Lottery, names: Map<String, String> = this.names) =
        lotterySentTo(lottery.id, mapOf(lottery.id to lottery), names, ZoneOffset.UTC)

    /** The campsite, the lottery's name and the registration period are shown, not the id. */
    @Test
    fun namedLotteryShowsCampsiteNameAndDates() {
        assertEquals("Lake Site, Summer draw (registration Nov 1 to Nov 21, 2026)", label(lottery(name = "Summer draw")))
    }

    /** The lottery's name is optional (US 02.04.06), so it is left out when blank. */
    @Test
    fun unnamedLotteryShowsCampsiteAndDates() {
        assertEquals("Lake Site (registration Nov 1 to Nov 21, 2026)", label(lottery(name = "  ")))
    }

    /** Every campsite of the lottery is listed (US 02.04.02). */
    @Test
    fun severalCampsitesAreAllListed() {
        assertEquals(
            "Lake Site, Hill Site (registration Nov 1 to Nov 21, 2026)",
            label(lottery(campsiteIds = listOf("c1", "c2")))
        )
    }

    /** Two lotteries on one campsite can be told apart by their dates. */
    @Test
    fun lotteriesOnTheSameCampsiteLookDifferent() {
        assertNotEquals(label(lottery()), label(lottery(id = "l2", start = day(12, 1), end = day(12, 9))))
    }

    /** A campsite whose name isn't known is left out, and never shown as an id. */
    @Test
    fun unknownCampsiteIsLeftOut() {
        assertEquals("Lottery (registration Nov 1 to Nov 21, 2026)", label(lottery(), emptyMap()))
    }

    /** Dates that were never saved are left out. */
    @Test
    fun missingDatesAreLeftOut() {
        assertEquals("Lake Site", label(lottery(start = 0L, end = 0L)))
    }

    /** A deleted lottery is said to be gone. */
    @Test
    fun deletedLottery() {
        assertEquals("a lottery that no longer exists", lotterySentTo("l1", mapOf("l1" to null), names, ZoneOffset.UTC))
    }

    /** While loading, or after a failure, the lottery isn't called deleted. */
    @Test
    fun lotteryThatHasNotLoaded() {
        assertEquals("Lottery entrants", lotterySentTo("l1", emptyMap(), names, ZoneOffset.UTC))
    }
}
