package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Patrón Outbox: cada escritura de negocio inserta una fila aquí
 * en la MISMA transacción de Room. core:sync las envía al backend.
 */
@Entity(tableName = "outbox")
data class OutboxEntity(
    @PrimaryKey val id: String,
    val eventType: String,    // "TransactionRecorded" | "ReceivableCharged" | "ReceivablePaid"
    val payloadJson: String,
    val attempts: Int = 0,
    val createdAt: Long,      // epoch-ms
)
