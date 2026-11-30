package com.example.project_halfway

/**
 * An administrator account, who can look after every entrant, owner,
 * campsite and uploaded image in the app (planned from the CRC cards).
 *
 * Not used by any screen; admins sign in with Firebase Authentication (see AdminAccess).
 *
 * Outstanding issues: None known.
 *
 * @property Name the admin's name
 * @property Password the admin's password
 * @property EmailAddress the admin's email address
 * @property profilePicURL link to the admin's profile picture
 * @property allEntrants every entrant profile the admin can manage
 * @property allOwnersClass every campsite owner the admin can manage
 * @property allCampsitesClass every campsite the admin can manage
 */
class Admin (
    private val Name:String,
    private val Password:String,
    private val EmailAddress:String,
    private val profilePicURL: String,
    private val allEntrants: AllEntrants,
    private val allOwnersClass: AllOwners,
    private val allCampsitesClass: AllCampsites
)



