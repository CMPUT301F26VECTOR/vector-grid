package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the lists an admin looks after (AllCampsites, AllEntrants,
 * AllOwners) and for an owner's own campsites.
 */
class ModelListsTest {

    private fun campsite(name: String) = CampsiteModel(
        campsiteName = name, campgroundName = "Whistlers", location = "Jasper, Alberta",
        longitude = 0.0, latitude = 0.0, occupancy = 6, description = "", imageUrl = ""
    )

    @Test
    fun campsitesStartEmpty_andKeepTheirOrder() {
        val all = AllCampsites()
        assertTrue(all.allCampsites.isEmpty())
        all.addCampsite(campsite("Site 12"))
        all.addCampsite(campsite("Site 56A"))
        assertEquals(listOf("Site 12", "Site 56A"), all.allCampsites.map { it.getCampsiteName() })
    }

    @Test
    fun addedEntrantsAreListed() {
        val all = AllEntrants()
        val amy = EntrantProfile("Amy Lee", "amy@example.com", "7805550142", "", "ent_amy", "")
        all.addProfile(amy)
        assertEquals(listOf(amy), all.profiles)
    }

    @Test
    fun addedOwnersAreListed() {
        val all = AllOwners()
        val olive = Owner("Olive Grant", "olive@example.com", "", "own_olive")
        all.addOwner(olive)
        assertEquals(listOf(olive), all.allOwners)
    }

    @Test
    fun anOwnersCampsitesAreTheirOwn() {
        val olive = Owner("Olive Grant", "olive@example.com", "", "own_olive")
        val raj = Owner("Raj Patel", "raj@example.com", "", "own_raj")
        olive.addCampsite(campsite("Site 12"))
        assertEquals(listOf("Site 12"), olive.campsites.map { it.getCampsiteName() })
        assertTrue(raj.campsites.isEmpty())
    }

    @Test
    fun campsiteRules_useTheOwnersOrTheDefault() {
        assertEquals("", campsite("Site 12").getFinalRules())
        assertEquals(DEFAULT_CAMPSITE_RULES, campsite("Site 12").getRules())
        val own = CampsiteModel(
            campsiteName = "Site 1", campgroundName = "", location = "", longitude = 0.0, latitude = 0.0,
            occupancy = 1, description = "", imageUrl = "", rules = "No fires"
        )
        assertEquals("No fires", own.getFinalRules())
        assertEquals("No fires", own.getRules())
    }

    @Test
    fun calendarDates_areReadInUtc() {
        assertEquals("1970-01-01", CampsiteForm.millisToDate(0L))
        assertEquals("1970-01-01", CampsiteForm.millisToDate(86_399_999L))
        assertEquals("1970-01-02", CampsiteForm.millisToDate(86_400_000L))
    }
}
