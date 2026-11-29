package com.cresci.finanzas.feature.proveedores

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.domain.repository.SupplierRepository
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.model.Supplier
import com.cresci.finanzas.core.model.UuidV7
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SupplierFilter(val label: String) {
    ALL("Todos"),
    PENDING("Con pedido"),
    WITH_PRODUCTS("En inventario"),
}

data class SupplierUiItem(
    val supplier: Supplier,
    val linkedProductCount: Int,
    val linkedProductNames: List<String>,
    val totalRestockCost: Money,
)

data class ProveedoresUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedFilter: SupplierFilter = SupplierFilter.ALL,
    val suppliers: List<SupplierUiItem> = emptyList(),
    val unregisteredInventorySuppliers: List<String> = emptyList(),
    val totalSuppliers: Int = 0,
    val pendingOrdersCount: Int = 0,
    val totalPendingAmount: Money = Money(0L),
    val totalSupplyInvestment: Money = Money(0L),
)

class ProveedoresViewModel(
    private val supplierRepository: SupplierRepository,
    private val productRepository: ProductRepository,
    private val stockMovementRepository: StockMovementRepository,
    private val businessId: String,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(SupplierFilter.ALL)

    val uiState: StateFlow<ProveedoresUiState> = combine(
        supplierRepository.observeAll(businessId),
        productRepository.observeAll(businessId),
        stockMovementRepository.observeAll(businessId),
        searchQuery,
        selectedFilter,
    ) { suppliers, products, movements, query, filter ->
        val restockByProductId = movements
            .filter { it.type == StockMovementType.ENTRY && it.quantityDelta > 0 }
            .groupBy { it.productId }
            .mapValues { (_, list) ->
                list.sumOf { it.unitCostMinor * it.quantityDelta.toLong() }
            }

        val totalSupplyInvestmentMinor = restockByProductId.values.sum()

        val allItems = suppliers.map { supplier ->
            val matchedProducts = products.filter { product ->
                !product.isArchived &&
                    !product.supplier.isNullOrBlank() &&
                    product.supplier!!.trim().equals(supplier.name.trim(), ignoreCase = true)
            }
            val restockMinor = matchedProducts.sumOf { product ->
                restockByProductId[product.id] ?: 0L
            }
            SupplierUiItem(
                supplier = supplier,
                linkedProductCount = matchedProducts.size,
                linkedProductNames = matchedProducts.map { it.name },
                totalRestockCost = Money(restockMinor),
            )
        }

        val registeredNamesLower = suppliers.map { it.name.trim().lowercase() }.toSet()
        val unregistered = products
            .filter { !it.isArchived && !it.supplier.isNullOrBlank() }
            .map { it.supplier!!.trim() }
            .distinctBy { it.lowercase() }
            .filter { it.lowercase() !in registeredNamesLower }
            .sorted()

        val filtered = allItems.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.supplier.name.contains(query, ignoreCase = true) ||
                item.supplier.contactName.contains(query, ignoreCase = true) ||
                item.supplier.category.contains(query, ignoreCase = true) ||
                item.supplier.pendingOrderNote.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                SupplierFilter.ALL -> true
                SupplierFilter.PENDING -> item.supplier.pendingOrderAmountMinor > 0L ||
                    item.supplier.pendingOrderNote.isNotBlank()
                SupplierFilter.WITH_PRODUCTS -> item.linkedProductCount > 0
            }

            matchesQuery && matchesFilter
        }

        val pendingList = suppliers.filter {
            it.pendingOrderAmountMinor > 0L || it.pendingOrderNote.isNotBlank()
        }

        ProveedoresUiState(
            isLoading = false,
            searchQuery = query,
            selectedFilter = filter,
            suppliers = filtered,
            unregisteredInventorySuppliers = unregistered,
            totalSuppliers = suppliers.size,
            pendingOrdersCount = pendingList.size,
            totalPendingAmount = Money(pendingList.sumOf { it.pendingOrderAmountMinor }),
            totalSupplyInvestment = Money(totalSupplyInvestmentMinor),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProveedoresUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(filter: SupplierFilter) {
        selectedFilter.value = filter
    }

    fun saveSupplier(
        existingId: String?,
        existingCreatedAt: Long?,
        name: String,
        contactName: String,
        phone: String,
        category: String,
        notes: String,
        pendingOrderAmountMinor: Long,
        pendingOrderNote: String,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch {
            val supplier = Supplier(
                id = existingId ?: UuidV7.generate(),
                businessId = businessId,
                name = trimmedName,
                contactName = contactName.trim(),
                phone = phone.trim(),
                category = category.trim().ifBlank { "General" },
                notes = notes.trim(),
                pendingOrderAmountMinor = pendingOrderAmountMinor.coerceAtLeast(0L),
                pendingOrderNote = pendingOrderNote.trim(),
                createdAtEpochMs = existingCreatedAt ?: System.currentTimeMillis(),
            )
            supplierRepository.save(supplier)
        }
    }

    fun markOrderPaid(supplier: Supplier) {
        viewModelScope.launch {
            supplierRepository.save(
                supplier.copy(
                    pendingOrderAmountMinor = 0L,
                    pendingOrderNote = "",
                )
            )
        }
    }

    fun deleteSupplier(supplierId: String) {
        viewModelScope.launch {
            supplierRepository.deleteById(supplierId)
        }
    }
}
