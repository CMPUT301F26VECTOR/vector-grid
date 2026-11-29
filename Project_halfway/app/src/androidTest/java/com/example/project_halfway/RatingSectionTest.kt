package com.example.project_halfway

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for rating a campsite after a stay (US 01.13.01). Loading and saving are replaced. */
@RunWith(AndroidJUnit4::class)
class RatingSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val saved = mutableListOf<Int>()
    private var reloaded = 0
    private val stayId = "stay_" + System.nanoTime()

    private fun show(daysAgo: Long = 2, entrantId: String = "amy", worked: Boolean = true) = composeRule.setContent {
        val end = LocalDate.now().minusDays(daysAgo).toString()
        RatingSection(
            campsiteId = "camp1",
            onRated = { reloaded++ },
            entrantId = entrantId,
            loadReservations = { _, onResult ->
                onResult(listOf(Reservation(stayId, entrantId, "lot1", "camp1", "2020-01-01", end, 1L)))
            },
            save = { _, stars, onDone -> saved.add(stars); onDone(worked) }
        )
    }

    @Test
    fun aPastGuestCanGiveStars() {
        show()
        composeRule.onNodeWithTag("rating_submit").assertIsNotEnabled()
        composeRule.onNodeWithTag("rating_star_4").performClick()
        composeRule.onNodeWithTag("rating_submit").performClick()
        composeRule.onNodeWithTag("rating_message").assertTextEquals("Thanks for your rating!")
        composeRule.onNodeWithTag("rating_submit").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf(4), saved); assertEquals(1, reloaded) }
    }

    @Test
    fun aFailedRatingCanBeTriedAgain() {
        show(worked = false)
        composeRule.onNodeWithTag("rating_star_5").performClick()
        composeRule.onNodeWithTag("rating_submit").performClick()
        composeRule.onNodeWithTag("rating_message").assertTextEquals("Could not save your rating, please try again.")
        composeRule.onNodeWithTag("rating_submit").assertIsEnabled()
        composeRule.runOnIdle { assertEquals(0, reloaded) }
    }

    @Test
    fun aStayThatIsNotOverCantBeRated() {
        show(daysAgo = 0)
        composeRule.onNodeWithTag("rating_submit").assertDoesNotExist()
    }

    @Test
    fun nobodySignedInCantRate() {
        show(entrantId = "")
        composeRule.onNodeWithTag("rating_submit").assertDoesNotExist()
    }
}
