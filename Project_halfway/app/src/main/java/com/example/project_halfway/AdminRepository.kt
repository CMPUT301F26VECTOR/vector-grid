package com.example.project_halfway

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.StorageException

//AI Assistance: This repository has been created in collaboration with OpenAI ChatGPT
// it was still my idea to how to separate all the design and programming implementation,
//AI has been used for only firestore, firebase syntax  and lsiteneres
// 2026-11-14 "Provide me a syntax for firebase and event listeners also make a roadmap how
//  can be implemented"
/**
 * Loads and removes campsites, profiles and images for the admin screens, using
 * the admin session (FirebaseSecurity.adminDB and adminStorage).
 *
 * Used for US 03.01.01 to 03.07.01.
 *
 * Outstanding issues: removing many things at once is limited to 500 changes, and
 * a removed person's Firebase login isn't deleted (that needs a server).
 */
object AdminRepository {
    /**
     * Deletes one campsite, and closes its lotteries (US 03.01.01, see AdminRemoval).
     *
     * @param campsiteId the campsite's id
     * @param onDone gets true once it is all saved, false if it failed
     */
    fun campsitedelete(
        campsiteId: String,
        onDone: (Boolean) -> Unit
    ) {
        removeCampsites(setOf(campsiteId), null, onDone)
    }

    // Deletes campsites, changes their lotteries and, if given, deletes a profile, all in one batch
    private fun removeCampsites(campsiteIds: Set<String>, uid: String?, onDone: (Boolean) -> Unit) {
        val db = FirebaseSecurity.adminDB
        db.collection("lotteries").get()
            .addOnSuccessListener { snapshot ->
                val now = System.currentTimeMillis()
                val batch = db.batch()
                for (document in snapshot.documents) {
                    val data = document.data ?: continue
                    val changes = AdminRemoval.lotteryChanges(LotteryRepository.fromMap(document.id, data), campsiteIds, now)
                    if (changes.isNotEmpty()) batch.update(document.reference, changes)
                }
                for (id in campsiteIds) batch.delete(db.collection("campsites").document(id))
                if (uid != null) batch.delete(db.collection("Users").document(uid))
                batch.commit()
                    .addOnSuccessListener { onDone(true) }
                    .addOnFailureListener {
                        println("Removing failed: ${it.message}")
                        onDone(false)
                    }
            }
            .addOnFailureListener { onDone(false) }
    }

    /**
     * Deletes a campsite owner with their campsites, and closes those campsites'
     * lotteries (US 03.07.01).
     *
     * @param uid the owner's id
     * @param onDone gets true once it is all saved, false if it failed
     */
    fun deleteOwner(uid: String, onDone: (Boolean) -> Unit) {
        FirebaseSecurity.adminDB.collection("campsites").whereEqualTo("ownerId", uid).get()
            .addOnSuccessListener { found -> removeCampsites(found.documents.map { it.id }.toSet(), uid, onDone) }
            .addOnFailureListener { onDone(false) }
    }

    /**
     * Follows every profile, whatever its role (US 03.05.01).
     *
     * @param onList gets every profile now, and again whenever one changes
     * @return call remove() on it to stop following
     */
    fun retrieveAllProfiles(onList: (List<AdminProfile>) -> Unit): ListenerRegistration {
        return FirebaseSecurity.adminDB.collection("Users").addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                onList(snapshot.documents.map { AdminProfile.fromMap(it.id, it.data ?: emptyMap()) })
            }
        }
    }

    /**
     * Follows the list of entrants (US 03.05.01). A loading error gives nothing.
     *
     * @param Output gets every entrant now, and again whenever one changes
     * @return call remove() on it to stop following
     */
    fun retrieveAllEntrants(
        Output: (List<EntrantProfile>) -> Unit
    ): ListenerRegistration {
        return FirebaseSecurity.adminDB.collection("Users").whereEqualTo("role", "entrant")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val entrants = mutableListOf<EntrantProfile>()
                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val entrant = EntrantProfile(
                            Name = document.getString("Name") ?: "",
                            EmailAddress = document.getString("EmailAddress") ?: "",
                            PhoneNumber = document.getString("PhoneNumber") ?: "",
                            ProfilePicture = document.getString("ProfilePicture") ?: "",
                            uid = document.id,
                            fcmToken = document.getString("fcmToken") ?: ""
                        )

                        entrants.add(entrant)
                    }
                }
                Output(entrants)
            }
    }

    /**
     * Follows the list of campsite owners (US 03.05.01). A loading error gives nothing.
     *
     * @param output gets every owner now, and again whenever one changes
     * @return call remove() on it to stop following
     */
    fun retrieveAllOwners(output: (List<Owner>) -> Unit): ListenerRegistration {
        return FirebaseSecurity.adminDB.collection("Users").whereEqualTo("role", "owner")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val owners = mutableListOf<Owner>()
                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val owner = Owner(
                            Name = document.getString("Name") ?: "",
                            EmailAddress = document.getString("EmailAddress") ?: "",
                            ProfilePictureURL = document.getString("ProfilePictureURL") ?: "",
                            uid = document.id
                        )
                        owners.add(owner)
                    }
                }
                output(owners)
            }
    }

    /**
     * Deletes an entrant's profile and takes them off every waitlist, in one batch (US 03.02.01).
     *
     * @param uid the entrant's id
     * @param onDone gets true once it is all saved, false if it failed
     */
    fun deleteUser(
        uid: String,
        onDone: (Boolean) -> Unit
    ) {
        val db = FirebaseSecurity.adminDB
        db.collection("lotteries").whereArrayContains("waitingList", uid).get()
            .addOnSuccessListener { found ->
                val batch = db.batch()
                for (document in found.documents) {
                    batch.update(document.reference, "waitingList", FieldValue.arrayRemove(uid))
                }
                batch.delete(db.collection("Users").document(uid))
                batch.commit()
                    .addOnSuccessListener { onDone(true) }
                    .addOnFailureListener { onDone(false) }
            }
            .addOnFailureListener { onDone(false) }
    }

    /**
     * Loads every profile picture and campsite image (US 03.06.01).
     *
     * @param onResult gets every image, profile pictures first
     * @param onError gets a message to show if loading failed
     */
    fun gettingAllImages(
        onResult: (List<ImageAdmin>) -> Unit,
        onError: (String) -> Unit
    ) {
        val db = FirebaseSecurity.adminDB

        db.collection(("Users")).get().addOnSuccessListener { userResults ->
            val profilePic = userResults.documents.flatMap { doc ->
                // entrants and owners keep their picture in different fields
                listOf("ProfilePicture", "ProfilePictureURL").mapNotNull { field ->
                    val url = doc.getString(field)
                    if (url.isNullOrBlank()) {
                        null
                    } else {
                        ImageAdmin(
                            documentId = doc.id,
                            imageURL = url,
                            collection = "Users",
                            field = field,
                            label = imageLabel("Profile", doc.getString("Name"), doc.id)
                        )
                    }
                }
            }

            // here we ask for campsite images
            db.collection("campsites").get().addOnSuccessListener { campsiteResult ->
                val campsiteImages = campsiteResult.documents.mapNotNull { doc ->
                    val url = doc.getString("imageUrl")
                    if (url.isNullOrBlank()) {
                        null
                    } else {
                        ImageAdmin(
                            documentId = doc.id,
                            imageURL = url,
                            collection = "campsites",
                            field = "imageUrl",
                            label = imageLabel("Campsite", doc.getString("campsiteName"), doc.id)
                        )
                    }
                }
                onResult(profilePic + campsiteImages)
            }.addOnFailureListener { onError("Failed to get campsite Image:${it.message}") }

        }.addOnFailureListener { onError("Failed to get the profile image ") }

    }

    /**
     * What an image belongs to, e.g. "Campsite: Site 56A" (US 03.06.01).
     *
     * @param kind "Campsite" or "Profile"
     * @param name the campsite's or person's name, if there is one
     * @param id its Firestore id, shown when there is no name
     * @return the text for the image list
     */
    fun imageLabel(kind: String, name: String?, id: String): String =
        kind + ": " + if (name.isNullOrBlank()) id else name

    /**
     * Deletes one image from Storage, then clears the link to it (US 03.03.01).
     *
     * @param image the image to delete
     * @param onSuccess called once both are done
     * @param onError gets a message to show if either failed
     */
    fun ImageDelete(image: ImageAdmin, onSuccess: ()->Unit, onError:(String)->Unit){

        fun clearLink() {
            FirebaseSecurity.adminDB.collection(image.collection).document(image.documentId)
                .update(image.field,"").addOnSuccessListener {
                    onSuccess()
                 }.addOnFailureListener { error->
                     onError("The image link was not removed: ${error.message}")
                }
        }

        val file = try {
            FirebaseSecurity.adminStorage.getReferenceFromUrl(image.imageURL)
        } catch (e: IllegalArgumentException) {
            null // not one of our stored files, so only the link can be removed
        }
        if (file == null) {
            clearLink()
            return
        }
        file.delete().addOnSuccessListener { clearLink() }.addOnFailureListener { error->
            val alreadyGone = (error as? StorageException)?.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND
            if (alreadyGone) clearLink() else onError("Image not deleted: ${error.message}")
        }

    }

}
