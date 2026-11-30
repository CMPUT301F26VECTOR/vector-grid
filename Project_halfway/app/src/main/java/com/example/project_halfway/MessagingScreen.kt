package com.example.project_halfway

import androidx.activity.compose.BackHandler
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
 * (US 01.14.01, and for the owner's side US 02.12.01).
 *
 * Outstanding issues: new messages from the other person show once it is opened
 * again. No owner screen opens it yet (US 02.12.01).
 *
 * @param reservationId the reservation the messages are about
 * @param isOwner true when the campsite owner is looking
 * @param onBackClick called when the back arrow or the phone's back button is pressed
 * @param load loads the messages; Firestore by default, replaced in tests
 * @param send saves a message and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun MessagingScreen(
    reservationId: String,
    isOwner: Boolean,
    onBackClick: () -> Unit = {},
    load: (String, (List<Message>?) -> Unit) -> Unit = { id, onResult -> MessageRepository.getMessageThread(id, onResult) },
    send: (Message, (Boolean) -> Unit) -> Unit = { message, onDone -> MessageRepository.save(message, onDone) }
) {
    var status by remember(reservationId) { mutableStateOf("Loading messages...") }
    var messages by remember(reservationId) { mutableStateOf<List<Message>>(emptyList()) }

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
    BackHandler(onBack = onBackClick)

    Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        GreenScreenHeader(title = "Messages", onBackClick = onBackClick, backButtonTag = "messages_back")
        if (status != "") Text(status, color = Color.White, modifier = Modifier.testTag("messages_status"))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
