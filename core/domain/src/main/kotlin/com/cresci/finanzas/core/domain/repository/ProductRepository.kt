package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.InventoryProduct
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeAll(businessId: String = "demo-business"): Flow<List<InventoryProduct>>
    suspend fun saveProduct(product: InventoryProduct)
    suspend fun decrementStock(productId: String, quantity: Int)
    suspend fun adjustStock(productId: String, delta: Int)
    suspend fun setArchived(productId: String, archived: Boolean)
    suspend fun deleteProduct(productId: String)
    suspend fun ensureSeeded(businessId: String = "demo-business")
}
