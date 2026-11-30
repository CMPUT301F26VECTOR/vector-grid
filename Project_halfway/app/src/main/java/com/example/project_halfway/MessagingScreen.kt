package com.example.project_halfway

import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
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

/**
 * The messages about one reservation, oldest first, with a box to write another
 * (US 01.14.01, 02.12.01).
 *
 * It covers the whole screen, so it looks the same wherever it is opened from: the
 * Lottery tab, or a reservation card inside a scrolling list.
 *
 * An owner's message also notifies the entrant (US 02.12.01).
 *
 * Outstanding issues: new messages from the other person show once it is opened
 * again, and an owner isn't notified of an entrant's message.
 *
 * @param reservationId the reservation the messages are about
 * @param isOwner true when the campsite owner is looking
 * @param onBackClick called when the back arrow or the phone's back button is pressed
 * @param lotteryId the lottery that was won, to also find the entrant's older messages, or ""
 * @param entrantId the entrant who made the reservation, or ""
 * @param campsiteId the reserved campsite, for the notification to the entrant, or ""
 * @param load loads the messages; Firestore with the right login by default, replaced in tests
 * @param send saves a message and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun MessagingScreen(
    reservationId: String,
    isOwner: Boolean,
    onBackClick: () -> Unit = {},
    lotteryId: String = "",
    entrantId: String = "",
    campsiteId: String = "",
    load: (String, (List<Message>?) -> Unit) -> Unit = { id, onResult ->
        val db = if (isOwner) FirebaseSecurity.ownerDb else FirebaseSecurity.db
        MessageRepository.getMessageThread(id, lotteryId, entrantId, db, onResult)
    },
    send: (Message, (Boolean) -> Unit) -> Unit = { message, onDone ->
        if (isOwner) MessageRepository.saveFromOwner(message, entrantId, campsiteId, onDone = onDone)
        else MessageRepository.save(message, onDone = onDone)
    }
) {
    Dialog(
        onDismissRequest = onBackClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MessagesContent(reservationId, isOwner, onBackClick, load, send)
    }
}

// What is inside the pop-up: the header, the messages and the box to write one
@Composable
private fun MessagesContent(
    reservationId: String,
    isOwner: Boolean,
    onBackClick: () -> Unit,
    load: (String, (List<Message>?) -> Unit) -> Unit,
    send: (Message, (Boolean) -> Unit) -> Unit
) {
    var status by remember(reservationId) { mutableStateOf("Loading messages...") }
    var messages by remember(reservationId) { mutableStateOf<List<Message>>(emptyList()) }
    val listState = rememberLazyListState()

    fun reload() {
        load(reservationId) { found ->
            if (found != null) messages = found
            status = when {
                found == null -> "Could not load the messages."
                found.isEmpty() -> "No messages yet."
                else -> ""
            }
        }
    }

    LaunchedEffect(reservationId) { reload() }
    // Start at, and stay with, the newest message
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.scrollToItem(messages.size - 1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        GreenScreenHeader(title = "Messages", onBackClick = onBackClick, backButtonTag = "messages_back")
        if (status != "") Text(status, color = Color.White, modifier = Modifier.testTag("messages_status"))
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().testTag("messages_list")) {
            items(messages) { message -> MessageCard(message = message, isOwner = isOwner) }
        }
        WhitePanel(modifier = Modifier.padding(vertical = 8.dp)) {
            ComposeMessageComponent(
                reservationId = reservationId,
                isOwner = isOwner,
                send = { message, onDone ->
                    send(message) { worked ->
                        onDone(worked)
                        if (worked) reload()
                    }
                }
            )
        }
    }
}

/**
 * One message, with who wrote it and when.
 *
 * @param message the message
 * @param isOwner true when the campsite owner is looking
 */
@Composable
fun MessageCard(message: Message, isOwner: Boolean) {
    // An owner's messages have the reservation's id as their sender
    val fromOwner = message.reservationId == message.senderId
    val writer = when {
        fromOwner == isOwner -> "you"
        fromOwner -> "campsite owner"
        else -> "campsite booker"
    }
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("At ${message.turnMessageTimeIntoReadableString()}, $writer said:", fontWeight = FontWeight.Bold)
            Text(message.text)
        }
    }
}

/** Android Studio preview of one message. */
@Preview(showBackground = true)
@Composable
private fun MessagingPreview() {
    MessageCard(Message("", "abc", "abc", "This is the content of the message", System.currentTimeMillis()), true)
}
