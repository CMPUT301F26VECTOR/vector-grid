package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for who may rate a campsite (US 01.13.01) and for keeping ratings when it is edited. */
class RatingRepositoryTest {

    private fun stay(id: String, end: String, campsite: String = "camp1", status: String = Reservation.STATUS_ACTIVE) =
        Reservation(id, "amy", "lot_$id", campsite, "2026-01-01", end, 1L, status)

    private fun toRate(vararg stays: Reservation, rated: Set<String> = emptySet()) =
        RatingRepository.stayToRate(stays.toList(), "camp1", "2026-11-29", rated)?.id

    @Test
    fun onlyAPastStayAtThisCampsiteCanBeRated() {
        assertEquals("past", toRate(stay("past", "2026-11-28")))
        assertNull(toRate(stay("today", "2026-11-29")))
        assertNull(toRate(stay("elsewhere", "2026-11-01", campsite = "camp2")))
        assertNull(toRate(stay("cancelled", "2026-11-01", status = Reservation.STATUS_CANCELLED)))
        assertNull(toRate(stay("rejected", "2026-11-01", status = Reservation.STATUS_REJECTED)))
        assertNull(toRate())
    }

    @Test
    fun eachStayIsRatedOnce_latestFirst() {
        val old = stay("old", "2026-05-01")
        val recent = stay("recent", "2026-10-01")
        assertEquals("recent", toRate(old, recent))
        assertEquals("old", toRate(old, recent, rated = setOf("recent")))
        assertNull(toRate(old, recent, rated = setOf("recent", "old")))
    }

    @Test
    fun editingASavedCampsiteLeavesItsRatingsAlone() {
        fun campsite(id: String) = CampsiteModel(
            campsiteName = "Site 12", campgroundName = "", location = "", longitude = 0.0, latitude = 0.0,
            occupancy = 4, description = "", imageUrl = "", id = id, ratings = listOf(4.0)
        )
        assertTrue("ratings" in CampsiteRepository.fieldsToSave(campsite("")))
        assertFalse("ratings" in CampsiteRepository.fieldsToSave(campsite("c1")))
        assertTrue("campsiteName" in CampsiteRepository.fieldsToSave(campsite("c1")))
    }
}
