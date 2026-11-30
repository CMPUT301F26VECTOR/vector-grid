package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for finding the campsites near the entrant (WOW factor: Map view). */
class NearbyCampsitesTest {

    private val banffLat = 51.1784
    private val banffLon = -115.5708

    private fun campsite(id: String, latitude: Double, longitude: Double) = CampsiteModel(
        campsiteName = "Site $id", campgroundName = "", location = "Alberta", longitude = longitude, latitude = latitude,
        occupancy = 4, description = "", imageUrl = "", id = id
    )

    private val banff = campsite("banff", 51.1913, -115.5367)
    private val jasper = campsite("jasper", 52.8507, -118.0770)
    private val waterton = campsite("waterton", 49.0491, -113.9089)
    private val noPin = campsite("nopin", 0.0, 0.0)
    private val all = listOf(jasper, noPin, waterton, banff)

    private fun idsWithin(km: Double) = NearbyCampsites.within(all, banffLat, banffLon, km).map { it.campsite.getId() }

    @Test
    fun knownDistancesAreRight() {
        assertEquals(0.0, NearbyCampsites.distanceKm(banffLat, banffLon, banffLat, banffLon), 0.0001)
        // one degree of latitude is about 111.2 km everywhere
        assertEquals(111.19, NearbyCampsites.distanceKm(51.0, -115.0, 52.0, -115.0), 0.1)
        // Edmonton to Calgary is about 281 km in a straight line
        assertEquals(281.0, NearbyCampsites.distanceKm(53.5461, -113.4938, 51.0447, -114.0719), 2.0)
        // opposite sides of the earth, and across the date line
        assertEquals(20015.0, NearbyCampsites.distanceKm(0.0, 0.0, 0.0, 180.0), 1.0)
        assertEquals(222.4, NearbyCampsites.distanceKm(0.0, 179.0, 0.0, -179.0), 0.2)
    }

    @Test
    fun distanceIsTheSameBothWays() {
        assertEquals(
            NearbyCampsites.distanceKm(banffLat, banffLon, 52.8507, -118.0770),
            NearbyCampsites.distanceKm(52.8507, -118.0770, banffLat, banffLon), 0.0001
        )
    }

    @Test
    fun onlyCampsitesInsideTheRadiusAreKept_nearestFirst() {
        assertEquals(listOf("banff"), idsWithin(10.0))
        assertEquals(listOf("banff", "jasper", "waterton"), idsWithin(1000.0))
        assertTrue(idsWithin(1.0).isEmpty())
    }

    @Test
    fun aCampsiteExactlyOnTheRadiusIsKept() {
        val exact = NearbyCampsites.distanceKm(banffLat, banffLon, 52.8507, -118.0770)
        assertTrue("jasper" in idsWithin(exact))
        assertTrue("jasper" !in idsWithin(exact - 0.001))
    }

    @Test
    fun campsitesWithNoPinAreLeftOutAndCounted() {
        assertTrue("nopin" !in idsWithin(20_000.0))
        assertEquals(1, NearbyCampsites.withoutLocation(all))
        assertTrue(NearbyCampsites.within(emptyList(), banffLat, banffLon, 100.0).isEmpty())
    }

    @Test
    fun distancesAndCountsReadWell() {
        assertEquals("Less than 1 km away", NearbyCampsites.distanceText(0.4))
        assertEquals("4.2 km away", NearbyCampsites.distanceText(4.21))
        assertEquals("128 km away", NearbyCampsites.distanceText(128.3))
        assertEquals("No campsites within 10 km. Try a larger radius.", NearbyCampsites.countText(0, 10))
        assertEquals("1 campsite within 25 km", NearbyCampsites.countText(1, 25))
        assertEquals("4 campsites within 100 km", NearbyCampsites.countText(4, 100))
    }

    @Test
    fun theDefaultRadiusIsOneOfTheChoices() {
        assertTrue(NearbyCampsites.DEFAULT_RADIUS_KM in NearbyCampsites.RADIUS_CHOICES_KM)
        assertEquals(NearbyCampsites.RADIUS_CHOICES_KM.sorted(), NearbyCampsites.RADIUS_CHOICES_KM)
    }
}
