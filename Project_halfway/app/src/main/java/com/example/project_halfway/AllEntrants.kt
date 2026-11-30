package com.example.project_halfway

import kotlin.collections.mutableListOf

/**
 * A list of every entrant profile in the app, used by [Admin].
 *
 * Not used by any screen; entrants are stored in the Firestore "Users" collection.
 *
 * Outstanding issues: None known.
 */
class AllEntrants {
    private val _allEntrantsProfile = mutableListOf<EntrantProfile>()

    /** Every entrant profile added so far. Read only. */
    val profiles: List<EntrantProfile>
        get() = _allEntrantsProfile


    /**
     * Adds an entrant profile to the list.
     *
     * @param newProfile the profile to add
     */
    fun addProfile(newProfile:EntrantProfile){
        _allEntrantsProfile.add(newProfile)
    }
}