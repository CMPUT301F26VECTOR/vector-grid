package com.example.project_halfway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Admin screen that lists every lottery and lets the admin draw one now
 * (US 02.05.01). Draws normally happen on their own after registration closes
 * (LotteryRepository.drawDueForOwner and drawIfDue); this is for showing a draw
 * in a demo, or for a lottery whose owner hasn't opened the app.
 *
 * Draw now shows once registration has opened, somebody has joined and nothing
 * is drawn. It asks first, then runs the same random draw as always: the same
 * records and notifications, in one transaction, once only. If registration is
 * still open it closes at that moment, so nobody can join afterwards. Only
 * accounts with role "admin" get here (AdminAccess).
 *
 * To show the draw in a demo:
 * 1. Beforehand, make a lottery with registration open and a booking period,
 *    with more entrants on the waitlist than winners.
 * 2. Keep an entrant's phone on the entrant home, with notifications allowed.
 * 3. A teammate signed in as the admin, off-screen: Lotteries > Draw now > Draw.
 * 4. The winner opens My Reservations & Entries > Lottery to reserve dates.
 *
 * Outstanding issues: none known.
 *
 * @param toback called to return to the admin home
 * @param load loads the lotteries and campsite names; Firestore by default, replaced in tests
 * @param drawNow draws one lottery and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun AdminLotteriesScreen(
    toback: () -> Unit = {},
    load: ((List<Lottery>, Map<String, String>) -> Unit, (String) -> Unit) -> Unit = AdminLotteryRepository::getAll,
    drawNow: (String, (Boolean) -> Unit) -> Unit = AdminLotteryRepository::drawNow
) {
    var lotteries by remember { mutableStateOf(listOf<Lottery>()) }
    var names by remember { mutableStateOf(mapOf<String, String>()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    // true until Firestore answers, so one press makes one draw
    var drawing by remember { mutableStateOf(false) }

    fun reload() {
        load(
            { found, campsiteNames -> lotteries = found; names = campsiteNames; loading = false },
            { error -> message = error; loading = false }
        )
    }

    LaunchedEffect(Unit) { reload() }

    AdminScreen(title = "Lotteries", toback = toback) {
        if (loading) {
            AdminMessage("Loading lotteries...")
        } else {
            AdminLotteriesList(
                lotteries = lotteries,
                campsiteNames = names,
                message = message,
                drawing = drawing,
                onDraw = { lottery ->
                    if (!drawing) {
                        drawing = true
                        message = "Drawing..."
                        drawNow(lottery.id) { worked ->
                            drawing = false
                            message = if (worked) "Winners drawn" else "Could not draw, please try again."
                            reload()
                        }
                    }
                }
            )
        }
    }
}

/**
 * Only draws the list, so tests can use fake data.
 *
 * @param lotteries the lotteries, in the order to show them
 * @param campsiteNames campsite id to name
 * @param message shown above the list, or "" for none
 * @param drawing true while a draw is being saved; turns the buttons off
 * @param onDraw called with a lottery after the admin confirms
 * @param now the current time in milliseconds; tests pass a fixed time
 */
@Composable
fun AdminLotteriesList(
    lotteries: List<Lottery>,
    campsiteNames: Map<String, String>,
    message: String = "",
    drawing: Boolean = false,
    onDraw: (Lottery) -> Unit = {},
    now: Long = System.currentTimeMillis()
) {
    // The lottery whose confirmation is open, or null
    var confirming by remember { mutableStateOf<Lottery?>(null) }

    val chosen = confirming
    if (chosen != null) {
        DrawNowDialog(
            stillOpen = chosen.isActive(now),
            onConfirm = { confirming = null; onDraw(chosen) },
            onDismiss = { confirming = null }
        )
    }

    Column {
        if (message.isNotEmpty()) {
            AdminMessage(message, modifier = Modifier.testTag("admin_lottery_message"))
        }
        if (lotteries.isEmpty()) {
            AdminMessage("No lotteries yet", modifier = Modifier.testTag("admin_lottery_empty"))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(lotteries) { lottery ->
                AdminCard(modifier = Modifier.testTag("admin_lottery_${lottery.id}")) {
                    val campsites = lottery.campsiteIds.joinToString(", ") { campsiteNames[it] ?: "Campsite" }
                    AdminCardTitle(lottery.name.ifBlank { campsites })
                    if (lottery.name.isNotBlank()) AdminCardLine("Campsites: $campsites")
                    AdminCardLine("Registration: ${lotteryLabel(lottery)}")
                    AdminCardLine("On waitlist: ${lottery.getWaitingListSize()}, winners to draw: ${lottery.numberOfWinners}")
                    AdminCardLine("Status: ${lotteryStatus(lottery, now)}")

                    if (lottery.canForceDraw(now)) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { confirming = lottery },
                            enabled = !drawing,
                            colors = greenButtonColors(),
                            modifier = Modifier.fillMaxWidth().testTag("admin_draw_${lottery.id}")
                        ) { Text("Draw now") }
                    }
                }
            }
        }
    }
}

/**
 * A lottery's status for the admin's list.
 *
 * @param lottery the lottery
 * @param now the current time in milliseconds
 * @return e.g. "Registration open" or "Drawn, 2 winners"
 */
fun lotteryStatus(lottery: Lottery, now: Long): String = when {
    lottery.isDrawn && lottery.winners.size == 1 -> "Drawn, 1 winner"
    lottery.isDrawn -> "Drawn, ${lottery.winners.size} winners"
    now < lottery.startDate -> "Registration not open yet"
    lottery.isActive(now) -> "Registration open"
    else -> "Closed, waiting for the draw"
}

// Asks before drawing, since it can't be undone
@Composable
private fun DrawNowDialog(stillOpen: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val closing = if (stillOpen) "Registration closes now. " else ""
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw winners now?") },
        text = { Text("${closing}Everyone on the waitlist is told their result. This can't be undone.") },
        confirmButton = {
            Button(onClick = onConfirm, colors = greenButtonColors(), modifier = Modifier.testTag("admin_draw_confirm")) {
                Text("Draw")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss, colors = greenOutlinedButtonColors(), modifier = Modifier.testTag("admin_draw_cancel")) {
                Text("Cancel")
            }
        },
        containerColor = Color.White,
        titleContentColor = Color.DarkGray,
        textContentColor = Color.DarkGray
    )
}
