package com.example.project_halfway

import com.google.firebase.firestore.FirebaseFirestore

/**
 * Lets an entrant rate a campsite they stayed at (US 01.13.01). Ratings are kept
 * as a list of numbers on the campsite, which its average is worked out from.
 *
 * Outstanding issues: ratings don't record who gave them, so only this phone
 * remembers that a stay was already rated (see RatingSection).
 */
object RatingRepository {

    /**
     * Finds a stay the entrant may rate: at this campsite, over, and not called off.
     *
     * @param reservations the entrant's reservations
     * @param campsiteId the campsite's id
     * @param today today's date as YYYY-MM-DD
     * @param alreadyRated ids of reservations that were rated before
     * @return the latest such reservation, or null if there is none
     */
    fun stayToRate(
        reservations: List<Reservation>,
        campsiteId: String,
        today: String,
        alreadyRated: Set<String>
    ): Reservation? = reservations
        .filter { it.campsiteId == campsiteId && it.isPast(today) && it.id !in alreadyRated }
        .maxByOrNull { it.endDate }

    /**
     * Adds a rating in a transaction, so two at once are both kept.
     *
     * @param campsiteId the campsite's id
     * @param stars from 1 to 5
     * @param db the session to save with; the entrant's by default
     * @param onDone gets true once it is saved, false if it failed or stars is out of range
     */
    fun add(
        campsiteId: String,
        stars: Int,
        db: FirebaseFirestore = FirebaseSecurity.db,
        onDone: (Boolean) -> Unit
    ) {
        if (stars !in 1..5) {
            onDone(false)
            return
        }
        val document = db.collection("campsites").document(campsiteId)
        db.runTransaction { transaction ->
            val data = transaction.get(document).data
            if (data == null) {
                false
            } else {
                val ratings = CampsiteRepository.fromMap(campsiteId, data).getRatings()
                transaction.update(document, "ratings", ratings + stars.toDouble())
                true
            }
        }
            .addOnSuccessListener { saved -> onDone(saved) }
            .addOnFailureListener {
                println("Saving the rating failed: ${it.message}")
                onDone(false)
            }
    }
}
