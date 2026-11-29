package com.example.project_halfway

import android.R.attr.fontWeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MessagingScreen(reservationId: String, isOwner: Boolean) {
    var loading by remember { mutableStateOf(true) }
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }

    LaunchedEffect(reservationId) {
        loading = true
        MessageRepository.getMessageThread(reservationId) { loadedMessages ->
            messages = loadedMessages
            loading = false
        }
    }

    if (loading) {
        Text("Loading messages...", modifier = Modifier.padding(16.dp))
        return
    }

    if (messages.isEmpty()) {
        Text("No messages yet.", modifier = Modifier.padding(16.dp))
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
    ) {
        items(
            items = messages,
            key = { it.id }
        ) { message ->
            MessageCard(
                message = message,
                isOwner = isOwner
            )
        }
    }
    ComposeMessageComponent(reservationId = reservationId, isOwner = false)
}

@Composable
fun MessageCard(message: Message, isOwner : Boolean) {
    var pronoun = ""
    if (message.reservationId == message.senderId) {
        if (isOwner) pronoun = "you"
        else pronoun = "campsite owner"
    }
    else {
        if (isOwner) pronoun = "campsite booker"
        else pronoun = "you"
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(7.dp)
    ) {

        Column(
            modifier = Modifier.padding(18.dp)
        ) {

            Text(
                text = "At " + message.turnMessageTimeIntoReadableString() + ", " + pronoun
                + " said:",
                fontWeight = FontWeight.Bold
            )

            Text(
                text = message.text,
            )
        }

    }
}


/** Android Studio preview of a winner's and a non-winner's result. */
@Preview(showBackground = true)
@Composable
private fun MessagingPreview() {
    val message = Message("", "abc", "abc", "This is" +
            "the content of the message", System.currentTimeMillis())
    MessageCard(message, true)
}

