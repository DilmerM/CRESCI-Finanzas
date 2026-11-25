package com.cresci.finanzas.core.domain.usecase

import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.datetime.LocalDate

/**
 * Caso de uso: registrar un ingreso o gasto.
 * Genera el ID, valida el monto y delega al repositorio.
 */
class RecordTransactionUseCase(
    private val repository: TransactionRepository,
    private val idGenerator: () -> String,
    private val businessId: String,
) {
    suspend operator fun invoke(
        type: TransactionType,
        amount: Money,
        date: LocalDate,
        note: String = "",
    ): Result<Transaction> = runCatching {
        require(amount.isPositive()) { "El monto debe ser positivo" }
        val tx = Transaction(
            id         = idGenerator(),
            businessId = businessId,
            type       = type,
            amount     = amount,
            date       = date,
            note       = note,
        )
        repository.save(tx)
        tx
    }
}
