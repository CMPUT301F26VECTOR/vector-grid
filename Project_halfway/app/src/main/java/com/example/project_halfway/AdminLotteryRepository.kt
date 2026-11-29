package com.example.project_halfway

/**
 * Lets the admin load every lottery and draw one now (US 02.05.01). Uses the
 * admin session, FirebaseSecurity.adminDB, like the rest of the admin code.
 *
 * Outstanding issues: none known.
 */
object AdminLotteryRepository {

    /**
     * Loads every lottery and the names of the campsites.
     *
     * @param onResult gets the lotteries in adminLotteryOrder, and campsite id to name
     * @param onError gets a message to show if loading failed
     */
    fun getAll(onResult: (List<Lottery>, Map<String, String>) -> Unit, onError: (String) -> Unit) {
        FirebaseSecurity.adminDB.collection("lotteries").get()
            .addOnSuccessListener { snapshot ->
                val lotteries = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data
                    if (data == null) null else LotteryRepository.fromMap(doc.id, data)
                }
                AdminRatingRepository.getCampsites(
                    onResult = { campsites ->
                        onResult(adminLotteryOrder(lotteries), campsites.associate { it.getId() to it.getCampsiteName() })
                    },
                    // the lotteries can still be drawn without the names
                    onError = { onResult(adminLotteryOrder(lotteries), emptyMap()) }
                )
            }
            .addOnFailureListener { onError("Could not load lotteries") }
    }

    /**
     * Draws one lottery now, see LotteryRepository.forceDraw.
     *
     * @param lotteryId the lottery's id
     * @param onDone gets true if its winners are drawn, false if not
     */
    fun drawNow(lotteryId: String, onDone: (Boolean) -> Unit) {
        LotteryRepository.forceDraw(lotteryId, FirebaseSecurity.adminDB) { lottery ->
            onDone(lottery?.isDrawn == true)
        }
    }
}

/**
 * The order on the admin's list: lotteries still to be drawn first, then the
 * ones that close last first.
 *
 * @param lotteries lotteries in any order
 * @return the same lotteries in order
 */
fun adminLotteryOrder(lotteries: List<Lottery>): List<Lottery> =
    lotteries.sortedWith(compareBy<Lottery> { it.isDrawn }.thenByDescending { it.endDate })
