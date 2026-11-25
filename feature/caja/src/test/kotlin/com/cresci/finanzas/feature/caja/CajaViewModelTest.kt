package com.cresci.finanzas.feature.caja

import app.cash.turbine.test
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.domain.repository.TransactionTotals
import com.cresci.finanzas.core.domain.usecase.RecordTransactionUseCase
import com.cresci.finanzas.core.domain.usecase.ReverseTransactionUseCase
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CajaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_limitsVisibleMovementsToFourAndFlagsHasMore() = runTest {
        val fakeRepo = FakeTransactionRepository(
            seed = (1..6).map { index ->
                Transaction(
                    id = "0194abcd-000${index}-7000-8000-000000000001",
                    businessId = "demo-business",
                    type = if (index % 2 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                    amount = Money(index * 1000L),
                    date = today,
                    note = "Mov $index",
                )
            }
        )
        val viewModel = buildViewModel(fakeRepo)

        viewModel.uiState.test {
            // Skip initial loading state if emitted
            var state = awaitItem()
            while (state.transactions.isEmpty()) {
                state = awaitItem()
            }

            assertEquals(4, state.transactions.size)
            assertEquals("Mov 6", state.transactions.first().note)
            assertEquals("Mov 3", state.transactions.last().note)
            assertTrue(state.hasMoreTransactions)
            assertEquals(12_000L, state.totalIncome.amountMinor)
            assertEquals(9_000L, state.totalExpense.amountMinor)
            assertEquals(3_000L, state.balance.amountMinor)

            viewModel.loadMoreMovements()
            val expanded = awaitItem()
            assertEquals(6, expanded.transactions.size)
            assertFalse(expanded.hasMoreTransactions)

            viewModel.selectFilter(MovementFilter.SEMANA)
            val weekState = awaitItem()
            assertEquals(MovementFilter.SEMANA, weekState.selectedFilter)
            assertEquals(4, weekState.transactions.size)
            assertTrue(weekState.hasMoreTransactions)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun buildViewModel(repo: FakeTransactionRepository): CajaViewModel {
        val record = RecordTransactionUseCase(
            repository = repo,
            idGenerator = { "0194abcd-9999-7000-8000-000000000001" },
            businessId = "demo-business",
        )
        val reverse = ReverseTransactionUseCase(repo)
        return CajaViewModel(
            recordTransaction = record,
            reverseTransaction = reverse,
            transactionRepository = repo,
            businessId = "demo-business",
        )
    }

    private class FakeTransactionRepository(
        seed: List<Transaction>,
    ) : TransactionRepository {
        private val store = MutableStateFlow(seed)

        override fun observeAll(businessId: String): Flow<List<Transaction>> =
            store.map { list ->
                list.filter { it.businessId == businessId }
                    .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
            }

        override fun observeFiltered(
            businessId: String,
            startDate: LocalDate,
            endDate: LocalDate,
            limit: Int,
        ): Flow<List<Transaction>> =
            store.map { list ->
                list.filter { it.businessId == businessId && it.date in startDate..endDate }
                    .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
                    .take(limit)
            }

        override fun observeTotals(businessId: String): Flow<TransactionTotals> =
            store.map { list ->
                val filtered = list.filter { it.businessId == businessId }
                val income = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount.amountMinor }
                val expense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.amountMinor }
                TransactionTotals(totalIncome = Money(income), totalExpense = Money(expense))
            }

        override suspend fun save(transaction: Transaction) {
            store.value = store.value + transaction
        }

        override suspend fun reverse(transactionId: String, note: String): Transaction {
            val orig = store.value.first { it.id == transactionId }
            val rev = orig.copy(id = "0194abcd-9998-7000-8000-000000000001", reversesId = transactionId, note = note)
            store.value = store.value + rev
            return rev
        }

        override suspend fun delete(transactionId: String) {
            store.value = store.value.filterNot { it.id == transactionId }
        }
    }
}
