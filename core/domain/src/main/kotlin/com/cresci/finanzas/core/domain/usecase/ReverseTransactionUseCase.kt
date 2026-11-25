package com.cresci.finanzas.core.domain.usecase

import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.model.Transaction

/**
 * Caso de uso: Anular o corregir un movimiento de caja.
 * Siguiendo el modelo inmutable, no elimina el registro, sino que
 * crea un asiento compensatorio (reverso) referenciando el ID original.
 */
class ReverseTransactionUseCase(
    private val repository: TransactionRepository,
) {
    suspend operator fun invoke(
        originalTransactionId: String,
        reason: String,
    ): Result<Transaction> = runCatching {
        repository.reverse(originalTransactionId, reason)
    }
}
