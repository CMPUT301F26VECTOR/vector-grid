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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The owner's log screens, opened from the owner home screen.
 *
 * Adapted from NotificationLogsUI in NotificationLogsUI.kt
 *
 *
 * @param onBack called when the back arrow or "Go Back" is pressed
 * @param ownerId owner's Firestore ID
 */
@Composable
fun OwnerNotificationLogScreen(onBack: () -> Unit, ownerId: String) {
    var logs by remember { mutableStateOf<List<EntrantNotification>>(emptyList()) }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(ownerId) {
        NotificationRepository.getSentNotificationsForOwner(
            onResult = { messages ->
                logs = messages
                loading = false
            },
            onError = { error ->
                message = error
                loading = false
            },
            ownerId = ownerId
        )
        NotificationRepository.loadNamesForOwner { names = it }
    }


    OwnerNotificationLogList(
        title = "Your Sent Notifications",
        logs = logs,
        names = names,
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
 * @param loading true while the logs are loading
 * @param message an error message, or ""
 * @param onBack called when the back arrow or "Go Back" is pressed
 */
@Composable
fun OwnerNotificationLogList(
    title: String,
    logs: List<EntrantNotification>,
    names: Map<String, String>,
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
                    Text("To: Lottery entrants for lottery " + n.lotteryId
                        , fontSize = 13.sp, color = Color.DarkGray)
                    Text(n.sentAtText(), fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}



