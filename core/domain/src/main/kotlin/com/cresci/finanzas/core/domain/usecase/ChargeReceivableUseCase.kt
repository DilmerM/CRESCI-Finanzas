package com.cresci.finanzas.core.domain.usecase

import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import kotlinx.datetime.LocalDate

/** Registrar un cargo (deuda) a un cliente fiado. */
class ChargeReceivableUseCase(
    private val repository: ReceivableRepository,
    private val idGenerator: () -> String,
) {
    suspend operator fun invoke(
        customerId: String,
        amount: Money,
        date: LocalDate,
        note: String = "",
    ): Result<ReceivableEntry> = runCatching {
        require(amount.isPositive()) { "El monto debe ser positivo" }
        val entry = ReceivableEntry(
            id         = idGenerator(),
            customerId = customerId,
            type       = ReceivableType.CHARGE,
            amount     = amount,
            date       = date,
            note       = note,
        )
        repository.save(entry)
        entry
    }
}
