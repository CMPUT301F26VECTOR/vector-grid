package com.example.project_halfway

/**
 * One uploaded image on the admin's image list (US 03.03.01, 03.06.01), and where
 * the link to it is saved.
 *
 * Outstanding issues: None known.
 *
 * @property documentId the campsite's or profile's Firestore id
 * @property imageURL the image's download link
 * @property collection "campsites" or "Users"
 * @property field the field that holds the link
 * @property label what it belongs to, e.g. "Campsite: Site 56A"
 */
data class ImageAdmin (
    val documentId: String,
    val imageURL:String,
    val collection: String,
    val field:String,
    val label: String = ""
)