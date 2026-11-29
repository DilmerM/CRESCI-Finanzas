package com.cresci.finanzas.feature.fiados

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.usecase.ChargeReceivableUseCase
import com.cresci.finanzas.core.domain.usecase.PayReceivableUseCase
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.UuidV7
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** Combina un cliente con su saldo actual fiado. */
data class CustomerWithBalance(
    val customer: Customer,
    val balance: Money,
)

/**
 * ViewModel para la pantalla principal de fiados.
 * Combina la lista de clientes con sus saldos en tiempo real.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FiadosViewModel(
    private val customerRepository: CustomerRepository,
    private val receivableRepository: ReceivableRepository,
    private val chargeReceivable: ChargeReceivableUseCase,
    private val payReceivable: PayReceivableUseCase,
    private val businessId: String,
) : ViewModel() {

    /** Lista de clientes con su saldo calculado en tiempo real */
    val customers: StateFlow<List<CustomerWithBalance>> =
        customerRepository.observeAll(businessId)
            .flatMapLatest { customerList ->
                if (customerList.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    // Combina el flow de cada cliente con su saldo
                    val balanceFlows: List<Flow<CustomerWithBalance>> = customerList.map { customer ->
                        receivableRepository.observeBalance(customer.id)
                            .map { balance -> CustomerWithBalance(customer, balance) }
                    }
                    combine(balanceFlows) { it.toList() }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    /** Agrega un nuevo cliente fiado */
    fun addCustomer(name: String, phone: String) {
        viewModelScope.launch {
            val customer = Customer(
                id         = UuidV7.generate(),
                businessId = businessId,
                name       = name.trim(),
                phone      = phone.trim(),
            )
            customerRepository.save(customer)
        }
    }

    /** Actualiza los datos de un cliente existente conservando su historial y saldo. */
    fun updateCustomer(existing: Customer, name: String, phone: String) {
        viewModelScope.launch {
            customerRepository.save(
                existing.copy(
                    name = name.trim(),
                    phone = phone.trim(),
                )
            )
        }
    }

    /** Registra un cargo (deuda nueva) a un cliente */
    fun charge(customerId: String, amountStr: String, note: String, date: LocalDate) {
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

    /** Registra un abono (pago) de un cliente */
    fun pay(customerId: String, amountStr: String, note: String, date: LocalDate) {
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
