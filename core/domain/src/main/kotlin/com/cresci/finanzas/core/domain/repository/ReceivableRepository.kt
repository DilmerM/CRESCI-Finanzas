package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import kotlinx.coroutines.flow.Flow

interface ReceivableRepository {
    fun observeEntries(customerId: String): Flow<List<ReceivableEntry>>
    /** Saldo calculado (nunca persistido). */
    fun observeBalance(customerId: String): Flow<Money>
    suspend fun save(entry: ReceivableEntry)
}
