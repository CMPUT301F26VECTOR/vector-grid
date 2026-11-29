package com.example.project_halfway

import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.Instant
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.pm.ApplicationInfo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

// The owner's Winners / Waitlist screen for one campsite's lottery
// (mockup Owner screen 6).
// US 02.05.01 - winners are drawn automatically once registration closes
// US 02.09.01 - the owner sees who joined the waitlist
//
// In debug builds the WINNERS tab also has a Draw now button, so a teammate can
// force the draw off-screen during the demo. Release builds don't show it.
//
// LotteryEntrantsScreen talks to Firestore, LotteryEntrantsList is just the
// looks (split up so LotteryEntrantsList can be tested without Firebase, the
// same way LotterySection and LotteryButton are split).
//
// The owner can pick any of the campsite's lotteries (LotteryPicker); the
// newest one shows first.
//
// Outstanding issues: the automatic draw waits until this screen is opened
// after registration closes; there is no server timer.

/**
 * Loads every lottery for a campsite and shows the newest one first; when the
 * campsite has more than one, the owner can pick which to see (US 02.09.01).
 * Draws the chosen lottery's winners if registration has closed (US 02.05.01),
 * looks up the entrants' names and shows them. Opened from the owner's
 * campsite details (View waitlist and winners).
 *
 * Outstanding issues: the draw waits until this screen is opened.
 *
 * @param campsiteId id of the owner's campsite
 */
@Composable
fun LotteryEntrantsScreen(campsiteId: String) {
    var loading by remember { mutableStateOf(true) }
    // every lottery of this campsite, newest first, and the one being shown
    var lotteries by remember { mutableStateOf(listOf<Lottery>()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var lottery by remember { mutableStateOf<Lottery?>(null) }
    var names by remember { mutableStateOf(mapOf<String, String>()) }

    // Offer status for each winner in the selected lottery (US 01.04.03).
    var offerStatuses by remember { mutableStateOf(mapOf<String, String>()) }

    // The demo's forced draw (US 02.05.01): its message, and a counter that loads again after it
    var drawMessage by remember { mutableStateOf("") }
    var drawing by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val isDebugBuild = LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    LaunchedEffect(campsiteId) {
        LotteryRepository.getLotteriesForCampsite(campsiteId) { found ->
            lotteries = newestFirst(found)
            // start on the newest lottery
            selectedId = lotteries.firstOrNull()?.id
            if (selectedId == null) loading = false
        }
    }


    // Load the selected lottery, entrant names and offer statuses.
    LaunchedEffect(selectedId, reload) {
        val id = selectedId ?: return@LaunchedEffect
        val chosen = lotteries.firstOrNull { it.id == id }
            ?: return@LaunchedEffect

        loading = true
        offerStatuses = emptyMap()

        // US 02.05.01: draw winners when registration has closed.
        LotteryRepository.drawIfDue(chosen.id) { afterDraw ->
            if (selectedId == id) {
                val current = afterDraw ?: chosen
                lottery = current

                LotteryRepository.getEntrantNames(current.waitingList) { found ->
                    if (selectedId == id) {
                        names = found

                        // US 01.04.03: load each winner's offer status.
                        ReservationRepository.getOfferStatusesForLottery(
                            current.id
                        ) { statuses ->
                            if (selectedId == id) {
                                offerStatuses = statuses
                                loading = false
                            }
                        }
                    }
                }
            }
        }
    }


    if (lotteries.isEmpty()) {
        Text(
            if (loading) "Loading lottery..." else "This campsite has no lottery yet.",
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    Column {
        // US 02.09.01: one chip per lottery, so the owner can see any of its waiting lists
        if (lotteries.size > 1) {
            LotteryPicker(
                labels = lotteries.map { lotteryLabel(it) },
                selectedIndex = lotteries.indexOfFirst { it.id == selectedId },
                onPick = { index -> drawMessage = ""; selectedId = lotteries[index].id }
            )
        }

        val current = lottery
        if (loading || current == null) {
            Text("Loading lottery...", modifier = Modifier.padding(16.dp))
        } else {
            LotteryEntrantsList(
                lottery = current,
                waitlistNames = current.waitingList.map { names[it] ?: it },
                winnerNames = current.winners.map { names[it] ?: it },
                isDrawn = current.isDrawn,
                winnerStatuses = current.winners.map { entrantId ->
                    offerStatuses[entrantId]
                        ?: LotteryResultNotification.OFFER_PENDING
                },
                drawMessage = drawMessage,
                onDrawNow = if (isDebugBuild && current.canForceDraw(System.currentTimeMillis())) {
                    {
                        if (!drawing) {
                            drawing = true
                            drawMessage = "Drawing..."
                            LotteryRepository.forceDraw(current.id) { drawn ->
                                drawing = false
                                if (drawn?.isDrawn == true) {
                                    drawMessage = ""
                                    if (selectedId == current.id) reload++
                                } else {
                                    drawMessage = "Could not draw, please try again."
                                }
                            }
                        }
                    }
                } else null
            )

        }
    }
}

/**
 * A row of chips, one per lottery, for choosing which waiting list to show
 * (US 02.09.01). Does not talk to Firestore, so it can be tested on its own.
 *
 * @param labels text for each chip, e.g. "Nov 1 to Nov 21, 2026"
 * @param selectedIndex which chip is selected
 * @param onPick called with the index of the chip the owner taps
 */
@Composable
fun LotteryPicker(labels: List<String>, selectedIndex: Int, onPick: (Int) -> Unit) {
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        Text("Lottery (registration period)", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEachIndexed { index, label ->
                FilterChip(
                    selected = index == selectedIndex,
                    onClick = { onPick(index) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("lottery_chip_$index")
                )
            }
        }
    }
}

/**
 * Puts a campsite's lotteries in order, the one that closes last first.
 *
 * @param lotteries the campsite's lotteries in any order
 * @return the same lotteries, newest first
 */
fun newestFirst(lotteries: List<Lottery>): List<Lottery> = lotteries.sortedByDescending { it.endDate }

/**
 * A short name for a lottery: its registration period, e.g.
 * "Nov 1 to Nov 21, 2026" (US 02.09.01).
 *
 * @param lottery the lottery
 * @param zone the time zone to show the dates in; the phone's by default
 * @return the label for the lottery's chip
 */
fun lotteryLabel(lottery: Lottery, zone: ZoneId = ZoneId.systemDefault()): String {
    val day = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val dayYear = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    val start = Instant.ofEpochMilli(lottery.startDate).atZone(zone)
    val end = Instant.ofEpochMilli(lottery.endDate).atZone(zone)
    return start.format(day) + " to " + end.format(dayYear)
}

/**
 * Shows the WAITLIST and WINNERS tabs from the mockup.
 * Does not talk to Firestore, so it can be tested on its own.
 *
 * @param waitlistNames names of everyone who joined the waitlist
 * @param winnerNames names of the entrants the draw picked
 * @param isDrawn true once the draw has happened
 * @param winnerStatuses each winner's offer status, in the same order
 * @param drawMessage shown under Draw now ("Drawing...", errors), or "" for none
 * @param onDrawNow forces the draw after the owner confirms; null hides the button
 */
@Composable
fun LotteryEntrantsList(
    lottery: Lottery,
    waitlistNames: List<String>,
    winnerNames: List<String>,
    isDrawn: Boolean,
    winnerStatuses: List<String> = emptyList(),
    drawMessage: String = "",
    onDrawNow: (() -> Unit)? = null
) {
    // true while the Draw now confirmation is open
    var confirmDraw by remember { mutableStateOf(false) }

    // which tab is open: false = WAITLIST, true = WINNERS
    var showWinners by remember { mutableStateOf(false) }
    var showSendNotificationScreen by remember { mutableStateOf(false) }

    if (confirmDraw && onDrawNow != null) {
        DrawNowDialog(
            onConfirm = { confirmDraw = false; onDrawNow() },
            onDismiss = { confirmDraw = false }
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {

        Row {
            TabButton("WAITLIST", selected = !showWinners, tag = "waitlist_tab") { showWinners = false }
            Spacer(modifier = Modifier.width(8.dp))
            TabButton("WINNERS", selected = showWinners, tag = "winners_tab") { showWinners = true }
        }

        if (showWinners) {
            if (!isDrawn) {
                Text(
                    "Winners are drawn when registration closes.",
                    modifier = Modifier.padding(top = 12.dp).testTag("winners_message")
                )
                if (onDrawNow != null) {
                    Button(
                        onClick = { confirmDraw = true },
                        colors = greenButtonColors(),
                        modifier = Modifier.padding(top = 12.dp).testTag("draw_now_button")
                    ) { Text("Draw now (demo)") }
                }
                if (drawMessage.isNotEmpty()) {
                    Text(drawMessage, modifier = Modifier.padding(top = 8.dp).testTag("draw_now_message"))
                }
            } else if (winnerNames.isEmpty()) {
                Text(
                    "Nobody joined, so there are no winners.",
                    modifier = Modifier.padding(top = 12.dp).testTag("winners_message")
                )
            } else {
                WinnerOfferList(
                    winnerNames = winnerNames,
                    winnerStatuses = winnerStatuses
                )
            }
        } else {
            if(!showSendNotificationScreen) {

                Button(onClick = { showSendNotificationScreen = true }) {
                    Text("Send Notification to Users on Waitlist")
                }

                Text(
                    "People on waitlist: ${waitlistNames.size}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp).testTag("waitlist_count")
                )
                if (waitlistNames.isEmpty()) {
                    Text(
                        "No entrants have joined yet.",
                        modifier = Modifier.testTag("empty_waitlist")
                    )
                } else {
                    NameList(waitlistNames, "waitlist_list")
                }
            }
            else {
                OwnerNotifyEntrantsScreen({ showSendNotificationScreen = false },
                    lottery)
            }

        }
    }
}

/** Asks before forcing the draw, since it closes registration and can't be undone. */
@Composable
private fun DrawNowDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw winners now?") },
        text = { Text("Registration closes now and everyone on the waitlist is told their result. This can't be undone.") },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("draw_now_confirm")) {
                Text("Draw", color = AppGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("draw_now_cancel")) {
                Text("Cancel", color = AppGreen)
            }
        }
    )
}

// A filled green button for the open tab, an outlined one for the other tab
@Composable
private fun TabButton(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xff566C11))
        ) { Text(text) }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.testTag(tag)) { Text(text) }
    }
}

// One line per name
@Composable
private fun NameList(names: List<String>, tag: String) {
    LazyColumn(modifier = Modifier.testTag(tag)) {
        items(names) { name ->
            Text(name, modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}


/**
 * Shows lottery winners and identifies declined offers for the campsite owner (US 01.04.03).
 *
 * @param winnerNames names of the lottery winners
 * @param winnerStatuses offer statuses in the same order
 */
@Composable
private fun WinnerOfferList(
    winnerNames: List<String>,
    winnerStatuses: List<String>
) {
    LazyColumn(modifier = Modifier.testTag("winners_list")) {
        items(winnerNames.size) { index ->
            val name = winnerNames[index]
            val status = winnerStatuses.getOrNull(index)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = name,
                    modifier = Modifier.weight(1f)
                )

                if (status == LotteryResultNotification.OFFER_DECLINED) {
                    Text(
                        text = "Offer declined",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("offer_declined_$index")
                    )
                }
            }
        }
    }
}
