package com.example.project_halfway

import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseOptions
import com.google.firebase.storage.FirebaseStorage
/**
 * The app's Firebase connections, shared by every screen.
 *
 * There are two separate logins so an entrant and a campsite owner can be
 * signed in at the same time on one phone:
 * - auth / db: the entrant's login (anonymous device sign-in) and Firestore connection
 * - ownerAuth / ownerDb: the campsite owner's login (email and password) and
 *   Firestore connection, using a second Firebase app named "OwnerApp"
 *
 * - adminAuth / adminDB / adminStorage: the admin's login and connections, in a
 *   third Firebase app named "AdminPart"
 *
 * While an admin acts as an entrant or owner (AdminAccess.actingAsUser,
 * US 03.11.01), auth, db, ownerAuth, ownerDb and ownerStorage give back the
 * admin's session instead. The device's entrant login stays signed in underneath.
 *
 * **AI assistance (Varun Talwar):** made with the help of OpenAI ChatGPT on
 * 2026-10-21, for the syntax and the setup around it. Creating two instances of
 * the same database, so that the entrant and the campsite owner have different
 * sessions (and the admin can be added next), was Varun's idea; ChatGPT was shown
 * his code and helped him modify it. Prompt: "can you provide me syntax and of how
 * to have two differnt sessions with what i have implemented so far for this
 * project and how implement this context"
 *
 * Outstanding issues: none known.
 */
object FirebaseSecurity {

    // Entrant session
    private val entrantAuth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    private val entrantDb: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    /** The entrant's Firebase login, or the admin's while an admin acts as a user. */
    val auth: FirebaseAuth
        get() = AdminAccess.session({ entrantAuth }, { adminAuth })

    /** Firestore, signed in as the entrant, or as the admin while an admin acts as a user. */
    val db: FirebaseFirestore
        get() = AdminAccess.session({ entrantDb }, { adminDB })

   //owner session
    private val ownerApp: FirebaseApp by lazy {
        val defaultApp = FirebaseApp.getInstance()

        FirebaseApp.getApps(defaultApp.applicationContext)
            .find { it.name == "OwnerApp" }
            ?: FirebaseApp.initializeApp(
                defaultApp.applicationContext,
                defaultApp.options,
                "OwnerApp"
            )!!
    }

    private val realOwnerAuth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance(ownerApp)
    }

    private val realOwnerDb: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(ownerApp)
    }

    private val realOwnerStorage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance(ownerApp)
    }

    /** The campsite owner's Firebase login (email and password), or the admin's while an admin acts as a user. */
    val ownerAuth: FirebaseAuth
        get() = AdminAccess.session({ realOwnerAuth }, { adminAuth })

    /** Firestore, signed in as the campsite owner, or as the admin while an admin acts as a user. */
    val ownerDb: FirebaseFirestore
        get() = AdminAccess.session({ realOwnerDb }, { adminDB })

    /** Storage, signed in as the campsite owner, or as the admin while an admin acts as a user. */
    val ownerStorage: FirebaseStorage
        get() = AdminAccess.session({ realOwnerStorage }, { adminStorage })

    //third session for admin
    //here we will create a session for the Admin part
    //this part will be very similar to the campsite owner part
    //above

    private val AdminPart: FirebaseApp by lazy { // by lazy means we don't initalize the fbapp  unitl needed
        val defaultApp = FirebaseApp.getInstance()
        //until the find we just look if admin part already exists thats why we have find part
        // if it doesn't find admin part it returns null and so we intialize the app
        FirebaseApp.getApps(defaultApp.applicationContext).find { it.name == "AdminPart" }
            ?: FirebaseApp.initializeApp(
                defaultApp.applicationContext,//here we are jsut creating the app since it doesnt exits
                defaultApp.options,//or the find has returned a null to us
                "AdminPart"
            )!!
    }
        val adminAuth: FirebaseAuth by lazy{
            FirebaseAuth.getInstance(AdminPart)
        }
        val adminDB: FirebaseFirestore by lazy{
            FirebaseFirestore.getInstance(AdminPart)
        }
        val adminStorage: FirebaseStorage by lazy{
            FirebaseStorage.getInstance(AdminPart)
        }



}