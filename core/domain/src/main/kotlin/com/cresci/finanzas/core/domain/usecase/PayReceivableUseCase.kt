package com.cresci.finanzas.core.domain.usecase

import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import kotlinx.datetime.LocalDate

/** Registrar un abono (pago) de un cliente a su deuda fiada. */
class PayReceivableUseCase(
    private val repository: ReceivableRepository,
    private val idGenerator: () -> String,
) {
    suspend operator fun invoke(
        customerId: String,
        amount: Money,
        date: LocalDate,
        note: String = "",
    ): Result<ReceivableEntry> = runCatching {
        require(amount.isPositive()) { "El monto del abono debe ser positivo" }
        val entry = ReceivableEntry(
            id         = idGenerator(),
            customerId = customerId,
            type       = ReceivableType.PAYMENT,
            amount     = amount,
            date       = date,
            note       = note,
        )
        repository.save(entry)
        entry
    }
}
