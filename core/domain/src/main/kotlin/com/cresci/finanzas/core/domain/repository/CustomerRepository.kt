package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.Customer
import kotlinx.coroutines.flow.Flow

interface CustomerRepository {
    fun observeAll(businessId: String): Flow<List<Customer>>
    suspend fun save(customer: Customer)
    suspend fun findById(id: String): Customer?
}
