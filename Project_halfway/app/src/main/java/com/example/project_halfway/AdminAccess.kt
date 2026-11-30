package com.example.project_halfway

import com.google.firebase.firestore.Source

/** The answer to "may this account open the admin screens?" (US 03.11.01). */
enum class AdminCheck {
    /** The account's profile has role "admin". */
    ALLOWED,

    /** The account has no profile, or its role is something else. */
    NOT_ADMIN,

    /** The role couldn't be read, for example with no internet. Treated as not allowed. */
    COULD_NOT_CHECK
}

/**
 * Decides who is an admin, and lets an admin use the entrant and campsite
 * owner screens with their admin account (US 03.11.01).
 *
 * How the role check works:
 * 1. The admin signs in with email and password on the admin login screen
 *    (FirebaseSecurity.adminAuth).
 * 2. checkRole reads that account's document in the Firestore "Users"
 *    collection, from the server so an old saved copy can't be used.
 * 3. Only the exact role "admin" opens the admin home. Any other role, a
 *    missing profile, or a failed read signs the account out again and shows
 *    a message (signInAsAdmin). Owners have role "owner" and entrants have
 *    role "entrant", so neither can see the admin features.
 *
 * How an admin acts as an entrant or an owner: the app has three Firebase
 * sessions (see FirebaseSecurity). While actingAsUser is true, the entrant and
 * owner sessions both give back the admin's session, so every screen works
 * unchanged with the admin's own user id. It is only on between startActing
 * and stopActing, and the phone's own entrant login is never touched.
 *
 * Outstanding issues: the app never creates an admin, so role "admin" has to
 * be set on the account's "Users" document in the Firebase console. The check
 * runs on the phone, so the Firestore security rules must enforce the role
 * too. actingAsUser is kept in memory only; restarting the app turns it off.
 */
object AdminAccess {

    /** The role an admin's "Users" document must have. */
    const val ROLE_ADMIN = "admin"

    /** True while an admin is using the entrant or owner screens. */
    @Volatile
    var actingAsUser: Boolean = false
        private set

    /** Starts using the admin's session on the entrant and owner screens. */
    fun startActing() {
        actingAsUser = true
    }

    /** Goes back to the normal entrant and owner sessions. */
    fun stopActing() {
        actingAsUser = false
    }

    /**
     * Picks which session a screen gets.
     *
     * @param normal gives the entrant's or owner's own session
     * @param admin gives the admin's session
     * @return the admin's session while actingAsUser, otherwise the normal one
     */
    fun <T> session(normal: () -> T, admin: () -> T): T = if (actingAsUser) admin() else normal()

    /**
     * Tells whether a role is the admin role.
     *
     * @param role the role in the account's profile, or null if it has none
     * @return true only for exactly "admin"
     */
    fun isAdminRole(role: String?): Boolean = role == ROLE_ADMIN

    /**
     * Checks whether a signed in account is an admin.
     *
     * @param uid the account's id, or null if nobody is signed in
     * @param loadRole reads the role; gets a success with the role (or null if
     * there is none) or a failure. Firestore by default, replaced in tests
     * @param onResult gets the answer
     */
    fun checkRole(
        uid: String?,
        loadRole: (String, (Result<String?>) -> Unit) -> Unit = ::loadRoleFromFirestore,
        onResult: (AdminCheck) -> Unit
    ) {
        if (uid.isNullOrBlank()) {
            onResult(AdminCheck.NOT_ADMIN)
            return
        }
        loadRole(uid) { result ->
            onResult(
                when {
                    result.isFailure -> AdminCheck.COULD_NOT_CHECK
                    isAdminRole(result.getOrNull()) -> AdminCheck.ALLOWED
                    else -> AdminCheck.NOT_ADMIN
                }
            )
        }
    }

    private fun loadRoleFromFirestore(uid: String, onResult: (Result<String?>) -> Unit) {
        FirebaseSecurity.adminDB.collection("Users").document(uid).get(Source.SERVER)
            .addOnSuccessListener { onResult(Result.success(it.getString("role"))) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    /**
     * Signs in on the admin login screen and checks the role. An account that
     * isn't an admin is signed out again.
     *
     * @param email the admin's email
     * @param password the admin's password
     * @param onDone gets null once the admin is in, or a message to show
     */
    fun signInAsAdmin(email: String, password: String, onDone: (String?) -> Unit) {
        FirebaseSecurity.adminAuth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { signedIn ->
                checkRole(signedIn.user?.uid) { check ->
                    if (check != AdminCheck.ALLOWED) FirebaseSecurity.adminAuth.signOut()
                    onDone(messageFor(check))
                }
            }
            .addOnFailureListener { onDone(it.localizedMessage ?: "Login failed") }
    }

    /**
     * The message for a check's answer.
     *
     * @param check the answer
     * @return the text for the login screen, or null when the account is allowed
     */
    fun messageFor(check: AdminCheck): String? = when (check) {
        AdminCheck.ALLOWED -> null
        AdminCheck.NOT_ADMIN -> "This account is not an admin."
        AdminCheck.COULD_NOT_CHECK -> "Could not check this account. Check your connection and try again."
    }
}
