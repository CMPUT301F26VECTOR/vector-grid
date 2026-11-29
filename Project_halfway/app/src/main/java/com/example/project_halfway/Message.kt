package com.example.project_halfway

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.Instant


/**
 * One message an entrant sends to the campsite owner about a reservation
 * (US 01.14.01).
 *
 * Saved in the Firestore "messages" collection by MessageRepository, one
 * document per message. The owner is found through the campsite, so no owner id
 * is stored here.
 *
 * Outstanding issues: only sending is done. Showing the messages to the owner
 * is the owner's story, and there is no reply yet.
 *
 * @property id the Firestore document id, or "" before it is saved
 * @property reservationId the reservation the message is about
 * @property campsiteId the campsite the reservation is for
 * @property senderId the user who sent the message. If the user is a campsite owner, this is set
 * equal to the reservationId
 * @property text what the entrant wrote
 * @property createdAt when it was written, in milliseconds
 */
class Message(
    val id: String = "",
    val reservationId: String,
    val senderId: String,
    val text: String,
    val createdAt: Long
) {

    /**
     * Checks the message before it is sent.
     *
     * @return the first problem found, or null if the message is fine
     */
    fun firstError(): String? {
        if (reservationId.isBlank() || senderId.isBlank()) {
            return "Could not tell which reservation or entrant this message is for."
        }
        if (text.isBlank()) {
            return "Please write a message first."
        }
        if (text.trim().length > MAX_LENGTH) {
            return "A message can be at most $MAX_LENGTH characters."
        }
        return null
    }

    fun turnMessageTimeIntoReadableString() : String {
        // Apply timezone
        val dateTime: ZonedDateTime = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
        return dateTime.format(formatter)
    }

    companion object {
        /** The longest message allowed. */
        const val MAX_LENGTH = 500
    }
}