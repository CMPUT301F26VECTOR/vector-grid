package com.example.project_halfway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneId

/**
 * The list of notifications an owner has sent, opened from the owner home screen
 * (US 02.10.02).
 *
 * Adapted from NotificationLogsUI in NotificationLogsUI.kt
 *
 * @param onBack called when the back arrow or "Go Back" is pressed
 * @param ownerId owner's Firestore ID
 * @param loadLogs loads the owner's sent notifications, with a callback for the list and one for an error;
 * replaced in tests
 * @param loadNames loads a map of id to name; replaced in tests
 * @param loadLotteries loads the lotteries the notifications went to; replaced in tests
 */
@Composable
fun OwnerNotificationLogScreen(
    onBack: () -> Unit,
    ownerId: String,
    loadLogs: (String, (List<EntrantNotification>) -> Unit, (String) -> Unit) -> Unit = { id, onResult, onError ->
        NotificationRepository.getSentNotificationsForOwner(onResult = onResult, onError = onError, ownerId = id)
    },
    loadNames: ((Map<String, String>) -> Unit) -> Unit = NotificationRepository::loadNamesForOwner,
    loadLotteries: (List<String>, (Map<String, Lottery?>) -> Unit) -> Unit = LotteryRepository::getByIdsForOwner
) {
    var logs by remember { mutableStateOf<List<EntrantNotification>>(emptyList()) }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var lotteries by remember { mutableStateOf<Map<String, Lottery?>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(ownerId) {
        loadLogs(
            ownerId,
            { messages ->
                logs = messages
                loading = false
                loadLotteries(messages.map { it.lotteryId }) { lotteries = it }
            },
            { error ->
                message = error
                loading = false
            }
        )
        loadNames { names = it }
    }

    OwnerNotificationLogList(
        title = "Your Sent Notifications",
        logs = logs,
        names = names,
        lotteries = lotteries,
        loading = loading,
        message = message,
        onBack = onBack
    )
}

/**
 * The list part of the log screen. Adapted from NotificationLogList in NotificationLogsUI.kt
 *
 * @param title the screen's title
 * @param logs the notifications to show, newest first
 * @param names a map of id to name for users and campsites
 * @param lotteries lottery id to lottery, or null for a deleted one; see lotterySentTo
 * @param loading true while the logs are loading
 * @param message an error message, or ""
 * @param onBack called when the back arrow or "Go Back" is pressed
 */
@Composable
fun OwnerNotificationLogList(
    title: String,
    logs: List<EntrantNotification>,
    names: Map<String, String>,
    lotteries: Map<String, Lottery?>,
    loading: Boolean,
    message: String,
    onBack: () -> Unit
) {
    AdminScreen(title = title, toback = onBack) {
        AdminMessage("${logs.size} total")

        if (loading) {
            AdminMessage("Loading....")
        }
        if (message != "") {
            AdminMessage(message)
        }
        if (!loading && logs.isEmpty() && message == "") {
            AdminMessage("Nothing has been sent yet")
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(logs) { n ->
                AdminCard(modifier = Modifier.testTag("log_row")) {
                    Text(n.title(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(n.text(), fontSize = 14.sp)
                    Text("To: " + lotterySentTo(n.lotteryId, lotteries, names), fontSize = 13.sp, color = Color.DarkGray)
                    Text(n.sentAtText(), fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}

/**
 * Says which lottery a notification was sent to, in words an owner can recognise
 * instead of its Firestore id (US 02.10.02): the campsites, the lottery's name if it
 * has one, and its registration period. For example
 * "Lake Site, Summer draw (registration Nov 1 to Nov 21, 2026)".
 *
 * @param lotteryId the lottery's id
 * @param lotteries lottery id to lottery; null for a deleted lottery, and missing
 * while it is loading or if it failed to load
 * @param names campsite id to campsite name; campsites that aren't in it are left out
 * @param zone the time zone to show the dates in; the phone's by default
 * @return the text to show after "To: "
 */
fun lotterySentTo(
    lotteryId: String,
    lotteries: Map<String, Lottery?>,
    names: Map<String, String>,
    zone: ZoneId = ZoneId.systemDefault()
): String {
    if (lotteryId !in lotteries) return "Lottery entrants"
    val lottery = lotteries[lotteryId] ?: return "a lottery that no longer exists"

    val parts = lottery.campsiteIds.map { names[it].orEmpty() }.filter { it.isNotBlank() } + lottery.name.trim()
    val title = parts.filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Lottery" }

    // older lotteries may have no dates saved
    if (lottery.startDate <= 0L || lottery.endDate <= 0L) return title
    return title + " (registration " + lotteryLabel(lottery, zone) + ")"
}
