package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for the checks before an owner signs in or signs up, and for which
 * accounts may use the owner screens (US 02.01.01, 03.07.01, 03.11.01).
 */
class OwnerAccessTest {

    @Test
    fun blankLoginIsRefusedBeforeFirebaseSeesIt() {
        assertNotNull(OwnerAccess.loginError("", ""))
        assertNotNull(OwnerAccess.loginError("olive@example.com", ""))
        assertNotNull(OwnerAccess.loginError("   ", "secret"))
        assertNull(OwnerAccess.loginError("olive@example.com", "secret"))
    }

    @Test
    fun signUpNeedsNamesAGoodEmailAndSixCharacters() {
        fun error(first: String = "Olive", last: String = "Grant", email: String = "olive@example.com", password: String = "secret") =
            OwnerAccess.signUpError(first, last, email, password)
        assertNull(error())
        assertNull(error(email = " olive@example.com "))
        assertEquals("Please enter your first and last name.", error(first = " "))
        assertEquals("Please enter your first and last name.", error(last = ""))
        assertEquals("Please enter a valid email.", error(email = "a@@b.ca"))
        assertEquals("The password needs at least 6 characters.", error(password = "12345"))
        assertNull(error(password = "123456"))
    }

    @Test
    fun onlyAnAccountWithAProfileMayUseTheOwnerScreens() {
        assertNull(OwnerAccess.profileError(true))
        assertNotNull(OwnerAccess.profileError(false))
    }
}
