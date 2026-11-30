package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for an owner's message about a reservation (US 02.12.01): the entrant's
 * notification and the admin log entry (US 03.12.01).
 */
class OwnerReservationMessageTest {

    private val reservation = Reservation("res1", "ent_amy", "lot1", "camp1", "2099-05-01", "2099-05-03", 1L)
    private val fromOwner = Message("m1", "res1", "res1", " The gate code is 4821 ", 200L)
    private val fromEntrant = Message("m2", "res1", "ent_amy", "When can we arrive?", 100L)

    private fun logs(messages: List<Message>) = NotificationHelper.ownerReservationMessages(
        messages, mapOf("res1" to reservation), mapOf("camp1" to "owner1")
    )

    /** The entrant is told what the owner wrote, about which campsite, and by whom. */
    @Test
    fun theEntrantIsNotified() {
        val n = EntrantNotification.forOwnerMessage(fromOwner, "ent_amy", "camp1", "owner1", emptySet())!!
        assertEquals("ent_amy", n.entrantId)
        assertEquals("camp1", n.campsiteId)
        assertEquals("owner1", n.senderId)
        assertEquals("The gate code is 4821", n.message)
        assertEquals(200L, n.sentAt)
        assertTrue(n.isOwnerMessage())
        assertEquals("Message from campsite owner", n.title())
    }

    /** Someone who turned notifications off gets none (US 01.10.01). */
    @Test
    fun anEntrantWhoOptedOutIsNotNotified() {
        assertNull(EntrantNotification.forOwnerMessage(fromOwner, "ent_amy", "camp1", "owner1", setOf("ent_amy")))
    }

    /** If the setting couldn't be checked, nothing is sent against the entrant's wishes. */
    @Test
    fun noNotificationWhenTheSettingIsUnknown() {
        assertNull(EntrantNotification.forOwnerMessage(fromOwner, "ent_amy", "camp1", "owner1", null))
    }

    /** The admin log shows the owner, entrant, campsite, message and date. */
    @Test
    fun theAdminLogHasTheDetails() {
        val n = logs(listOf(fromOwner)).single()
        assertEquals("owner1", n.senderId)
        assertEquals("ent_amy", n.entrantId)
        assertEquals("camp1", n.campsiteId)
        assertEquals(fromOwner.text, n.message)
        assertEquals(200L, n.sentAt)
        assertTrue(n.isOwnerMessage())
    }

    /** What the entrant wrote is not an owner message. */
    @Test
    fun entrantsMessagesAreLeftOut() {
        assertEquals(listOf("m1"), logs(listOf(fromEntrant, fromOwner)).map { it.id })
    }

    /** The newest message is first. */
    @Test
    fun newestFirst() {
        val later = Message("m3", "res1", "res1", "See you soon", 300L)
        assertEquals(listOf("m3", "m1"), logs(listOf(fromOwner, later)).map { it.id })
    }

    /** A message whose reservation was deleted is still listed. */
    @Test
    fun aDeletedReservationsMessageIsKept() {
        val n = logs(listOf(Message("m4", "gone", "gone", "Hello", 1L))).single()
        assertEquals("Hello", n.message)
        assertEquals("", n.entrantId)
        assertEquals("", n.senderId)
    }

    /** A message with no reservation or sender isn't taken for an owner's. */
    @Test
    fun blankIdsAreLeftOut() {
        assertTrue(logs(listOf(Message("m5", "", "", "Hello", 1L))).isEmpty())
    }

    private val sent = mutableListOf<EntrantNotification>()
    private var answer: Boolean? = null

    private fun send(saves: Boolean = true, off: Set<String>? = emptySet(), entrantId: String = "ent_amy") =
        MessageRepository.saveFromOwner(
            fromOwner, entrantId, "camp1", ownerId = "owner1",
            saveMessage = { _, done -> done(saves) },
            loadOff = { _, onResult -> onResult(off) },
            notify = { sent.add(it) },
            onDone = { answer = it }
        )

    /** Sending saves the message, then notifies the entrant once. */
    @Test
    fun sendingNotifiesTheEntrantOnce() {
        send()
        assertEquals(true, answer)
        assertEquals(listOf("ent_amy"), sent.map { it.entrantId })
    }

    /** A message that wasn't saved is reported, and nobody is notified. */
    @Test
    fun aFailedSendNotifiesNobody() {
        send(saves = false)
        assertEquals(false, answer)
        assertTrue(sent.isEmpty())
    }

    /** The message still counts as sent when the entrant opted out of notifications. */
    @Test
    fun optingOutDoesNotStopTheMessage() {
        send(off = setOf("ent_amy"))
        assertEquals(true, answer)
        assertTrue(sent.isEmpty())
    }

    /** Without an entrant there is nobody to notify. */
    @Test
    fun noEntrantMeansNoNotification() {
        send(entrantId = "")
        assertEquals(true, answer)
        assertTrue(sent.isEmpty())
    }
}
