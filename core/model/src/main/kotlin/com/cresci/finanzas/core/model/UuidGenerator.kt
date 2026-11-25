package com.cresci.finanzas.core.model

import java.security.SecureRandom
import java.time.Instant

/**
 * Generador simple de UUIDv7 (time-ordered).
 * Compatible con Kotlin puro / KMP.
 * Proporciona ordenamiento cronológico natural en llaves primarias de SQLite/Postgres.
 */
object UuidV7 {
    private val random = SecureRandom()

    fun generate(): String {
        val epochMs = Instant.now().toEpochMilli()
        val randA = random.nextInt(0x0FFF)
        val randB = random.nextLong()

        // 48 bits timestamp
        val timeHigh = (epochMs ushr 16) and 0xFFFFFFFFL
        val timeMid = epochMs and 0xFFFFL

        // version 7 (0111) + 12 bits random
        val timeHiAndVersion = (0x7000 or (randA and 0x0FFF))

        // variant (10xx) + 62 bits random
        val clkSeqAndNode = (0x8000000000000000uL or (randB.toULong() and 0x3FFFFFFFFFFFFFFFuL)).toLong()

        return "%08x-%04x-%04x-%04x-%012x".format(
            timeHigh,
            timeMid,
            timeHiAndVersion,
            (clkSeqAndNode ushr 48) and 0xFFFFL,
            clkSeqAndNode and 0xFFFFFFFFFFFFL
        )
    }

    /** Extrae la marca temporal epoch-ms codificada en los primeros 48 bits de un UUIDv7. */
    fun extractEpochMillis(uuid: String): Long? {
        if (uuid.length < 15 || uuid[8] != '-' || uuid[13] != '-' || uuid[14] != '7') {
            return null
        }
        val hex48 = uuid.substring(0, 8) + uuid.substring(9, 13)
        return hex48.toLongOrNull(16)
    }
}
