package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for searching, filtering and the results list on Browse Campsites
 * (US 01.01.01, 01.01.02, 01.01.03). The campsites are given to the screen, so
 * no Firestore is used. Filtering by dates is unit tested in CampSearchTest.
 */
@RunWith(AndroidJUnit4::class)
class BrowseSearchAndFilterTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun campsite(id: String, name: String, campground: String, location: String, guests: Int) = CampsiteModel(
        campsiteName = name, campgroundName = campground, location = location,
        longitude = -115.57, latitude = 51.18, occupancy = guests, description = "", imageUrl = "", id = id
    )

    private val banff = campsite("c1", "Site 12", "Tunnel Mountain", "Banff, Alberta", 4)
    private val jasper = campsite("c2", "Site 56A", "Whistlers", "Jasper, Alberta", 8)
    private val lake = campsite("c3", "Lakeside Loop", "Two Jack", "Banff, Alberta", 6)

    private fun show(found: List<CampsiteModel> = listOf(banff, jasper, lake)) {
        composeRule.setContent {
            BrowseCampsitesScreenUI(
                loadCampsites = { _, onResult -> onResult(found) },
                loadLottery = { _, onResult -> onResult(null) }
            )
        }
    }

    private fun search(text: String) =
        composeRule.onNode(hasSetTextAction()).performTextInput(text)

    private fun openFilters() = composeRule.onNodeWithContentDescription("Filter campsites").performClick()

    private fun typeIn(hint: String, text: String) =
        composeRule.onNode(hasSetTextAction() and hasText(hint)).performScrollTo().performTextInput(text)

    private fun apply() = composeRule.onNodeWithText("Apply Filters").performScrollTo().performClick()

    private fun shows(name: String) = composeRule.onNodeWithText(name).assertIsDisplayed()

    private fun hides(name: String) = composeRule.onNodeWithText(name).assertDoesNotExist()

    @Test
    fun withNoSearch_everyCampsiteIsListedAndCounted() {
        show()
        shows("3 campsites")
        shows("Site 12"); shows("Site 56A"); shows("Lakeside Loop")
    }

    @Test
    fun searchingByName_keepsOnlyTheMatch() {
        show()
        search("lakeside")
        shows("1 campsite"); shows("Lakeside Loop"); hides("Site 12"); hides("Site 56A")
    }

    @Test
    fun searchingByCampground_keepsOnlyTheMatch() {
        show()
        search("WHISTLERS")
        shows("Site 56A"); hides("Site 12")
    }

    @Test
    fun searchingByLocation_keepsEveryMatch() {
        show()
        search("Banff")
        shows("2 campsites"); shows("Site 12"); shows("Lakeside Loop"); hides("Site 56A")
    }

    @Test
    fun aSearchWithNoMatch_saysSo() {
        show()
        search("Waterton")
        shows("No campsites found")
    }

    @Test
    fun filteringByLocation_keepsOnlyThatLocation() {
        show()
        openFilters()
        typeIn("Search by location", "Jasper")
        apply()
        shows("1 campsite"); shows("Site 56A"); hides("Site 12")
    }

    @Test
    fun filteringByGuests_includesACampsiteThatFitsExactly() {
        show()
        openFilters()
        typeIn("Number of guests", "6")
        apply()
        shows("2 campsites"); shows("Site 56A"); shows("Lakeside Loop"); hides("Site 12")
    }

    @Test
    fun searchAndFiltersWorkTogether() {
        show()
        search("Banff")
        openFilters()
        typeIn("Number of guests", "5")
        apply()
        shows("1 campsite"); shows("Lakeside Loop")
    }

    @Test
    fun zeroGuests_cantBeApplied() {
        show()
        openFilters()
        typeIn("Number of guests", "0")
        composeRule.onNodeWithText("Apply Filters").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun clearingFilters_bringsEveryCampsiteBack() {
        show()
        openFilters()
        typeIn("Search by location", "Jasper")
        apply()
        openFilters()
        composeRule.onNodeWithText("Clear Filters").performScrollTo().performClick()
        composeRule.onNodeWithText("Apply Filters").performScrollTo().assertIsEnabled()
        apply()
        shows("3 campsites")
    }

    @Test
    fun leavingTheFilters_changesNothing() {
        show()
        openFilters()
        typeIn("Search by location", "Jasper")
        composeRule.onNodeWithTag("back_button").performClick()
        shows("3 campsites")
    }

    @Test
    fun aLoadingError_isShown() {
        composeRule.setContent {
            BrowseCampsitesScreenUI(loadCampsites = { onFailure, _ -> onFailure("offline") })
        }
        shows("Could not load campsites. Check your connection and try again.")
    }

    @Test
    fun theBackArrowLeavesBrowse() {
        var left = false
        composeRule.setContent {
            BrowseCampsitesScreenUI(onBackClick = { left = true }, loadCampsites = { _, onResult -> onResult(emptyList()) })
        }
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.runOnIdle { assertTrue(left) }
    }
}
