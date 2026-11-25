package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Resumen acumulado de ingresos y gastos calculado desde almacenamiento local. */
data class TransactionTotals(
    val totalIncome: Money,
    val totalExpense: Money,
) {
    val balance: Money get() = Money(totalIncome.amountMinor - totalExpense.amountMinor)
}

/**
 * Puerto de acceso a movimientos de caja.
 * La implementación vive en core:data y nunca se expone a los features.
 */
interface TransactionRepository {
    fun observeAll(businessId: String): Flow<List<Transaction>>
    fun observeFiltered(
        businessId: String,
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int,
    ): Flow<List<Transaction>>
    fun observeTotals(businessId: String): Flow<TransactionTotals>
    suspend fun save(transaction: Transaction)
    /** Devuelve un movimiento compensatorio y lo persiste. */
    suspend fun reverse(transactionId: String, note: String): Transaction
    /** Elimina un movimiento de la base de datos de manera definitiva. */
    suspend fun delete(transactionId: String)
}
