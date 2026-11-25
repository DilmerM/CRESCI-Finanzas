package com.cresci.finanzas.core.data.repository

import androidx.room.withTransaction
import com.cresci.finanzas.core.database.CresciDatabase
import com.cresci.finanzas.core.database.dao.OutboxDao
import com.cresci.finanzas.core.database.dao.ReceivableEntryDao
import com.cresci.finanzas.core.database.entity.OutboxEntity
import com.cresci.finanzas.core.database.entity.ReceivableEntryEntity
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.core.model.events.ReceivableCharged
import com.cresci.finanzas.core.model.events.ReceivablePaid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json

class ReceivableRepositoryImpl(
    private val receivableEntryDao: ReceivableEntryDao,
    private val outboxDao: OutboxDao,
    private val db: CresciDatabase,
    private val json: Json,
) : ReceivableRepository {

    override fun observeEntries(customerId: String): Flow<List<ReceivableEntry>> =
        receivableEntryDao.observeByCustomer(customerId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeBalance(customerId: String): Flow<Money> =
        receivableEntryDao.observeBalance(customerId).map { balanceMinor ->
            Money(amountMinor = balanceMinor ?: 0L)
        }

    override suspend fun save(entry: ReceivableEntry) {
        db.withTransaction {
            receivableEntryDao.insert(entry.toEntity())

            val now = Clock.System.now().toEpochMilliseconds()
            val (eventType, payloadJson) = when (entry.type) {
                ReceivableType.CHARGE -> {
                    val event = ReceivableCharged(
                        eventId = UuidV7.generate(),
                        occurredAt = now,
                        entryId = entry.id,
                        customerId = entry.customerId,
                        amountMinor = entry.amount.amountMinor,
                        currency = entry.amount.currency,
                        date = entry.date.toString(),
                        note = entry.note,
                    )
                    "ReceivableCharged" to json.encodeToString(ReceivableCharged.serializer(), event)
                }
                ReceivableType.PAYMENT -> {
                    val event = ReceivablePaid(
                        eventId = UuidV7.generate(),
                        occurredAt = now,
                        entryId = entry.id,
                        customerId = entry.customerId,
                        amountMinor = entry.amount.amountMinor,
                        currency = entry.amount.currency,
                        date = entry.date.toString(),
                        note = entry.note,
                    )
                    "ReceivablePaid" to json.encodeToString(ReceivablePaid.serializer(), event)
                }
            }

            outboxDao.insert(
                OutboxEntity(
                    id = UuidV7.generate(),
                    eventType = eventType,
                    payloadJson = payloadJson,
                    createdAt = now,
                )
            )
        }
    }
}

fun ReceivableEntryEntity.toDomain(): ReceivableEntry = ReceivableEntry(
    id = id,
    customerId = customerId,
    type = ReceivableType.valueOf(type),
    amount = Money(amountMinor, currency),
    date = LocalDate.parse(date),
    note = note,
    syncedAt = syncedAt,
)

fun ReceivableEntry.toEntity(): ReceivableEntryEntity = ReceivableEntryEntity(
    id = id,
    customerId = customerId,
    type = type.name,
    amountMinor = amount.amountMinor,
    currency = amount.currency,
    date = date.toString(),
    note = note,
    syncedAt = syncedAt,
)
