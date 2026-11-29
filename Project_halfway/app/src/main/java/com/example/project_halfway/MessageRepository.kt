package com.example.project_halfway

/**
 * Saves messages between entrants and campsite owners in the Firestore "messages"
 * collection (US 01.14.01). Uses the entrant's login (FirebaseSecurity.db).
 *
 * One document per message, so the owner's story can show or remove a single
 * message later.
 *
 * Outstanding issues: only saving is built; loading the messages is the
 * owner's story.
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

    /** Turns a message into name -> value pairs. The id is the document's name, so it is left out. */
    fun toMap(m: Message): Map<String, Any> {
        return mapOf(
            "reservationId" to m.reservationId,
            "senderId" to m.senderId,
            "text" to m.text.trim(),
            "createdAt" to m.createdAt
        )
    }

    /** Builds a message back from a Firestore document's data. Missing values become blanks or zero. */
    fun fromMap(id: String, m: Map<String, Any>): Message {
        return Message(
            id = id,
            reservationId = m["reservationId"] as? String ?: "",
            senderId = m["senderId"] as? String ?: "",
            text = m["text"] as? String ?: "",
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L
        )
    }

    /**
     * Loads all messages for a specific senderId and reservationId
     * ordered chronologically by createdAt.
     *
     * @param reservationId the reservation to filter by
     * @param onResult receives the list of matching Message objects (empty if none or on error)
     */
    fun getMessageThread(
        reservationId: String,
        onResult: (List<Message>) -> Unit
    ) {
        messages()
            .whereEqualTo("reservationId", reservationId)
            .orderBy("createdAt")
            .get()
            .addOnSuccessListener { snapshot ->
                val results = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { fromMap(doc.id, it) }
                }
                onResult(results)
            }
            .addOnFailureListener { e ->
                println("Loading thread failed: ${e.message}")
                onResult(emptyList())
            }
    }
}