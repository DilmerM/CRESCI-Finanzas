package com.cresci.finanzas.feature.fiados

import app.cash.turbine.test
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.usecase.ChargeReceivableUseCase
import com.cresci.finanzas.core.domain.usecase.PayReceivableUseCase
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FiadosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val sampleDate = LocalDate(2026, 11, 28)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun fiadosViewModel_addUpdateChargeAndPay_updatesCustomerBalance() = runTest(testDispatcher) {
        val customerRepo = FakeCustomerRepository()
        val receivableRepo = FakeReceivableRepository()
        var seq = 1
        val chargeUc = ChargeReceivableUseCase(receivableRepo) { "entry-${seq++}" }
        val payUc = PayReceivableUseCase(receivableRepo) { "entry-${seq++}" }

        val viewModel = FiadosViewModel(
            customerRepository = customerRepo,
            receivableRepository = receivableRepo,
            chargeReceivable = chargeUc,
            payReceivable = payUc,
            businessId = "demo-business",
        )

        viewModel.customers.test {
            assertEquals(emptyList<CustomerWithBalance>(), awaitItem())

            viewModel.addCustomer("  María López ", " 50499887766 ")
            advanceUntilIdle()
            val afterAdd = awaitItem()
            assertEquals(1, afterAdd.size)
            assertEquals("María López", afterAdd.first().customer.name)
            assertEquals("50499887766", afterAdd.first().customer.phone)
            assertEquals(0L, afterAdd.first().balance.amountMinor)

            val savedCustomer = afterAdd.first().customer
            viewModel.charge(savedCustomer.id, "19.99", "Refrescos", sampleDate)
            advanceUntilIdle()
            val afterCharge = awaitItem()
            assertEquals(1999L, afterCharge.first().balance.amountMinor)

            viewModel.pay(savedCustomer.id, "10.00", "Abono", sampleDate)
            advanceUntilIdle()
            val afterPay = awaitItem()
            assertEquals(999L, afterPay.first().balance.amountMinor)

            viewModel.updateCustomer(savedCustomer, "María José López", "50488776655")
            advanceUntilIdle()
            val afterUpdate = awaitItem()
            assertEquals("María José López", afterUpdate.first().customer.name)
            assertEquals("50488776655", afterUpdate.first().customer.phone)
            assertEquals(999L, afterUpdate.first().balance.amountMinor)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun customerDetailViewModel_loadsAndUpdatesCustomerAndEntries() = runTest(testDispatcher) {
        val seedCustomer = Customer(
            id = "cust-1",
            businessId = "demo-business",
            name = "Carlos Ruiz",
            phone = "50411223344",
        )
        val customerRepo = FakeCustomerRepository(listOf(seedCustomer))
        val receivableRepo = FakeReceivableRepository()
        var seq = 1
        val viewModel = CustomerDetailViewModel(
            customerRepository = customerRepo,
            receivableRepository = receivableRepo,
            chargeReceivable = ChargeReceivableUseCase(receivableRepo) { "e-${seq++}" },
            payReceivable = PayReceivableUseCase(receivableRepo) { "e-${seq++}" },
            customerId = "cust-1",
        )

        advanceUntilIdle()
        assertNotNull(viewModel.customer.value)
        assertEquals("Carlos Ruiz", viewModel.customer.value?.name)

        viewModel.balance.test {
            assertEquals(0L, awaitItem().amountMinor)

            viewModel.charge("50.25", "Pan y leche", sampleDate)
            advanceUntilIdle()
            assertEquals(5025L, awaitItem().amountMinor)

            viewModel.pay("20.00", "Pago parcial", sampleDate)
            advanceUntilIdle()
            assertEquals(3025L, awaitItem().amountMinor)

            cancelAndIgnoreRemainingEvents()
        }

        viewModel.updateCustomer("Carlos A. Ruiz", "50455667788")
        advanceUntilIdle()
        assertEquals("Carlos A. Ruiz", viewModel.customer.value?.name)
        assertEquals("50455667788", viewModel.customer.value?.phone)
    }

    @Test
    fun uiFormatters_formatInitialsDateAndMoneyCleanly() {
        assertEquals("ML", customerInitials("María López"))
        assertEquals("CA", customerInitials("Carlos"))
        assertEquals("?", customerInitials("   "))
        assertEquals("28/11/2026", formatFiadosDate(sampleDate))
        val hnl = CurrencyInfo(
            code = "HNL",
            symbol = "L.",
            name = "Lempira hondureño",
            country = "Honduras",
            flagEmoji = "🇭🇳",
        )
        assertEquals("L. 150.50", formatMoneyPlain(Money(15050L), hnl))
        assertEquals("L 150.50", formatReminderLempiras(Money(15050L), hnl))
        assertEquals("buenos días", currentDayGreeting(9))
        assertEquals("buenas tardes", currentDayGreeting(15))
        assertEquals("buenas noches", currentDayGreeting(20))
    }

    @Test
    fun reminderBuilders_includeFriendlyGreetingAccountAndLempirasDebt() {
        val hnl = CurrencyInfo(
            code = "HNL",
            symbol = "L.",
            name = "Lempira hondureño",
            country = "Honduras",
            flagEmoji = "🇭🇳",
        )
        val individualMsg = buildFiadoReminderMessage(
            customerName = "María López",
            balance = Money(25000L),
            businessName = "Pulpería La Esperanza",
            currency = hnl,
            greeting = "buenas tardes",
        )
        assertTrue(individualMsg.contains("Hola, buenas tardes, estimado(a) María López"))
        assertTrue(individualMsg.contains("su cuenta de fiado"))
        assertTrue(individualMsg.contains("nos debe L 250.00"))

        val debtors = listOf(
            CustomerWithBalance(
                Customer(id = "c1", businessId = "demo-business", name = "María López", phone = "50499887766"),
                Money(25000L),
            ),
            CustomerWithBalance(
                Customer(id = "c2", businessId = "demo-business", name = "Carlos Ruiz", phone = ""),
                Money(12050L),
            ),
        )
        val bulkMsg = buildBulkFiadoSummaryMessage(
            debtors = debtors,
            businessName = "Pulpería La Esperanza",
            currency = hnl,
            greeting = "buenas tardes",
        )
        assertTrue(bulkMsg.contains("María López"))
        assertTrue(bulkMsg.contains("nos debe L 250.00"))
        assertTrue(bulkMsg.contains("Carlos Ruiz"))
        assertTrue(bulkMsg.contains("nos debe L 120.50"))
    }

    private class FakeCustomerRepository(
        seed: List<Customer> = emptyList(),
    ) : CustomerRepository {
        private val store = MutableStateFlow(seed)

        override fun observeAll(businessId: String): Flow<List<Customer>> =
            store.map { list -> list.filter { it.businessId == businessId } }

        override suspend fun save(customer: Customer) {
            store.value = store.value.filterNot { it.id == customer.id } + customer
        }

        override suspend fun findById(id: String): Customer? =
            store.value.firstOrNull { it.id == id }
    }

    private class FakeReceivableRepository : ReceivableRepository {
        private val store = MutableStateFlow<List<ReceivableEntry>>(emptyList())

        override fun observeEntries(customerId: String): Flow<List<ReceivableEntry>> =
            store.map { list -> list.filter { it.customerId == customerId } }

        override fun observeBalance(customerId: String): Flow<Money> =
            store.map { list ->
                val sum = list.filter { it.customerId == customerId }.sumOf { entry ->
                    if (entry.type == ReceivableType.CHARGE) entry.amount.amountMinor
                    else -entry.amount.amountMinor
                }
                Money(sum)
            }

        override suspend fun save(entry: ReceivableEntry) {
            store.value = store.value + entry
        }
    }
}
