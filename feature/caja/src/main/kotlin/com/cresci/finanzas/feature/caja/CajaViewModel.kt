package com.cresci.finanzas.feature.caja

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.domain.usecase.RecordTransactionUseCase
import com.cresci.finanzas.core.domain.usecase.ReverseTransactionUseCase
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.math.roundToLong

private const val MOVEMENTS_PAGE_SIZE = 4

enum class MovementFilter(val label: String) {
    HOY("Hoy"),
    SEMANA("Semana"),
    MES("Mes"),
}

private data class MovementsQuery(
    val filter: MovementFilter = MovementFilter.HOY,
    val limit: Int = MOVEMENTS_PAGE_SIZE,
)

private data class PaginatedMovements(
    val filter: MovementFilter = MovementFilter.HOY,
    val items: List<Transaction> = emptyList(),
    val hasMore: Boolean = false,
)

data class CajaUiState(
    val transactions: List<Transaction> = emptyList(),
    val totalIncome: Money = Money(0),
    val totalExpense: Money = Money(0),
    val balance: Money = Money(0),
    val selectedFilter: MovementFilter = MovementFilter.HOY,
    val hasMoreTransactions: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class CajaViewModel(
    private val recordTransaction: RecordTransactionUseCase,
    private val reverseTransaction: ReverseTransactionUseCase,
    private val transactionRepository: TransactionRepository,
    private val businessId: String = "demo-business",
) : ViewModel() {

    private val _movementsQuery = MutableStateFlow(MovementsQuery())
    private val _isLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val movementsFlow = _movementsQuery.flatMapLatest { query ->
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val (startDate, endDate) = when (query.filter) {
            MovementFilter.HOY -> today to today
            MovementFilter.SEMANA -> today.minus(DatePeriod(days = 7)) to today
            MovementFilter.MES -> {
                val monthStart = LocalDate(today.year, today.monthNumber, 1)
                val monthEnd = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
                monthStart to monthEnd
            }
        }
        // Solicita 1 fila adicional para detectar si existen más registros sin consultar toda la tabla.
        transactionRepository.observeFiltered(
            businessId = businessId,
            startDate = startDate,
            endDate = endDate,
            limit = query.limit + 1,
        ).map { fetched ->
            val hasMore = fetched.size > query.limit
            PaginatedMovements(
                filter = query.filter,
                items = if (hasMore) fetched.take(query.limit) else fetched,
                hasMore = hasMore,
            )
        }
    }

    val uiState: StateFlow<CajaUiState> = combine(
        transactionRepository.observeTotals(businessId),
        movementsFlow,
        _isLoading,
        _errorMessage,
    ) { totals, movements, isLoading, error ->
        CajaUiState(
            transactions = movements.items,
            totalIncome = totals.totalIncome,
            totalExpense = totals.totalExpense,
            balance = totals.balance,
            selectedFilter = movements.filter,
            hasMoreTransactions = movements.hasMore,
            isLoading = isLoading,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CajaUiState(isLoading = true),
    )

    fun selectFilter(filter: MovementFilter) {
        _movementsQuery.update { current ->
            if (current.filter == filter) current
            else MovementsQuery(filter = filter, limit = MOVEMENTS_PAGE_SIZE)
        }
    }

    fun loadMoreMovements() {
        _movementsQuery.update { current ->
            current.copy(limit = current.limit + MOVEMENTS_PAGE_SIZE)
        }
    }

    fun recordMovement(
        type: TransactionType,
        amountText: String,
        note: String,
        date: LocalDate? = null,
    ) {
        val amountDouble = amountText.replace(',', '.').trim().toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) {
            _errorMessage.value = "Ingresa un monto válido mayor a 0"
            return
        }

        val amountMinor = (amountDouble * 100).roundToLong()
        val txDate = date ?: Clock.System.todayIn(TimeZone.currentSystemDefault())

        viewModelScope.launch {
            _isLoading.value = true
            val result = recordTransaction(
                type = type,
                amount = Money(amountMinor = amountMinor),
                date = txDate,
                note = note,
            )
            _isLoading.value = false
            result.onFailure {
                _errorMessage.value = it.message ?: "Error al registrar movimiento"
            }
        }
    }

    fun reverse(transactionId: String, reason: String = "Corrección") {
        viewModelScope.launch {
            _isLoading.value = true
            val result = reverseTransaction(transactionId, reason)
            _isLoading.value = false
            result.onFailure {
                _errorMessage.value = it.message ?: "Error al anular movimiento"
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                transactionRepository.delete(transactionId)
            }.onFailure {
                _errorMessage.value = it.message ?: "Error al eliminar movimiento"
            }
            _isLoading.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
