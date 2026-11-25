package com.cresci.finanzas.core.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class TransactionType { INCOME, EXPENSE }

/**
 * Movimiento de caja inmutable.
 * Las correcciones se hacen con un nuevo movimiento que referencia [reversesId].
 */
@Serializable
data class Transaction(
    val id: String,                       // UUIDv7
    val businessId: String,
    val type: TransactionType,
    val amount: Money,
    val date: LocalDate,
    val note: String = "",
    val reversesId: String? = null,       // ID del movimiento que corrige
    val syncedAt: Long? = null,           // epoch-ms, null = pendiente de sync
) {
    /** Marca temporal exacta en epoch-ms extraída del UUIDv7, si está disponible. */
    fun createdAtMillis(): Long? = UuidV7.extractEpochMillis(id)
}
