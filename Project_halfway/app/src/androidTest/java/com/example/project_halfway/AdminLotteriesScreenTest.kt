package com.example.project_halfway

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

/**
 * UI tests for the admin drawing a lottery now (US 02.05.01). Loading and
 * drawing are replaced, so no Firestore is used.
 */
@RunWith(AndroidJUnit4::class)
class AdminLotteriesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val oneDay = 24 * 60 * 60 * 1000L
    private val now = System.currentTimeMillis()
    private val names = mapOf("camp1" to "Site 56A")

    private fun lottery(
        id: String,
        waiting: List<String> = listOf("ent_amy", "ent_ben", "ent_cho"),
        start: Long = now - oneDay,
        end: Long = now + oneDay
    ) = Lottery(id, "camp1", start, end, waiting, numberOfWinners = 1, name = "Lottery $id")

    private val drawnIds = mutableListOf<String>()

    private fun show(worked: Boolean = true, finishes: Boolean = true) {
        var current = lottery("lot1")
        composeRule.setContent {
            AdminLotteriesScreen(
                load = { onResult, _ -> onResult(listOf(current), names) },
                drawNow = { id, onDone ->
                    drawnIds.add(id)
                    if (worked) current = lottery("lot1").apply { forceDraw(now, Random(1)) }
                    if (finishes) onDone(worked)
                }
            )
        }
    }

    private fun click(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    @Test
    fun drawing_asksFirst_thenShowsTheResult() {
        show()
        click("admin_draw_lot1")
        composeRule.runOnIdle { assertTrue(drawnIds.isEmpty()) }

        click("admin_draw_confirm")
        composeRule.onNodeWithTag("admin_lottery_message").assertTextEquals("Winners drawn")
        composeRule.onNodeWithText("Status: Drawn, 1 winner").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_draw_lot1").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf("lot1"), drawnIds) }
    }

    @Test
    fun cancelling_drawsNothing() {
        show()
        click("admin_draw_lot1")
        click("admin_draw_cancel")
        composeRule.onNodeWithTag("admin_draw_confirm").assertDoesNotExist()
        composeRule.runOnIdle { assertTrue(drawnIds.isEmpty()) }
    }

    @Test
    fun aFailedDraw_isReportedAndCanBeTriedAgain() {
        show(worked = false)
        click("admin_draw_lot1")
        click("admin_draw_confirm")
        composeRule.onNodeWithTag("admin_lottery_message").assertTextEquals("Could not draw, please try again.")
        click("admin_draw_lot1")
        click("admin_draw_confirm")
        composeRule.runOnIdle { assertEquals(2, drawnIds.size) }
    }

    @Test
    fun whileDrawing_itCantBePressedAgain() {
        show(finishes = false)
        click("admin_draw_lot1")
        click("admin_draw_confirm")
        click("admin_draw_lot1")
        composeRule.onNodeWithTag("admin_draw_confirm").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, drawnIds.size) }
    }

    @Test
    fun onlyLotteriesThatCanBeDrawnHaveTheButton() {
        composeRule.setContent {
            AdminLotteriesList(
                lotteries = listOf(
                    lottery("open"),
                    lottery("closed", start = now - 3 * oneDay, end = now - oneDay),
                    lottery("empty", waiting = emptyList()),
                    lottery("early", start = now + oneDay, end = now + 2 * oneDay),
                    lottery("drawn").apply { forceDraw(now, Random(1)) }
                ),
                campsiteNames = names,
                now = now
            )
        }
        composeRule.onNodeWithTag("admin_draw_open").assertExists()
        composeRule.onNodeWithTag("admin_draw_closed").assertExists()
        for (id in listOf("empty", "early", "drawn")) composeRule.onNodeWithTag("admin_draw_$id").assertDoesNotExist()
    }

    @Test
    fun noLotteries_saysSo() {
        composeRule.setContent { AdminLotteriesScreen(load = { onResult, _ -> onResult(emptyList(), emptyMap()) }) }
        composeRule.onNodeWithTag("admin_lottery_empty").assertIsDisplayed()
    }

    @Test
    fun aLoadingError_isShown() {
        composeRule.setContent { AdminLotteriesScreen(load = { _, onError -> onError("Could not load lotteries") }) }
        composeRule.onNodeWithTag("admin_lottery_message").assertTextEquals("Could not load lotteries")
    }

    @Test
    fun theAdminHomeHasALotteriesCard() {
        composeRule.setContent { AdminHomeScreen() }
        composeRule.onNodeWithTag("admin_lotteries_card").performScrollTo().assertIsDisplayed()
    }
}
