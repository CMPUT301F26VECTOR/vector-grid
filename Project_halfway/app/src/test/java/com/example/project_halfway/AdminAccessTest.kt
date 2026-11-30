package com.example.project_halfway

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the admin role check and for an admin acting as an entrant or
 * owner (US 03.11.01). The role lookup is replaced, so no Firestore is used.
 */
class AdminAccessTest {

    @After
    fun tearDown() = AdminAccess.stopActing()

    private fun check(uid: String?, role: Result<String?>): AdminCheck? {
        var answer: AdminCheck? = null
        AdminAccess.checkRole(uid, loadRole = { _, onResult -> onResult(role) }) { answer = it }
        return answer
    }

    @Test
    fun onlyTheAdminRoleIsAllowed() {
        assertEquals(AdminCheck.ALLOWED, check("uid1", Result.success("admin")))
        for (role in listOf("owner", "entrant", "Admin", " admin", "", null)) {
            assertEquals("role $role", AdminCheck.NOT_ADMIN, check("uid1", Result.success(role)))
        }
    }

    @Test
    fun aFailedLookupIsNotAllowed() {
        assertEquals(AdminCheck.COULD_NOT_CHECK, check("uid1", Result.failure(Exception("offline"))))
    }

    @Test
    fun nobodySignedInIsNotAllowed_andNothingIsLookedUp() {
        for (uid in listOf(null, "", " ")) {
            var lookedUp = false
            var answer: AdminCheck? = null
            AdminAccess.checkRole(uid, loadRole = { _, _ -> lookedUp = true }) { answer = it }
            assertEquals(AdminCheck.NOT_ADMIN, answer)
            assertFalse(lookedUp)
        }
    }

    @Test
    fun onlyAnAllowedAccountGetsNoMessage() {
        assertNull(AdminAccess.messageFor(AdminCheck.ALLOWED))
        assertEquals("This account is not an admin.", AdminAccess.messageFor(AdminCheck.NOT_ADMIN))
        assertTrue(AdminAccess.messageFor(AdminCheck.COULD_NOT_CHECK)!!.isNotBlank())
    }

    @Test
    fun theAdminsSessionIsUsedOnlyWhileActing() {
        val pick = { AdminAccess.session({ "entrant" }, { "admin" }) }
        assertEquals("entrant", pick())
        AdminAccess.startActing()
        assertEquals("admin", pick())
        AdminAccess.stopActing()
        assertEquals("entrant", pick())
    }
}
