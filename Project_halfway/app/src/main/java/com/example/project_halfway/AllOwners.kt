package com.example.project_halfway

/**
 * A list of every campsite owner in the app, used by [Admin].
 *
 * Not used by any screen; owners are stored in the Firestore "Users" collection.
 *
 * Outstanding issues: None known.
 */
class AllOwners {

    private val _allOwnersList = mutableListOf<Owner>()

    /** Every owner added so far. */
    val allOwners: MutableList<Owner>
        get() = _allOwnersList

    /**
     * Adds a campsite owner to the list.
     *
     * @param campsiteOwner the owner to add
     */
    fun addOwner(campsiteOwner: Owner){
        _allOwnersList.add(campsiteOwner)
    }
}