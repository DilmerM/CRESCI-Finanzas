package com.cresci.finanzas.feature.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ReportesUiState(
    val totalIncome: Money = Money(0),
    val totalExpense: Money = Money(0),
    val balance: Money = Money(0),
    val totalReceivables: Money = Money(0),
    val transactionCount: Int = 0,
    val clientCount: Int = 0,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportesViewModel(
    private val transactionRepository: TransactionRepository,
    private val customerRepository: CustomerRepository,
    private val receivableRepository: ReceivableRepository,
    private val businessId: String = "demo-business",
) : ViewModel() {

    private val receivablesTotalFlow: Flow<Money> =
        customerRepository.observeAll(businessId).flatMapLatest { customerList ->
            if (customerList.isEmpty()) {
                flowOf(Money(0))
            } else {
                val balanceFlows = customerList.map { receivableRepository.observeBalance(it.id) }
                combine(balanceFlows) { balances ->
                    val sum = balances.sumOf { it.amountMinor }
                    Money(sum)
                }
            }
        }

    val uiState: StateFlow<ReportesUiState> = combine(
        transactionRepository.observeAll(businessId),
        customerRepository.observeAll(businessId),
        receivablesTotalFlow,
    ) { transactions, customers, totalReceivables ->
        var incomeMinor = 0L
        var expenseMinor = 0L

        transactions.forEach { tx ->
            when (tx.type) {
                TransactionType.INCOME -> incomeMinor += tx.amount.amountMinor
                TransactionType.EXPENSE -> expenseMinor += tx.amount.amountMinor
            }
        }

        ReportesUiState(
            totalIncome = Money(incomeMinor),
            totalExpense = Money(expenseMinor),
            balance = Money(incomeMinor - expenseMinor),
            totalReceivables = totalReceivables,
            transactionCount = transactions.size,
            clientCount = customers.size,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportesUiState(isLoading = true),
    )
}
