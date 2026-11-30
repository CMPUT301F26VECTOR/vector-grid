package com.example.project_halfway

import com.google.firebase.firestore.FieldValue

/**
 * Sends an owner's notification to everyone on a lottery's waitlist (US 02.10.01).
 *
 * Each entrant gets a notification saved in "notifications", which their phone pops
 * up while the app is open (NotificationWatcher) and lists on their Notifications
 * screen. An entrant who turned notifications off is skipped (US 01.10.01). One copy
 * is saved in "notification_logs" with who sent it and when. It is all written in
 * one batch, so it is either all sent or not at all, and no key file is needed.
 *
 * Outstanding issues: a phone with the app closed shows it the next time the app is
 * opened. A waitlist of more than 499 entrants is too big for one batch.
 *
 * @param lottery the lottery
 * @param title the notification's title
 * @param message the notification's text
 * @param onDone gets how many entrants it was sent to, or null if it failed
 */
fun notifyWaitlist(lottery: Lottery, title: String, message: String, onDone: (Int?) -> Unit) {
    val db = FirebaseSecurity.ownerDb
    val senderId = FirebaseSecurity.ownerAuth.currentUser?.uid ?: ""
    if (senderId.isBlank()) {
        onDone(null)
        return
    }

    // The waitlist as it is now, not as it was when the screen opened
    db.collection("lotteries").document(lottery.id).get()
        .addOnSuccessListener { document ->
            val data = document.data
            if (data == null) {
                onDone(null)
                return@addOnSuccessListener
            }
            val current = LotteryRepository.fromMap(document.id, data)
            loadOptedOut(current.waitingList) { optedOut ->
                if (optedOut == null) {
                    onDone(null)
                    return@loadOptedOut
                }
                val toSend = ownerNotifications(current, optedOut, senderId, title, message, System.currentTimeMillis())
                val batch = db.batch()
                for (notification in toSend) {
                    batch.set(db.collection("notifications").document(), EntrantNotification.toMap(notification))
                }
                batch.set(
                    db.collection("notification_logs").document(),
                    mapOf(
                        "lotteryId" to current.id,
                        "senderId" to senderId,
                        "title" to title.trim(),
                        "message" to message.trim(),
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit()
                    .addOnSuccessListener { onDone(toSend.size) }
                    .addOnFailureListener {
                        println("Sending to the waitlist failed: ${it.message}")
                        onDone(null)
                    }
            }
        }
        .addOnFailureListener { onDone(null) }
}

/**
 * Checks what the owner typed.
 *
 * @param title the notification's title
 * @param message the notification's text
 * @return a message to show, or null if it can be sent
 */
fun ownerNotificationError(title: String, message: String): String? = when {
    title.isBlank() -> "Please enter a title."
    message.isBlank() -> "Please enter a message."
    else -> null
}

/**
 * Makes one notification for each entrant on the waitlist who hasn't opted out.
 *
 * @param lottery the lottery
 * @param optedOut ids of entrants who turned notifications off
 * @param senderId the owner's id
 * @param title the notification's title
 * @param message the notification's text
 * @param now the current time in milliseconds
 * @return the notifications to save
 */
fun ownerNotifications(
    lottery: Lottery,
    optedOut: Set<String>,
    senderId: String,
    title: String,
    message: String,
    now: Long
): List<EntrantNotification> = lottery.waitingList.filter { it !in optedOut }.map { entrantId ->
    EntrantNotification(
        entrantId = entrantId,
        campsiteId = lottery.campsiteId,
        type = EntrantNotification.TYPE_OWNER_MESSAGE,
        message = title.trim() + ": " + message.trim(),
        sentAt = now,
        senderId = senderId,
        lotteryId = lottery.id
    )
}

/**
 * Finds which entrants turned notifications off (US 01.10.01), as the owner.
 *
 * @param entrantIds the entrants to check
 * @param onResult gets the ids of the ones who did, or null if it couldn't be checked
 */
internal fun loadOptedOut(entrantIds: List<String>, onResult: (Set<String>?) -> Unit) {
    if (entrantIds.isEmpty()) {
        onResult(emptySet())
        return
    }
    val off = mutableSetOf<String>()
    var answered = 0
    var failed = false
    for (id in entrantIds) {
        FirebaseSecurity.ownerDb.collection("Users").document(id).get()
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) failed = true
                else if (task.result.getBoolean("NotificationsOff") == true) off.add(id)
                answered++
                if (answered == entrantIds.size) onResult(if (failed) null else off)
            }
    }
}
