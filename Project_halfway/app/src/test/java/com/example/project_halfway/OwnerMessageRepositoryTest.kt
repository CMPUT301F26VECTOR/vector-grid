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
}
