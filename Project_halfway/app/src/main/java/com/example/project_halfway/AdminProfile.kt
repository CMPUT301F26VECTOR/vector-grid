package com.example.project_halfway

/**
 * Any account on the admin's list of profiles (US 03.05.01).
 *
 * Outstanding issues: None known.
 *
 * @property uid the account's id
 * @property name the person's name, or ""
 * @property email their email, or ""
 * @property phone their phone number, or ""
 * @property role "entrant", "owner" or "admin", or "" if it isn't set
 */
data class AdminProfile(
    val uid: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String
) {

    /** The role to show, e.g. "Campsite owner". */
    fun roleLabel(): String = when (role) {
        "entrant" -> "Entrant"
        OwnerAccess.ROLE_OWNER -> "Campsite owner"
        AdminAccess.ROLE_ADMIN -> "Admin"
        else -> "No role"
    }

    /** Builds profiles from Firestore. */
    companion object {
        /**
         * Builds a profile from a "Users" document. Missing values become "".
         *
         * @param uid the document's id
         * @param m the document's data
         * @return the profile
         */
        fun fromMap(uid: String, m: Map<String, Any>): AdminProfile = AdminProfile(
            uid = uid,
            name = m["Name"] as? String ?: "",
            email = m["EmailAddress"] as? String ?: "",
            phone = m["PhoneNumber"] as? String ?: "",
            role = m["role"] as? String ?: ""
        )
    }
}
