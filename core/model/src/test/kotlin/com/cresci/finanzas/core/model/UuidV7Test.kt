package com.cresci.finanzas.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidV7Test {

    @Test
    fun extractEpochMillis_recoversEmbeddedTimestampFromGeneratedUuidV7() {
        val before = System.currentTimeMillis()
        val id = UuidV7.generate()
        val after = System.currentTimeMillis()

        val extracted = UuidV7.extractEpochMillis(id)
        assertNotNull(extracted)
        assertTrue(extracted!! in before..after)
    }

    @Test
    fun extractEpochMillis_returnsNullForNonV7OrInvalidUuid() {
        assertNull(UuidV7.extractEpochMillis(""))
        assertNull(UuidV7.extractEpochMillis("short-id"))
        // UUIDv4 has '4' at version index 14 instead of '7'
        assertNull(UuidV7.extractEpochMillis("550e8400-e29b-41d4-a716-446655440000"))
    }

    @Test
    fun extractEpochMillis_preservesChronologicalSortOrderInHexString() {
        val older = "0194abcd-0000-7000-8000-000000000001"
        val newer = "0194abcd-0010-7000-8000-000000000001"

        val olderMs = UuidV7.extractEpochMillis(older)!!
        val newerMs = UuidV7.extractEpochMillis(newer)!!

        assertTrue(newer > older)
        assertEquals(16L, newerMs - olderMs)
    }
}
