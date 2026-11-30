package com.example.project_halfway

import android.util.Log
import com.google.firebase.firestore.Source

/**
 * Saves and loads lottery winners' reservations in the Firestore
 * "reservations" collection (US 02.04.04), and loads the draw notifications
 * for an entrant from the "notifications" collection (US 02.05.01).
 * Uses the entrant's login (FirebaseSecurity.db).
 *
 * The owner loads the reservations for their campsites with getForCampsites
 * (US 02.06.01, 02.07.01, 02.07.02, 02.07.03).
 *
 * Outstanding issues: if the phone loses its connection between saving a
 * reservation and checking it again, an overlapping one could stay.
 */
object ReservationRepository {

    private fun reservations() = FirebaseSecurity.db.collection("reservations")

    private fun notifications() = FirebaseSecurity.db.collection("notifications")

    /**
     * Declines a winner's reservation offer (US 01.04.03).
     *
     * Updates the offer status in Firestore without changing the lottery result.
     * Only the signed-in winner can decline their own pending offer.
     *
     * @param notificationId the Firestore document id of the winning notification
     * @param entrantId the entrant declining the offer
     * @param onDone true if the offer was declined, false otherwise
     */
    fun declineOffer(
        notificationId: String,
        entrantId: String,
        onDone: (Boolean) -> Unit
    ) {
        val currentUserId = FirebaseSecurity.auth.currentUser?.uid

        if (notificationId.isBlank() || entrantId.isBlank() || currentUserId != entrantId) {
            onDone(false)
            return
        }

        val document = notifications().document(notificationId)

        FirebaseSecurity.db.runTransaction { transaction ->
            val snapshot = transaction.get(document)

            val validOffer =
                snapshot.exists() &&
                        snapshot.getString("entrantId") == entrantId &&
                        snapshot.getString("type") == LotteryResultNotification.TYPE_WON &&
                        (snapshot.getString("offerStatus")
                            ?: LotteryResultNotification.OFFER_PENDING) ==
                        LotteryResultNotification.OFFER_PENDING

            if (!validOffer) {
                false
            } else {
                transaction.update(
                    document,
                    "offerStatus",
                    LotteryResultNotification.OFFER_DECLINED
                )
                true
            }
        }.addOnSuccessListener { declined ->
            onDone(declined)
        }.addOnFailureListener {
            println("Declining the reservation offer failed: ${it.message}")
            onDone(false)
        }
    }

    /**
     * Cancels an entrant's active reservation (US 01.07.01).
     * Only the signed-in entrant can cancel their own reservation.
     *
     * @param reservationId the reservation's id
     * @param entrantId the signed in entrant's id
     * @param onDone gets true once it is cancelled, false if it failed or isn't allowed
     */
    fun cancelReservation(
        reservationId: String,
        entrantId: String,
        onDone: (Boolean) -> Unit
    ) {
        val currentUserId = FirebaseSecurity.auth.currentUser?.uid

        if (reservationId.isBlank() ||
            entrantId.isBlank() ||
            currentUserId != entrantId
        ) {
            onDone(false)
            return
        }

        val today = java.text.SimpleDateFormat(
            "yyyy-MM-dd", java.util.Locale.CANADA
        ).format(java.util.Date())

        val document = reservations().document(reservationId)

        FirebaseSecurity.db.runTransaction { transaction ->
            val snapshot = transaction.get(document)

            val reservation = snapshot.data?.let {
                Reservation.fromMap(snapshot.id, it)
            }

            if (reservation == null ||
                reservation.entrantId != entrantId ||
                !reservation.isActive(today)
            ) {
                false
            } else {
                transaction.update(
                    document,
                    mapOf(
                        "status" to Reservation.STATUS_CANCELLED,
                        "cancelledAt" to System.currentTimeMillis()
                    )
                )
                true
            }
        }.addOnSuccessListener { cancelled ->
            onDone(cancelled)
        }.addOnFailureListener {
            println("Cancelling reservation failed: ${it.message}")
            onDone(false)
        }
    }

    /**
     * Saves a new reservation. The dates are checked on the server before and after
     * saving, so two winners can't keep the same dates, and a win is used only once.
     * If two save at the same moment, at least one of them is removed again.
     *
     * @param reservation the reservation to save
     * @param onDone gets the saved reservation (with its id), or null if it is blocked or saving failed
     */
    fun save(reservation: Reservation, onDone: (Reservation?) -> Unit) {
        val document = reservations().document()
        val wanted = reservation.copy(id = document.id)

        isBlocked(wanted) { blocked ->
            if (blocked != false) {
                onDone(null)
                return@isBlocked
            }
            document.set(Reservation.toMap(wanted))
                .addOnSuccessListener {
                    // Look again: whoever saves second always sees the first one, and gives way
                    isBlocked(wanted) { blockedNow ->
                        if (blockedNow == true) {
                            document.delete().addOnCompleteListener { onDone(null) }
                        } else {
                            // Parneet: tell the entrant their reservation is confirmed (US 01.05.02)
                            NotificationRepository.send(EntrantNotification.forReservation(wanted, System.currentTimeMillis()))
                            onDone(wanted)
                        }
                    }
                }
                .addOnFailureListener {
                    println("Saving the reservation failed: ${it.message}")
                    onDone(null)
                }
        }
    }

    // Asks the server whether another reservation blocks this one; null if it couldn't be checked
    private fun isBlocked(wanted: Reservation, onResult: (Boolean?) -> Unit) {
        reservations().whereEqualTo("campsiteId", wanted.campsiteId).get(Source.SERVER)
            .addOnSuccessListener { atCampsite ->
                reservations().whereEqualTo("entrantId", wanted.entrantId).get(Source.SERVER)
                    .addOnSuccessListener { byEntrant ->
                        val others = (atCampsite.documents + byEntrant.documents).mapNotNull { d ->
                            d.data?.let { Reservation.fromMap(d.id, it) }
                        }
                        onResult(isBlockedBy(wanted, others))
                    }
                    .addOnFailureListener { onResult(null) }
            }
            .addOnFailureListener {
                println("Checking the dates failed: ${it.message}")
                onResult(null)
            }
    }

    /**
     * Loads every reservation an entrant has made.
     *
     * @param entrantId the entrant's id
     * @param onResult gets the reservations; empty if there are none or loading failed
     */
    fun getForEntrant(entrantId: String, onResult: (List<Reservation>) -> Unit) {
        reservations().whereEqualTo("entrantId", entrantId).get()
            .addOnSuccessListener { result ->
                onResult(result.documents.mapNotNull { d -> d.data?.let { Reservation.fromMap(d.id, it) } })
            }
            .addOnFailureListener {
                println("Loading reservations failed: ${it.message}")
                onResult(emptyList())
            }
    }

    /**
     * Loads an entrant's lottery result notifications, newest first.
     *
     * @param entrantId the entrant's id
     * @param onResult gets the notifications; empty if there are none or loading failed
     */
    fun getNotifications(entrantId: String, onResult: (List<LotteryResultNotification>) -> Unit) {
        notifications().whereEqualTo("entrantId", entrantId).get()
            .addOnSuccessListener { result ->
                val list = result.documents
                    .mapNotNull { d -> d.data?.let { LotteryResultNotification.fromMap(d.id, it) } }
                    .filter { it.type == LotteryResultNotification.TYPE_WON || it.type == LotteryResultNotification.TYPE_NOT_SELECTED }
                onResult(list.sortedByDescending { it.sentAt })
            }
            .addOnFailureListener {
                println("Loading notifications failed: ${it.message}")
                onResult(emptyList())
            }
    }

    /**
     * Loads the winning offer statuses for one lottery (US 01.04.03).
     *
     * The campsite owner uses these statuses to see which winners declined their offers. The lottery's winners are not changed.
     *
     * @param lotteryId the selected lottery's Firestore id
     * @param onResult maps entrant ids to their offer statuses
     */
    fun getOfferStatusesForLottery(
        lotteryId: String,
        onResult: (Map<String, String>) -> Unit
    ) {
        if (lotteryId.isBlank()) {
            onResult(emptyMap())
            return
        }

        FirebaseSecurity.ownerDb.collection("notifications")
            .whereEqualTo("lotteryId", lotteryId)
            .get()
            .addOnSuccessListener { result ->
                val statuses = mutableMapOf<String, String>()

                for (document in result.documents) {
                    val entrantId = document.getString("entrantId")
                    val type = document.getString("type")

                    if (!entrantId.isNullOrBlank() &&
                        type == LotteryResultNotification.TYPE_WON
                    ) {
                        statuses[entrantId] =
                            document.getString("offerStatus")
                                ?: LotteryResultNotification.OFFER_PENDING
                    }
                }

                onResult(statuses)
            }
            .addOnFailureListener {
                println("Loading lottery offer statuses failed: ${it.message}")
                onResult(emptyMap())
            }
    }


    /**
     * Loads reservations for a campsite so entrants can
     * see which dates are already booked (US 01.04.01).
     *
     * @param campsiteId the campsite's id
     * @param onResult gets its reservations that aren't called off, or null if loading failed
     */
    fun getForCampsite(
        campsiteId: String,
        onResult: (List<Reservation>?) -> Unit
    ) {
        if (campsiteId.isBlank()) {
            onResult(null)
            return
        }

        reservations()
            .whereEqualTo("campsiteId", campsiteId)
            .get()
            .addOnSuccessListener { result ->
                val activeReservations = result.documents
                    .mapNotNull { document ->
                        document.data?.let {
                            Reservation.fromMap(document.id, it)
                        }
                    }
                    .filter { !it.isCancelled() }

                onResult(activeReservations)
            }
            .addOnFailureListener { error ->
                println("Loading booked dates failed: ${error.message}")
                onResult(null)
            }
    }


    /**
     * Listens for reservation changes for one campsite.
     * US 01.04.01 - Available dates update when others book.
     *
     * Returns null if Firestore cannot load availability.
     *  AI assistance (Deepali Ladhar):
     *  This function was implemented with the help of OpenAI ChatGPT.
     *  ChatGPT assisted with the Firestore snapshot listener syntax
     *  and real-time reservation availability updates (US 01.04.01).
     *  Deepali reviewed and verified the implementation.
     *
     *  OpenAI. (2026). ChatGPT [Large language model].
     *  https://chatgpt.com/
     *
     * @param campsiteId the campsite's id
     * @param onResult gets its reservations that aren't called off now and after every
     * change, or null if loading failed
     * @return call remove() on it to stop listening; null if campsiteId is blank
     */
    fun listenForCampsiteReservations(
        campsiteId: String,
        onResult: (List<Reservation>?) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        if (campsiteId.isBlank()) {
            onResult(null)
            return null
        }

        return reservations()
            .whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    println("Listening for booked dates failed: ${error?.message}")
                    onResult(null)
                } else {
                    val activeReservations = snapshot.documents
                        .mapNotNull { document ->
                            document.data?.let {
                                Reservation.fromMap(document.id, it)
                            }
                        }
                        .filter { !it.isCancelled() }

                    onResult(activeReservations)
                }
            }
    }

    /**
     * Checks if an entrant has at least one past reservation at a given campsite.
     *
     * @param entrantId the entrant's user id
     * @param campsiteId the campsite id
     * @param today today's date as YYYY-MM-DD
     * @param onResult called with true if a past reservation exists, false otherwise
     */
    fun hasPastReservation(
        entrantId: String,
        campsiteId: String,
        today: String = java.time.LocalDate.now().toString(),
        onResult: (Boolean) -> Unit
    ) {
        reservations()
            .whereEqualTo("entrantId", entrantId)
            .whereEqualTo("campsiteId", campsiteId)
            .get()
            .addOnSuccessListener { result ->
                val hasPast = result.documents.any { doc ->
                    val data = doc.data
                    if (data != null) {
                        val reservation = Reservation.fromMap(doc.id, data)
                        reservation.isPast(today)
                    } else {
                        false
                    }
                }
                onResult(hasPast)
            }
            .addOnFailureListener {
                println("Failed to check past reservations: ${it.message}")
                onResult(false)
            }
    }



    // ---------- Owner side (US 02.06.01, 02.07.01, 02.07.02, 02.07.03) ----------
    // Added at the end of the file on purpose, so it doesn't clash with
    // teammates' changes higher up.

    /**
     * Loads every reservation for a list of campsites, as the campsite owner
     * (US 02.06.01, 02.07.01, 02.07.02, 02.07.03).
     *
     * How it works: Firestore is asked once per campsite. Each answer is added
     * to one big list, and when the last campsite has answered, onResult gets
     * the whole list. A campsite that fails to load just adds nothing.
     *
     * **AI assistance (Samarth Sathya Karthik):** this function was implemented
     * using Claude AI; Samarth tested it and checked that it works.
     *
     * Anthropic. (2026). *Claude* (Claude Opus 5.5) [Large language model]. https://claude.ai
     *
     * @param campsiteIds ids of the owner's campsites
     * @param onResult gets every reservation for those campsites; empty if there are none
     */
    fun getForCampsites(campsiteIds: List<String>, onResult: (List<Reservation>) -> Unit) {
        // Nothing to ask for, so answer straight away
        if (campsiteIds.isEmpty()) {
            onResult(emptyList())
            return
        }

        val found = mutableListOf<Reservation>()
        var answered = 0 // how many campsites have answered so far

        for (campsiteId in campsiteIds) {
            FirebaseSecurity.ownerDb.collection("reservations")
                .whereEqualTo("campsiteId", campsiteId)
                .get()
                .addOnSuccessListener { result ->
                    for (document in result.documents) {
                        val data = document.data
                        if (data != null) {
                            found.add(Reservation.fromMap(document.id, data))
                        }
                    }
                    answered++
                    if (answered == campsiteIds.size) onResult(found)
                }
                .addOnFailureListener {
                    println("Loading reservations for $campsiteId failed: ${it.message}")
                    answered++
                    if (answered == campsiteIds.size) onResult(found)
                }
        }
    }

    /**
     * Rejects an active reservation by the campsite owner (US 02.08.01).
     * Updates the reservation status to "rejected", sets cancelledAt,
     * and sends a notification to the entrant.
     *
     * @param reservationId the reservation document id
     * @param entrantId the entrant who made the reservation
     * @param campsiteId the campsite id
     * @param onDone called with true if successful, false otherwise
     */
    fun rejectReservation(
        reservationId: String,
        entrantId: String,
        campsiteId: String,
        onDone: (Boolean) -> Unit
    ) {
        val updates = mapOf(
            "status" to Reservation.STATUS_REJECTED,
            "cancelledAt" to System.currentTimeMillis()
        )
        FirebaseSecurity.ownerDb.collection("reservations").document(reservationId).update(updates)
            .addOnSuccessListener {
                // Notify the entrant in the "notifications" collection
                val notification = mapOf(
                    "entrantId" to entrantId,
                    "campsiteId" to campsiteId,
                    "type" to "rejected",
                    "sentAt" to System.currentTimeMillis()
                )
                FirebaseSecurity.ownerDb.collection("notifications").add(notification)
                    .addOnSuccessListener { onDone(true) }
                    .addOnFailureListener { onDone(true) } // Succeeds even if notification write fails
            }
            .addOnFailureListener {
                println("Rejecting reservation failed: ${it.message}")
                onDone(false)
            }
    }
}
