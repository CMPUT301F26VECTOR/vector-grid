package com.example.project_halfway

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the map of campsites near the entrant (WOW factor: Map view). The
 * permission, the position and the map are replaced, so no location is used.
 */
@RunWith(AndroidJUnit4::class)
class CampsiteMapScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val banff = LocationResult.Found(51.1784, -115.5708)
    private val opened = mutableListOf<String>()
    private var left = 0
    private var asked = 0
    private var looked = 0
    private var stopped = 0

    private fun campsite(id: String, latitude: Double, longitude: Double) = CampsiteModel(
        campsiteName = "Site $id", campgroundName = "", location = "Alberta", longitude = longitude, latitude = latitude,
        occupancy = 4, description = "", imageUrl = "", id = id
    )

    private val campsites = listOf(
        campsite("jasper", 52.8507, -118.0770), campsite("banff", 51.1913, -115.5367), campsite("nopin", 0.0, 0.0)
    )

    private fun show(
        allowed: Boolean = true, allowsWhenAsked: Boolean = false, results: List<LocationResult> = listOf(banff),
        startRadius: Int = 100, loading: Boolean = false, loadError: String = ""
    ) {
        var now = allowed
        composeRule.setContent {
            var radius by remember { mutableStateOf(startRadius) }
            CampsiteMapScreen(
                campsites = if (loading) emptyList() else campsites,
                onBackClick = { left++ },
                onCampsiteClick = { opened.add(it.getId()) },
                radiusKm = radius,
                onRadiusChange = { radius = it },
                loading = loading,
                loadError = loadError,
                locationAllowed = { now },
                askForLocation = { onAnswer -> asked++; now = allowsWhenAsked; onAnswer(now) },
                findLocation = { onResult -> onResult(results[minOf(looked, results.size - 1)]); looked++; { stopped++ } },
                map = { _, _, nearby, _ -> Text("map with ${nearby.size} pins", modifier = Modifier.testTag("fake_map")) }
            )
        }
    }

    private fun countIs(text: String) = composeRule.onNodeWithTag("nearby_count").assertTextEquals(text)

    private fun messageIs(text: String) = composeRule.onNodeWithTag("map_message").assertTextEquals(text)

    private fun click(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()

    private fun press(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    @Test
    fun nearbyCampsitesAreOnTheMapAndInTheList() {
        show()
        countIs("1 campsite within 100 km")
        composeRule.onNodeWithTag("fake_map").assertTextEquals("map with 1 pins")
        composeRule.onNodeWithText("2.8 km away").assertIsDisplayed()
        composeRule.onNodeWithTag("nearby_jasper").assertDoesNotExist()
        composeRule.onNodeWithTag("nearby_without_location").assertTextEquals("1 campsite has no map location.")
        composeRule.runOnIdle { assertEquals(0, asked) }
    }

    @Test
    fun aLargerRadiusFindsMore_andASmallerOneNone() {
        show()
        click("radius_1000")
        countIs("2 campsites within 1000 km")
        composeRule.onNodeWithTag("fake_map").assertTextEquals("map with 2 pins")
        composeRule.onNodeWithTag("nearby_jasper").assertExists()
        click("radius_10")
        countIs("1 campsite within 10 km")
    }

    @Test
    fun nothingInRange_saysSo() {
        show(results = listOf(LocationResult.Found(37.42, -122.08)))
        countIs("No campsites within 100 km. Try a larger radius.")
    }

    @Test
    fun pressingACampsiteOpensIt() {
        show()
        press("nearby_banff")
        composeRule.runOnIdle { assertEquals(listOf("banff"), opened) }
    }

    @Test
    fun thePermissionIsAskedForOnce_andAllowingItShowsTheMap() {
        show(allowed = false, allowsWhenAsked = true)
        countIs("1 campsite within 100 km")
        composeRule.runOnIdle { assertEquals(1, asked) }
    }

    @Test
    fun refusingExplainsWhy_andCanBeTriedAgain() {
        show(allowed = false)
        messageIs(LOCATION_NEEDED)
        composeRule.onNodeWithTag("map_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("fake_map").assertDoesNotExist()
        press("map_allow")
        composeRule.runOnIdle { assertEquals(2, asked); assertEquals(0, looked) }
    }

    @Test
    fun locationTurnedOff_canBeRetried() {
        show(results = listOf(LocationResult.TurnedOff, banff))
        messageIs(LOCATION_OFF)
        press("map_retry")
        countIs("1 campsite within 100 km")
    }

    @Test
    fun aPositionThatIsNotFound_canBeRetried() {
        show(results = listOf(LocationResult.NotFound, banff))
        messageIs(LOCATION_NOT_FOUND)
        press("map_retry")
        countIs("1 campsite within 100 km")
    }

    @Test
    fun findMeAgainLooksAgain_andStopsTheFirstSearch() {
        show()
        press("map_find_again")
        composeRule.runOnIdle { assertEquals(2, looked); assertEquals(1, stopped) }
    }

    @Test
    fun loadingAndErrorsAreNotCalledEmpty() {
        show(loading = true)
        countIs("Loading campsites...")
    }

    @Test
    fun aLoadingErrorIsShown() {
        show(loadError = "Could not load campsites.")
        countIs("Could not load campsites.")
    }

    @Test
    fun theBackArrowLeaves() {
        show()
        press("back_button")
        composeRule.runOnIdle { assertEquals(1, left) }
    }

    @Test
    fun browseHasAMapViewButton() {
        composeRule.setContent { BrowseCampsitesScreenUI(loadCampsites = { _, onResult -> onResult(emptyList()) }) }
        composeRule.onNodeWithTag("open_map_view").assertIsDisplayed()
    }
}
