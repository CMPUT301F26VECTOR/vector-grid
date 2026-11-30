package com.example.project_halfway

import com.google.firebase.firestore.Source

/**
 * Signs campsite owners in and makes their accounts. Checks what was typed first,
 * because Firebase throws on blank text, and refuses accounts whose profile was removed.
 *
 * Used for US 02.01.01, and US 03.07.01 (a removed owner can't sign in again).
 *
 * Outstanding issues: this is checked on the phone only.
 */
object OwnerAccess {

    /** The role an owner's "Users" document has. */
    const val ROLE_OWNER = "owner"

    /**
     * Checks what was typed on the login screen.
     *
     * @param email the email
     * @param password the password
     * @return a message to show, or null if it can be sent
     */
    fun loginError(email: String, password: String): String? =
        if (email.isBlank() || password.isBlank()) "Please enter your email and password." else null

    /**
     * Checks what was typed on the sign-up screen.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @param email the email
     * @param password the password; Firebase needs at least 6 characters
     * @return a message for the first problem, or null if it can be sent
     */
    fun signUpError(firstName: String, lastName: String, email: String, password: String): String? = when {
        firstName.isBlank() || lastName.isBlank() -> "Please enter your first and last name."
        !ProfileValidator.isValidEmail(email.trim()) -> "Please enter a valid email."
        password.length < 6 -> "The password needs at least 6 characters."
        else -> null
    }

    /**
     * Says whether an account may use the owner screens.
     *
     * Only accounts made with an email can get this far, because entrants sign in with
     * their device. So the role isn't checked: an admin can be an owner too (US 03.11.01),
     * and owner accounts made before Nov 2, 2026 were saved with role "entrant". An
     * account with no profile was removed by an admin (US 03.07.01).
     *
     * @param hasProfile true if the account has a "Users" document
     * @return a message to show, or null if it may
     */
    fun profileError(hasProfile: Boolean): String? =
        if (hasProfile) null else "This account has no profile. It may have been removed."

    /**
     * Signs an owner in. An account with no profile is signed out again.
     *
     * @param email the owner's email
     * @param password the owner's password
     * @param onDone gets null once they are in, or a message to show
     */
    fun signIn(email: String, password: String, onDone: (String?) -> Unit) {
        val auth = FirebaseSecurity.ownerAuth
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { signedIn ->
                val uid = signedIn.user?.uid ?: ""
                FirebaseSecurity.ownerDb.collection("Users").document(uid).get(Source.SERVER)
                    .addOnSuccessListener { profile ->
                        val problem = profileError(profile.exists())
                        if (problem != null) auth.signOut()
                        onDone(problem)
                    }
                    .addOnFailureListener {
                        auth.signOut()
                        onDone("Could not check this account. Check your connection and try again.")
                    }
            }
            .addOnFailureListener { onDone(it.localizedMessage ?: "Login failed") }
    }

    /**
     * Makes an owner's account and profile. If the profile can't be saved, the
     * account is removed again so the email can be reused.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @param email the email
     * @param password the password
     * @param onDone gets null once both are made, or a message to show
     */
    fun signUp(firstName: String, lastName: String, email: String, password: String, onDone: (String?) -> Unit) {
        FirebaseSecurity.ownerAuth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { created ->
                val user = created.user
                if (user == null) {
                    onDone("Could not create the account, please try again.")
                    return@addOnSuccessListener
                }
                val profile = mapOf(
                    "Name" to "${firstName.trim()} ${lastName.trim()}",
                    "EmailAddress" to email.trim(),
                    "ProfilePictureURL" to "",
                    "uid" to user.uid,
                    "role" to ROLE_OWNER
                )
                FirebaseSecurity.ownerDb.collection("Users").document(user.uid).set(profile)
                    .addOnSuccessListener { onDone(null) }
                    .addOnFailureListener {
                        user.delete()
                        onDone("Could not save your profile, please try again.")
                    }
            }
            .addOnFailureListener { onDone(it.localizedMessage ?: "Could not create the account.") }
    }
}
