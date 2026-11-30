package com.example.project_halfway

/**
 * Saves messages between entrants and campsite owners in the Firestore "messages"
 * collection (US 01.14.01). Uses the entrant's login (FirebaseSecurity.db).
 *
 * One document per message, so the owner's story can show or remove a single
 * message later.
 *
 * Outstanding issues: an owner on a phone with no entrant signed in can't use it
 * yet, because it uses the entrant's login (US 02.12.01).
 */
object MessageRepository {

    private fun messages() = FirebaseSecurity.db.collection("messages")

    /**
     * Saves one message.
     *
     * @param message the message to save
     * @param onDone gets true once Firestore has saved it, or false if it failed
     */
    fun save(message: Message, onDone: (Boolean) -> Unit = {}) {
        messages().add(toMap(message))
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener {
                println("Sending message failed: ${it.message}")
                onDone(false)
            }
    }

    /**
     * Turns a message into name -> value pairs. The id is the document's name, so it is left out.
     *
     * @param m the message
     * @return the message's fields as a map
     */
    fun toMap(m: Message): Map<String, Any> {
        return mapOf(
            "reservationId" to m.reservationId,
            "senderId" to m.senderId,
            "text" to m.text.trim(),
            "createdAt" to m.createdAt
        )
    }

    /**
     * Builds a message back from a Firestore document's data. Missing values become blanks or zero.
     *
     * @param id the Firestore document's name
     * @param m the document's data
     * @return the message
     */
    fun fromMap(id: String, m: Map<String, Any>): Message {
        return Message(
            id = id,
            reservationId = m["reservationId"] as? String ?: "",
            // messages sent before Nov 29, 2026 have entrantId instead
            senderId = (m["senderId"] ?: m["entrantId"]) as? String ?: "",
            text = m["text"] as? String ?: "",
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L
        )
    }

    /**
     * Loads the messages about one reservation, oldest first. They are sorted here, so
     * Firestore needs no extra index.
     *
     * @param reservationId the reservation
     * @param onResult gets the messages, or null if loading failed
     */
    fun getMessageThread(reservationId: String, onResult: (List<Message>?) -> Unit) {
        messages().whereEqualTo("reservationId", reservationId).get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { doc -> doc.data?.let { fromMap(doc.id, it) } }.sortedBy { it.createdAt })
            }
            .addOnFailureListener {
                println("Loading thread failed: ${it.message}")
                onResult(null)
            }
    }
}
