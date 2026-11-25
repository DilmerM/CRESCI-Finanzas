package com.cresci.finanzas.core.model.events

import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.serialization.Serializable

/**
 * Eventos de dominio generados localmente.
 * Se serializan a JSON y se guardan en la tabla `outbox` dentro de la misma
 * transacción de Room, para luego ser enviados al backend vía core:sync.
 */
@Serializable
sealed interface CresciEvent {
    val eventId: String
    val occurredAt: Long // epoch-ms
}

@Serializable
data class TransactionRecorded(
    override val eventId: String,
    override val occurredAt: Long,
    val transactionId: String,
    val businessId: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currency: String,
    val date: String,
    val note: String,
    val reversesId: String? = null,
) : CresciEvent

@Serializable
data class ReceivableCharged(
    override val eventId: String,
    override val occurredAt: Long,
    val entryId: String,
    val customerId: String,
    val amountMinor: Long,
    val currency: String,
    val date: String,
    val note: String,
) : CresciEvent

@Serializable
data class ReceivablePaid(
    override val eventId: String,
    override val occurredAt: Long,
    val entryId: String,
    val customerId: String,
    val amountMinor: Long,
    val currency: String,
    val date: String,
    val note: String,
) : CresciEvent
