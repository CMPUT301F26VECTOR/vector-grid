package com.example.project_halfway

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests for turning a message into Firestore values and back (US 01.14.01). */
class OwnerMessageRepositoryTest {

    @Test
    fun toMap_savesEveryFieldAndTrimsTheText() {
        val message = Message("", "res1", "entrant1", "  Hello owner  ", 5L)
        val map = MessageRepository.toMap(message)
        assertEquals("res1", map["reservationId"])
        assertEquals("entrant1", map["senderId"])
        assertEquals("Hello owner", map["text"])
        assertEquals(5L, map["createdAt"])
    }

    @Test
    fun fromMap_buildsTheMessageBack() {
        val map = mapOf<String, Any>(
            "reservationId" to "res1",
            "senderId" to "entrant1",
            "text" to "Hello owner",
            "createdAt" to 5L
        )
        val message = MessageRepository.fromMap("doc1", map)
        assertEquals("doc1", message.id)
        assertEquals("res1", message.reservationId)
        assertEquals("entrant1", message.senderId)
        assertEquals("Hello owner", message.text)
        assertEquals(5L, message.createdAt)
    }

    @Test
    fun fromMap_missingValuesBecomeBlanksAndZero() {
        val message = MessageRepository.fromMap("doc2", emptyMap())
        assertEquals("", message.text)
        assertEquals("", message.senderId)
        assertEquals(0L, message.createdAt)
    }

    @Test
    fun fromMap_readsTheSenderOfAnOlderMessage() {
        assertEquals("entrant1", MessageRepository.fromMap("doc3", mapOf("entrantId" to "entrant1")).senderId)
    }

    private fun message(id: String, sender: String, time: Long, under: String = "res1") = Message(id, under, sender, "text $id", time)

    private fun merged(current: List<Message>, older: List<Message>, entrant: String = "amy") =
        MessageRepository.mergeThread(current, older, entrant).map { it.id }

    @Test
    fun aThreadIsOldestFirst_withTheEntrantsOlderMessages() {
        val current = listOf(message("new", "amy", 30L), message("reply", "res1", 40L))
        assertEquals(listOf("old", "new", "reply"), merged(current, listOf(message("old", "amy", 10L, "lot1"))))
    }

    @Test
    fun otherWinnersAndOldOwnerMessagesAreLeftOut() {
        val older = listOf(message("ben", "ben", 5L, "lot1"), message("owner", "lot1", 6L, "lot1"), message("amy", "amy", 7L, "lot1"))
        assertEquals(listOf("amy"), merged(emptyList(), older))
    }

    @Test
    fun aMessageInBothListsShowsOnce_andNoEntrantMeansNoOlderOnes() {
        val same = message("m1", "amy", 5L)
        assertEquals(listOf("m1"), merged(listOf(same), listOf(same)))
        assertEquals(emptyList<String>(), merged(emptyList(), listOf(message("x", "", 1L, "lot1")), entrant = ""))
    }
}
