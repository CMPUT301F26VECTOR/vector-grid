package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Unit tests for the lottery draw (US 02.05.01): random winners, everyone winning
 * when few joined, drawing only once, and an admin drawing now.
 * Random(seed) makes the same picks every run.
 */
class LotteryDrawTest {

    private val oneDay = 24 * 60 * 60 * 1000L

    // pretend "today" is this time so the tests always give the same answer
    private val today = 1_780_000_000_000L

    private val fiveEntrants = listOf("ent_amy", "ent_ben", "ent_cara", "ent_dev", "ent_eli")

    // registration closed yesterday
    private fun closedLottery(waitingList: List<String>, winners: Int): Lottery {
        return Lottery(
            id = "lottery_1",
            campsiteId = "camp_001",
            startDate = today - 7 * oneDay,
            endDate = today - oneDay,
            waitingList = waitingList,
            numberOfWinners = winners
        )
    }

    @Test
    fun draw_whileRegistrationOpen_doesNothing() {
        val open = Lottery("lottery_2", "camp_001", today - oneDay, today + oneDay, fiveEntrants, 2)

        assertFalse(open.drawWinners(today, Random(1)))
        assertFalse(open.isDrawn)
        assertTrue(open.winners.isEmpty())
    }

    @Test
    fun draw_picksTheRightNumberOfWinners() {
        val lottery = closedLottery(fiveEntrants, winners = 2)

        assertTrue(lottery.drawWinners(today, Random(1)))

        assertTrue(lottery.isDrawn)
        assertEquals(2, lottery.winners.size)
        assertEquals(3, lottery.notSelected.size)
    }

    @Test
    fun draw_everyoneEndsUpInExactlyOneList() {
        val lottery = closedLottery(fiveEntrants, winners = 2)
        lottery.drawWinners(today, Random(7))

        // nobody is both a winner and not selected, and nobody is lost
        assertTrue(lottery.winners.none { it in lottery.notSelected })
        assertEquals(fiveEntrants.toSet(), (lottery.winners + lottery.notSelected).toSet())
    }

    @Test
    fun draw_fewerEntrantsThanSpots_everyoneWins() {
        val lottery = closedLottery(listOf("ent_amy", "ent_ben"), winners = 5)
        lottery.drawWinners(today, Random(1))

        assertEquals(setOf("ent_amy", "ent_ben"), lottery.winners.toSet())
        assertTrue(lottery.notSelected.isEmpty())
    }

    @Test
    fun draw_emptyWaitlist_isMarkedDrawnWithNoWinners() {
        val lottery = closedLottery(emptyList(), winners = 3)

        assertTrue(lottery.drawWinners(today, Random(1)))
        assertTrue(lottery.isDrawn)
        assertTrue(lottery.winners.isEmpty())
    }

    @Test
    fun draw_secondTime_doesNothing() {
        val lottery = closedLottery(fiveEntrants, winners = 2)
        lottery.drawWinners(today, Random(1))
        val firstWinners = lottery.winners.toList()

        assertFalse(lottery.drawWinners(today, Random(99)))
        assertEquals(firstWinners, lottery.winners)
    }

    @Test
    fun draw_sameSeed_givesSameWinners() {
        val a = closedLottery(fiveEntrants, winners = 2)
        val b = closedLottery(fiveEntrants, winners = 2)

        a.drawWinners(today, Random(42))
        b.drawWinners(today, Random(42))

        assertEquals(a.winners, b.winners)
    }

    @Test
    fun isDrawDue_onlyAfterRegistrationCloses() {
        val lottery = closedLottery(fiveEntrants, winners = 2)

        assertFalse(lottery.isDrawDue(today - 3 * oneDay)) // still open then
        assertTrue(lottery.isDrawDue(today))
    }

    // ---- an admin drawing a lottery now (US 02.05.01) ----

    private fun openLottery(waitingList: List<String>, winners: Int = 2) =
        Lottery("lottery_2", "camp_001", today - oneDay, today + oneDay, waitingList, winners)

    @Test
    fun forceDraw_whileRegistrationOpen_drawsLikeTheRealOne() {
        val lottery = openLottery(fiveEntrants)

        assertTrue(lottery.forceDraw(today, Random(3)))

        assertTrue(lottery.isDrawn)
        assertEquals(2, lottery.winners.size)
        assertEquals(fiveEntrants.toSet(), (lottery.winners + lottery.notSelected).toSet())
        assertEquals(5, LotteryResultNotification.forDraw(lottery, today).size)
    }

    @Test
    fun forceDraw_fewerEntrantsThanSpots_everyoneWins() {
        val lottery = openLottery(listOf("ent_amy"), winners = 4)
        assertTrue(lottery.forceDraw(today, Random(3)))
        assertEquals(listOf("ent_amy"), lottery.winners)
    }

    @Test
    fun forceDraw_onlyOnce() {
        val lottery = openLottery(fiveEntrants)
        lottery.forceDraw(today, Random(3))
        val first = lottery.winners.toList()

        assertFalse(lottery.forceDraw(today, Random(99)))
        assertFalse(lottery.drawWinners(today + 5 * oneDay, Random(99)))
        assertEquals(first, lottery.winners)
    }

    @Test
    fun forceDraw_needsStartedRegistrationAndEntrants() {
        assertFalse(openLottery(emptyList()).forceDraw(today))
        assertFalse(openLottery(fiveEntrants).forceDraw(today - 2 * oneDay)) // not open yet
    }

    @Test
    fun forceDraw_alsoDrawsAClosedLottery() {
        val closed = closedLottery(fiveEntrants, winners = 2)
        assertTrue(closed.forceDraw(today, Random(3)))
        assertEquals(2, closed.winners.size)
    }

    @Test
    fun adminLotteryOrder_putsUndrawnFirst() {
        val order = adminLotteryOrder(
            listOf(lottery("drawn", today, drawn = true), lottery("older", today - oneDay), lottery("newer", today))
        )
        assertEquals(listOf("newer", "older", "drawn"), order.map { it.id })
    }

    @Test
    fun lotteryStatus_saysWhereTheLotteryIs() {
        val open = openLottery(fiveEntrants)
        assertEquals("Registration not open yet", lotteryStatus(open, today - 2 * oneDay))
        assertEquals("Registration open", lotteryStatus(open, today))
        assertEquals("Closed, waiting for the draw", lotteryStatus(open, today + 2 * oneDay))
        open.forceDraw(today, Random(1))
        assertEquals("Drawn, 2 winners", lotteryStatus(open, today))
        val one = openLottery(listOf("ent_amy"))
        one.forceDraw(today, Random(1))
        assertEquals("Drawn, 1 winner", lotteryStatus(one, today))
    }

    // ---- drawing when the owner signs in (US 02.05.01) ----

    private fun campsite(id: String) = CampsiteModel(
        campsiteName = "Site $id", campgroundName = "Elk Island", location = "Edmonton, AB",
        longitude = 0.0, latitude = 0.0, occupancy = 4, description = "", imageUrl = "", id = id, ownerId = "owner_7"
    )

    private fun lottery(id: String, endDate: Long, drawn: Boolean = false) =
        Lottery(id, "camp_001", 1L, endDate, fiveEntrants, 2, isDrawn = drawn)

    @Test
    fun dueLotteries_areClosedAndNotDrawn() {
        val due = LotteryRepository.dueLotteries(
            listOf(
                lottery("closed", today - oneDay),
                lottery("open", today + oneDay),
                lottery("drawn", today - oneDay, drawn = true),
                lottery("no_end", 0L)
            ),
            today
        )
        assertEquals(listOf("closed"), due.map { it.id })
    }

    @Test
    fun signingIn_drawsEachDueLotteryOnce() {
        val now = System.currentTimeMillis()
        // "shared" is for both campsites, so it is found twice
        val lotteries = mapOf(
            "camp_001" to listOf(lottery("shared", now - oneDay), lottery("open", now + oneDay)),
            "camp_002" to listOf(lottery("shared", now - oneDay), lottery("other", now - 2 * oneDay))
        )
        val drawn = mutableListOf<String>()

        LotteryRepository.drawDueForOwner(
            "owner_7",
            loadCampsites = { _, onResult -> onResult(listOf(campsite("camp_001"), campsite("camp_002"))) },
            loadLotteries = { id, onResult -> onResult(lotteries.getValue(id)) },
            draw = { drawn.add(it) }
        )

        assertEquals(listOf("shared", "other"), drawn)
    }

    @Test
    fun signingIn_withNoOwnerOrNoCampsites_drawsNothing() {
        var loaded = false
        val drawn = mutableListOf<String>()
        LotteryRepository.drawDueForOwner("", { _, _ -> loaded = true }, { _, _ -> }, { drawn.add(it) })
        assertFalse(loaded)

        LotteryRepository.drawDueForOwner("owner_7", { _, onResult -> onResult(emptyList()) }, { _, _ -> }, { drawn.add(it) })
        assertTrue(drawn.isEmpty())
    }

    @Test
    fun canForceDraw_onlyFromOpening_withEntrants_andOnce() {
        fun lottery(waiting: List<String>) = Lottery("lot1", "camp1", 1_000L, 2_000L, waiting, numberOfWinners = 1)

        assertFalse(lottery(listOf("amy")).canForceDraw(999L))
        assertTrue(lottery(listOf("amy")).canForceDraw(1_000L))
        assertTrue(lottery(listOf("amy")).canForceDraw(9_000L))
        assertFalse(lottery(emptyList()).canForceDraw(1_500L))
        assertFalse(lottery(listOf("amy")).apply { forceDraw(1_500L) }.canForceDraw(1_600L))
    }
}
