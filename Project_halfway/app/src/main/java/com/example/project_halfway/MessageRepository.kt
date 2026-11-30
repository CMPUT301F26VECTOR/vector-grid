package com.example.project_halfway

import com.google.firebase.firestore.FirebaseFirestore

/**
 * Saves messages between entrants and campsite owners in the Firestore "messages"
 * collection (US 01.14.01, 02.12.01). Uses the entrant's login unless the caller
 * passes the owner's (FirebaseSecurity.ownerDb).
 *
 * One document per message, so the owner's story can show or remove a single
 * message later.
 *
 * Outstanding issues: messages sent on Nov 29, 2026 were saved under the lottery's id,
 * which every winner shares, so owners' replies from then can't be shown.
 */
object MessageRepository {

    private fun messages(db: FirebaseFirestore) = db.collection("messages")

    /**
     * Saves one message.
     *
     * @param message the message to save
     * @param db the session to save with; the entrant's by default
     * @param onDone gets true once Firestore has saved it, or false if it failed
     */
    fun save(message: Message, db: FirebaseFirestore = FirebaseSecurity.db, onDone: (Boolean) -> Unit = {}) {
        messages(db).add(toMap(message))
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener {
                println("Sending message failed: ${it.message}")
                onDone(false)
            }
    }

    /**
     * Saves a message from the owner, then notifies the entrant unless they turned
     * notifications off (US 02.12.01, 01.10.01). A message that was saved still counts
     * as sent if the notification fails.
     *
     * @param message the message to save
     * @param entrantId the entrant who made the reservation; nobody is notified if it is ""
     * @param campsiteId the reserved campsite
     * @param ownerId the owner's id; whoever is signed in as the owner by default
     * @param saveMessage saves the message; Firestore by default, replaced in tests
     * @param loadOff finds who turned notifications off; Firestore by default, replaced in tests
     * @param notify saves the notification; Firestore by default, replaced in tests
     * @param onDone gets true once Firestore has saved the message, or false if it failed
     */
    fun saveFromOwner(
        message: Message,
        entrantId: String,
        campsiteId: String,
        ownerId: String = FirebaseSecurity.ownerAuth.currentUser?.uid ?: "",
        saveMessage: (Message, (Boolean) -> Unit) -> Unit = { m, done -> save(m, FirebaseSecurity.ownerDb, done) },
        loadOff: (List<String>, (Set<String>?) -> Unit) -> Unit = ::loadOptedOut,
        notify: (EntrantNotification) -> Unit = { n -> saveNotificationAsOwner(n) },
        onDone: (Boolean) -> Unit = {}
    ) {
        saveMessage(message) { saved ->
            onDone(saved)
            if (saved && entrantId.isNotBlank()) {
                loadOff(listOf(entrantId)) { optedOut ->
                    EntrantNotification.forOwnerMessage(message, entrantId, campsiteId, ownerId, optedOut)?.let(notify)
                }
            }
        }
    }

    private fun saveNotificationAsOwner(notification: EntrantNotification) {
        FirebaseSecurity.ownerDb.collection("notifications")
            .add(EntrantNotification.toMap(notification))
            .addOnFailureListener { println("Notifying the entrant failed: ${it.message}") }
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
     * Firestore needs no extra index. If the older messages can't be loaded, the rest
     * are still given.
     *
     * @param reservationId the reservation
     * @param lotteryId the lottery that was won, to find the entrant's older messages, or ""
     * @param entrantId the entrant who made the reservation, or ""
     * @param db the session to load with; the entrant's by default
     * @param onResult gets the messages, or null if loading failed
     */
    fun getMessageThread(
        reservationId: String,
        lotteryId: String = "",
        entrantId: String = "",
        db: FirebaseFirestore = FirebaseSecurity.db,
        onResult: (List<Message>?) -> Unit
    ) {
        load(reservationId, db) { current ->
            if (current == null || lotteryId.isBlank() || entrantId.isBlank()) {
                onResult(current?.let { mergeThread(it, emptyList(), entrantId) })
            } else {
                load(lotteryId, db) { older -> onResult(mergeThread(current, older ?: emptyList(), entrantId)) }
            }
        }
    }

    /**
     * Puts a reservation's messages together with the entrant's older ones. Older ones
     * were saved under the lottery's id, which every winner shares, so only the ones this
     * entrant wrote are kept.
     *
     * @param current the messages saved under the reservation
     * @param older the messages saved under its lottery
     * @param entrantId the entrant who made the reservation
     * @return the messages, oldest first, each once
     */
    fun mergeThread(current: List<Message>, older: List<Message>, entrantId: String): List<Message> {
        val theirs = older.filter { entrantId.isNotBlank() && it.senderId == entrantId }
        return (current + theirs).distinctBy { it.id }.sortedBy { it.createdAt }
    }

    // The messages saved under one id, in any order, or null if loading failed
    private fun load(id: String, db: FirebaseFirestore, onResult: (List<Message>?) -> Unit) {
        messages(db).whereEqualTo("reservationId", id).get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { doc -> doc.data?.let { fromMap(doc.id, it) } })
            }
            .addOnFailureListener {
                println("Loading messages failed: ${it.message}")
                onResult(null)
            }
    }
}
