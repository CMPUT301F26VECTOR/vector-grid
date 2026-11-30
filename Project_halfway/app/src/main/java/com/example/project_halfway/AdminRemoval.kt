package com.example.project_halfway

/**
 * Works out how lotteries change when an admin removes campsites (US 03.01.01,
 * 03.07.01). It has no Firestore code, so it is unit tested; AdminRepository saves
 * what it says.
 *
 * Outstanding issues: None known.
 */
object AdminRemoval {

    /**
     * The fields to change on one lottery when campsites are removed.
     *
     * A lottery that is already drawn keeps its results. One that still has other
     * campsites goes on with those. One with none left is closed: nobody is on its
     * waitlist and it is never drawn.
     *
     * @param lottery the lottery
     * @param removed ids of the campsites being removed
     * @param now the current time in milliseconds
     * @return field name -> new value, or an empty map if nothing changes
     */
    fun lotteryChanges(lottery: Lottery, removed: Set<String>, now: Long): Map<String, Any> {
        val all = (listOf(lottery.campsiteId) + lottery.campsiteIds).distinct()
        if (lottery.isDrawn || all.none { it in removed }) return emptyMap()

        val left = all.filter { it !in removed }
        if (left.isNotEmpty()) {
            return mapOf("campsiteId" to left.first(), "campsiteIds" to left)
        }
        return mapOf(
            "endDate" to minOf(lottery.endDate, now),
            "waitingList" to emptyList<String>(),
            "drawn" to true
        )
    }
}
