package com.cresci.finanzas.feature.fiados

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.usecase.ChargeReceivableUseCase
import com.cresci.finanzas.core.domain.usecase.PayReceivableUseCase
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong

/**
 * ViewModel para la pantalla de detalle de un cliente fiado.
 * Expone los datos del cliente, el historial de movimientos y el saldo actual.
 */
class CustomerDetailViewModel(
    private val customerRepository: CustomerRepository,
    private val receivableRepository: ReceivableRepository,
    private val chargeReceivable: ChargeReceivableUseCase,
    private val payReceivable: PayReceivableUseCase,
    val customerId: String,
) : ViewModel() {

    private val _customer = MutableStateFlow<Customer?>(null)
    val customer: StateFlow<Customer?> = _customer.asStateFlow()

    init {
        loadCustomer()
    }

    /** Historial de movimientos del cliente */
    val entries: StateFlow<List<ReceivableEntry>> =
        receivableRepository.observeEntries(customerId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    /** Saldo actual calculado del cliente */
    val balance: StateFlow<Money> =
        receivableRepository.observeBalance(customerId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = Money(0L),
            )

    private fun loadCustomer() {
        viewModelScope.launch {
            _customer.value = customerRepository.findById(customerId)
        }
    }

    /** Actualiza el nombre o teléfono del cliente y refresca el estado mostrado. */
    fun updateCustomer(name: String, phone: String) {
        val current = _customer.value ?: return
        viewModelScope.launch {
            val updated = current.copy(
                name = name.trim(),
                phone = phone.trim(),
            )
            customerRepository.save(updated)
            _customer.value = updated
        }
    }

    /** Registra un cargo (deuda nueva) al cliente */
    fun charge(amountStr: String, note: String, date: LocalDate) {
        val amountMinor = parsarMonto(amountStr) ?: return
        viewModelScope.launch {
            chargeReceivable(
                customerId = customerId,
                amount     = Money(amountMinor),
                date       = date,
                note       = note,
            )
        }
    }

    /** Registra un abono (pago) del cliente */
    fun pay(amountStr: String, note: String, date: LocalDate) {
        val amountMinor = parsarMonto(amountStr) ?: return
        viewModelScope.launch {
            payReceivable(
                customerId = customerId,
                amount     = Money(amountMinor),
                date       = date,
                note       = note,
            )
        }
    }

    /** Convierte una cadena de texto a centavos (ej. "150.50" → 15050) */
    private fun parsarMonto(amountStr: String): Long? {
        return amountStr.trim().replace(",", ".").toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
    }
}
