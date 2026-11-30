package com.example.project_halfway

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * A box where the entrant or the campsite owner writes a message about a
 * reservation, with a Send button (US 01.14.01, 02.12.01).
 *
 * [senderId] and [send] have defaults that use Firebase, so tests can pass fakes.
 *
 * Outstanding issues: None known.
 *
 * @param reservationId the reservation the message is about
 * @param isOwner true when the campsite owner is writing
 * @param senderId who is writing: the reservation's id for an owner, or the signed-in entrant's id
 * @param send saves the message and reports true or false when it is done
 */
@Composable
fun ComposeMessageComponent(
    reservationId: String,
    isOwner: Boolean,
    senderId: String = if (isOwner) reservationId else FirebaseSecurity.auth.currentUser?.uid ?: "",
    send: (Message, (Boolean) -> Unit) -> Unit = { message, onDone ->
        MessageRepository.save(message, if (isOwner) FirebaseSecurity.ownerDb else FirebaseSecurity.db, onDone)
    }
) {
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    // true until Firestore answers, so one press sends it once
    var sending by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(if (isOwner) "Message campsite booker" else "Message campsite owner")
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().testTag("message_text")
        )
        Text("${text.length}/${Message.MAX_LENGTH}")
        Button(
            onClick = {
                if (senderId.isBlank()) {
                    status = "Please sign in first"
                    return@Button
                }
                val message = Message(
                    reservationId = reservationId,
                    senderId = senderId,
                    text = text,
                    createdAt = System.currentTimeMillis()
                )
                val error = message.firstError()
                if (error != null) {
                    status = error
                    return@Button
                }
                status = "Sending..."
                sending = true
                send(message) { worked ->
                    sending = false
                    if (worked) {
                        text = ""
                        status = "Message sent"
                    } else {
                        status = "Could not send, please try again."
                    }
                }
            },
            enabled = !sending,
            modifier = Modifier.fillMaxWidth().testTag("message_send")
        ) { Text("Send message") }
        if (status.isNotEmpty()) {
            Text(status, modifier = Modifier.testTag("message_status"))
        }
    }
}
