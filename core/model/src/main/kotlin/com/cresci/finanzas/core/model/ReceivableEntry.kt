package com.cresci.finanzas.core.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class ReceivableType { CHARGE, PAYMENT }

/**
 * Cargo o abono en cuenta de un cliente fiado.
 * El saldo se calcula siempre como SUM(CHARGE) - SUM(PAYMENT).
 * Nunca se guarda un campo "saldo" para mantener consistencia.
 */
@Serializable
data class ReceivableEntry(
    val id: String,              // UUIDv7
    val customerId: String,
    val type: ReceivableType,
    val amount: Money,
    val date: LocalDate,
    val note: String = "",
    val syncedAt: Long? = null,
)
