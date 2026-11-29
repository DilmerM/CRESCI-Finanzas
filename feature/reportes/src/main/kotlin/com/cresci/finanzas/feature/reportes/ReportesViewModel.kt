package com.cresci.finanzas.feature.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class TopSellingProduct(
    val name: String,
    val unitsSold: Int,
    val revenue: Money,
    val currentStock: Int?,
    val unit: String,
)

data class ReportesUiState(
    val totalIncome: Money = Money(0),
    val totalExpense: Money = Money(0),
    val balance: Money = Money(0),
    val totalReceivables: Money = Money(0),
    val transactionCount: Int = 0,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0,
    val averageIncomeTicket: Money = Money(0),
    val incomeShareRatio: Float = 0.5f,
    val operatingMarginPct: Float = 0f,
    val clientCount: Int = 0,
    val activeProductsCount: Int = 0,
    val totalStockUnits: Int = 0,
    val inventorySaleValue: Money = Money(0),
    val inventoryCostValue: Money = Money(0),
    val outOfStockCount: Int = 0,
    val lowStockCount: Int = 0,
    val totalProductSalesUnits: Int = 0,
    val topSellingProducts: List<TopSellingProduct> = emptyList(),
    val isLoading: Boolean = true,
)

private val CajaSaleNoteRegex = Regex("""^Venta:\s*(.+?)\s*\(x(\d+)\)$""", RegexOption.IGNORE_CASE)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportesViewModel(
    private val transactionRepository: TransactionRepository,
    private val customerRepository: CustomerRepository,
    private val receivableRepository: ReceivableRepository,
    private val productRepository: ProductRepository,
    private val stockMovementRepository: StockMovementRepository,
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
        productRepository.observeAll(),
        stockMovementRepository.observeAll(),
    ) { transactions, customers, totalReceivables, products, stockMovements ->
        var incomeMinor = 0L
        var expenseMinor = 0L
        var incomeCount = 0
        var expenseCount = 0

        data class MutableSaleAgg(
            val displayName: String,
            var units: Int = 0,
            var revenueMinor: Long = 0L,
            var productId: String? = null,
        )

        val salesByKey = linkedMapOf<String, MutableSaleAgg>()

        transactions.forEach { tx ->
            when (tx.type) {
                TransactionType.INCOME -> {
                    incomeMinor += tx.amount.amountMinor
                    incomeCount++
                    val match = CajaSaleNoteRegex.matchEntire(tx.note.trim())
                    if (match != null) {
                        val prodName = match.groupValues[1].trim()
                        val qty = match.groupValues[2].toIntOrNull() ?: 0
                        if (prodName.isNotEmpty() && qty > 0) {
                            val key = prodName.lowercase()
                            val agg = salesByKey.getOrPut(key) { MutableSaleAgg(displayName = prodName) }
                            agg.units += qty
                            agg.revenueMinor += tx.amount.amountMinor
                        }
                    }
                }
                TransactionType.EXPENSE -> {
                    expenseMinor += tx.amount.amountMinor
                    expenseCount++
                }
            }
        }

        stockMovements.forEach { mov ->
            if (mov.type == StockMovementType.SALE) {
                val qty = (-mov.quantityDelta).coerceAtLeast(0)
                if (qty > 0) {
                    val prodName = mov.productName.trim()
                    val key = prodName.lowercase()
                    val agg = salesByKey.getOrPut(key) {
                        MutableSaleAgg(displayName = prodName, productId = mov.productId)
                    }
                    if (agg.productId == null) agg.productId = mov.productId
                    agg.units += qty
                    agg.revenueMinor += qty * mov.unitPriceMinor
                }
            }
        }

        val activeProducts = products.filter { !it.isArchived }
        val productById = activeProducts.associateBy { it.id }
        val productByName = activeProducts.associateBy { it.name.trim().lowercase() }

        val top5 = salesByKey.entries
            .map { (key, agg) ->
                val matchedProduct = agg.productId?.let { productById[it] } ?: productByName[key]
                TopSellingProduct(
                    name = matchedProduct?.name ?: agg.displayName,
                    unitsSold = agg.units,
                    revenue = Money(agg.revenueMinor),
                    currentStock = matchedProduct?.stock,
                    unit = matchedProduct?.unit ?: "uds",
                )
            }
            .filter { it.unitsSold > 0 }
            .sortedWith(
                compareByDescending<TopSellingProduct> { it.unitsSold }
                    .thenByDescending { it.revenue.amountMinor }
            )
            .take(5)

        val totalVolume = incomeMinor + expenseMinor
        val incomeShare = if (totalVolume > 0L) {
            (incomeMinor.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        val marginPct = if (incomeMinor > 0L) {
            ((incomeMinor - expenseMinor).toFloat() / incomeMinor.toFloat()) * 100f
        } else {
            0f
        }
        val avgIncomeTicket = if (incomeCount > 0) Money(incomeMinor / incomeCount) else Money(0)

        val totalUnitsInStock = activeProducts.sumOf { it.stock.coerceAtLeast(0) }
        val invSaleMinor = activeProducts.sumOf { it.unitPrice.amountMinor * it.stock.coerceAtLeast(0) }
        val invCostMinor = activeProducts.sumOf { it.costPrice.amountMinor * it.stock.coerceAtLeast(0) }
        val outOfStock = activeProducts.count { it.stock <= 0 }
        val lowStock = activeProducts.count { it.stock in 1..it.minStock }
        val totalSoldUnits = salesByKey.values.sumOf { it.units }

        ReportesUiState(
            totalIncome = Money(incomeMinor),
            totalExpense = Money(expenseMinor),
            balance = Money(incomeMinor - expenseMinor),
            totalReceivables = totalReceivables,
            transactionCount = transactions.size,
            incomeCount = incomeCount,
            expenseCount = expenseCount,
            averageIncomeTicket = avgIncomeTicket,
            incomeShareRatio = incomeShare,
            operatingMarginPct = marginPct,
            clientCount = customers.size,
            activeProductsCount = activeProducts.size,
            totalStockUnits = totalUnitsInStock,
            inventorySaleValue = Money(invSaleMinor),
            inventoryCostValue = Money(invCostMinor),
            outOfStockCount = outOfStock,
            lowStockCount = lowStock,
            totalProductSalesUnits = totalSoldUnits,
            topSellingProducts = top5,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportesUiState(isLoading = true),
    )
}
