package com.example.project_halfway

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A campsite and how far it is from the entrant (WOW factor: Map view).
 *
 * Outstanding issues: none known.
 *
 * @property campsite the campsite
 * @property distanceKm how far it is, in kilometres
 */
data class NearbyCampsite(val campsite: CampsiteModel, val distanceKm: Double)

/**
 * Finds the campsites near a position (WOW factor: Map view). It has no Android or
 * Firestore code, so it is unit tested.
 *
 * Outstanding issues: distances are straight lines, not driving distances.
 */
object NearbyCampsites {

    /** The radiuses the entrant can choose, in kilometres. */
    val RADIUS_CHOICES_KM = listOf(10, 25, 50, 100, 250, 500, 1000)

    /** The radius the map starts with, in kilometres. */
    const val DEFAULT_RADIUS_KM = 100

    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * The straight-line distance between two positions (the haversine formula).
     *
     * @param fromLatitude the first position's latitude
     * @param fromLongitude the first position's longitude
     * @param toLatitude the second position's latitude
     * @param toLongitude the second position's longitude
     * @return the distance in kilometres
     */
    fun distanceKm(fromLatitude: Double, fromLongitude: Double, toLatitude: Double, toLongitude: Double): Double {
        val latitudeHalf = Math.toRadians(toLatitude - fromLatitude) / 2
        val longitudeHalf = Math.toRadians(toLongitude - fromLongitude) / 2
        val h = sin(latitudeHalf).pow(2) +
            cos(Math.toRadians(fromLatitude)) * cos(Math.toRadians(toLatitude)) * sin(longitudeHalf).pow(2)
        // min guards against rounding to just over 1 for opposite sides of the earth
        return 2 * EARTH_RADIUS_KM * asin(min(1.0, sqrt(h)))
    }

    /**
     * Keeps the campsites inside the radius, nearest first. A campsite exactly on the
     * radius is kept, and one with no map location is left out.
     *
     * @param campsites every campsite
     * @param latitude the entrant's latitude
     * @param longitude the entrant's longitude
     * @param radiusKm the radius in kilometres
     * @return the campsites inside it, with their distances
     */
    fun within(
        campsites: List<CampsiteModel>,
        latitude: Double,
        longitude: Double,
        radiusKm: Double
    ): List<NearbyCampsite> = campsites
        .filter { it.hasMapLocation() }
        .map { NearbyCampsite(it, distanceKm(latitude, longitude, it.getLatitude(), it.getLongitude())) }
        .filter { it.distanceKm <= radiusKm }
        .sortedBy { it.distanceKm }

    /**
     * Counts the campsites that can't be on the map.
     *
     * @param campsites every campsite
     * @return how many have no map location
     */
    fun withoutLocation(campsites: List<CampsiteModel>): Int = campsites.count { !it.hasMapLocation() }

    /**
     * A distance as text.
     *
     * @param km the distance in kilometres
     * @return e.g. "Less than 1 km away", "4.2 km away" or "128 km away"
     */
    fun distanceText(km: Double): String = when {
        km < 1.0 -> "Less than 1 km away"
        km < 10.0 -> String.format(Locale.US, "%.1f km away", km)
        else -> String.format(Locale.US, "%.0f km away", km)
    }

    /**
     * How many campsites were found, as text.
     *
     * @param count how many are inside the radius
     * @param radiusKm the radius in kilometres
     * @return e.g. "4 campsites within 100 km"
     */
    fun countText(count: Int, radiusKm: Int): String = when (count) {
        0 -> "No campsites within $radiusKm km. Try a larger radius."
        1 -> "1 campsite within $radiusKm km"
        else -> "$count campsites within $radiusKm km"
    }
}
