package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.Supplier
import kotlinx.coroutines.flow.Flow

interface SupplierRepository {
    fun observeAll(businessId: String): Flow<List<Supplier>>
    suspend fun save(supplier: Supplier)
    suspend fun deleteById(id: String)
    suspend fun findById(id: String): Supplier?
}
