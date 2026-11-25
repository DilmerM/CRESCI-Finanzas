package com.cresci.finanzas.core.data.repository

import androidx.room.withTransaction
import com.cresci.finanzas.core.database.CresciDatabase
import com.cresci.finanzas.core.database.dao.OutboxDao
import com.cresci.finanzas.core.database.dao.TransactionDao
import com.cresci.finanzas.core.database.entity.OutboxEntity
import com.cresci.finanzas.core.database.entity.TransactionEntity
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.domain.repository.TransactionTotals
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.core.model.events.TransactionRecorded
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json

/**
 * Implementación de [TransactionRepository] que persiste en Room y
 * registra eventos en la tabla `outbox` (patrón Outbox) dentro de la
 * misma transacción atómica de base de datos.
 */
class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao,
    private val outboxDao: OutboxDao,
    private val db: CresciDatabase,
    private val json: Json,
) : TransactionRepository {

    /** Observa todos los movimientos de un negocio, ordenados de más reciente a más antiguo. */
    override fun observeAll(businessId: String): Flow<List<Transaction>> =
        transactionDao.observeAll(businessId).map { entities ->
            entities.map { it.toDomain() }
        }

    /** Observa movimientos paginados dentro de un rango de fechas, ordenados del más reciente al más antiguo. */
    override fun observeFiltered(
        businessId: String,
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int,
    ): Flow<List<Transaction>> =
        transactionDao.observeFilteredLimited(
            businessId = businessId,
            startDate = startDate.toString(),
            endDate = endDate.toString(),
            limit = limit,
        ).map { entities ->
            entities.map { it.toDomain() }
        }

    /** Observa los totales acumulados calculados directamente en SQLite. */
    override fun observeTotals(businessId: String): Flow<TransactionTotals> =
        transactionDao.observeTotals(businessId).map { totals ->
            TransactionTotals(
                totalIncome = Money(totals.totalIncomeMinor),
                totalExpense = Money(totals.totalExpenseMinor),
            )
        }

    /**
     * Persiste [transaction] e inserta el evento [TransactionRecorded] en el outbox,
     * todo dentro de una sola transacción de Room para garantizar consistencia.
     */
    override suspend fun save(transaction: Transaction) {
        db.withTransaction {
            // 1. Insertar el movimiento de caja
            transactionDao.insert(transaction.toEntity())

            // 2. Crear el evento de dominio para el outbox
            val evento = TransactionRecorded(
                eventId       = UuidV7.generate(),
                occurredAt    = Clock.System.now().toEpochMilliseconds(),
                transactionId = transaction.id,
                businessId    = transaction.businessId,
                type          = transaction.type,
                amountMinor   = transaction.amount.amountMinor,
                currency      = transaction.amount.currency,
                date          = transaction.date.toString(),
                note          = transaction.note,
                reversesId    = transaction.reversesId,
            )

            // 3. Serializar y guardar en outbox
            val payloadJson = json.encodeToString(TransactionRecorded.serializer(), evento)
            outboxDao.insert(
                OutboxEntity(
                    id          = evento.eventId,
                    eventType   = "TransactionRecorded",
                    payloadJson = payloadJson,
                    createdAt   = evento.occurredAt,
                )
            )
        }
    }

    /**
     * Busca el movimiento original y crea uno compensatorio con tipo opuesto.
     * El movimiento de reversión se guarda (y el evento correspondiente va al outbox).
     *
     * @throws IllegalArgumentException si no existe un movimiento con [transactionId]
     */
    override suspend fun reverse(transactionId: String, note: String): Transaction {
        val original = transactionDao.findById(transactionId)
            ?: throw IllegalArgumentException("No se encontró el movimiento con id=$transactionId")

        // Tipo opuesto: INCOME → EXPENSE, EXPENSE → INCOME
        val tipoOpuesto = when (TransactionType.valueOf(original.type)) {
            TransactionType.INCOME  -> TransactionType.EXPENSE
            TransactionType.EXPENSE -> TransactionType.INCOME
        }

        val hoy = Clock.System.todayIn(TimeZone.currentSystemDefault())

        val reversion = Transaction(
            id          = UuidV7.generate(),
            businessId  = original.businessId,
            type        = tipoOpuesto,
            amount      = Money(original.amountMinor, original.currency),
            date        = hoy,
            note        = note,
            reversesId  = transactionId,
            syncedAt    = null,
        )

        save(reversion)
        return reversion
    }

    /**
     * Elimina un movimiento de caja definitivamente de la base de datos local.
     */
    override suspend fun delete(transactionId: String) {
        transactionDao.deleteById(transactionId)
    }
}

// ---------------------------------------------------------------------------
// Mappers: Entity ↔ Domain
// ---------------------------------------------------------------------------

/** Convierte una entidad de Room al modelo de dominio [Transaction]. */
fun TransactionEntity.toDomain(): Transaction = Transaction(
    id         = id,
    businessId = businessId,
    type       = TransactionType.valueOf(type),
    amount     = Money(amountMinor, currency),
    date       = LocalDate.parse(date),
    note       = note,
    reversesId = reversesId,
    syncedAt   = syncedAt,
)

/** Convierte el modelo de dominio [Transaction] a su entidad de Room. */
fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id         = id,
    businessId = businessId,
    type       = type.name,
    amountMinor = amount.amountMinor,
    currency   = amount.currency,
    date       = date.toString(),
    note       = note,
    reversesId = reversesId,
    syncedAt   = syncedAt,
)
