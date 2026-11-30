package com.example.project_halfway

/**
 * A list of every campsite in the app, used by [Admin].
 *
 * Not used by any screen; campsites are stored in Firestore through CampsiteRepository.
 *
 * Outstanding issues: None known.
 */
class AllCampsites {
    private val _ArrayofCampsites= mutableListOf<CampsiteModel>()

    /** Every campsite added so far. */
    val allCampsites: MutableList<CampsiteModel>
        get() = _ArrayofCampsites


    /**
     * Adds a campsite to the list.
     *
     * @param newCampsite the campsite to add
     */
    fun addCampsite(newCampsite:CampsiteModel){
        _ArrayofCampsites.add(newCampsite)
    }
}
