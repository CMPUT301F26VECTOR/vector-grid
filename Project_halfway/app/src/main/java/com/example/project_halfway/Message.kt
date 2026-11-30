package com.example.project_halfway

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.Instant


/**
 * One message between an entrant and the campsite owner about a reservation
 * (US 01.14.01, 02.12.01).
 *
 * Saved in the Firestore "messages" collection by MessageRepository, one
 * document per message. The owner is found through the campsite, so no owner id
 * is stored here.
 *
 * Outstanding issues: no owner screen opens the messages yet (US 02.12.01).
 *
 * @property id the Firestore document id, or "" before it is saved
 * @property reservationId the reservation the message is about
 * @property senderId the user who sent the message. If the user is a campsite owner, this is set
 * equal to the reservationId
 * @property text what they wrote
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

    /** Returns when it was written, in the phone's time zone, e.g. "2026-11-29 14:05:00 MST". */
    fun turnMessageTimeIntoReadableString() : String {
        // Apply timezone
        val dateTime: ZonedDateTime = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
        return dateTime.format(formatter)
    }

    /** The limit on a message's length. */
    companion object {
        /** The longest message allowed. */
        const val MAX_LENGTH = 500
    }
}