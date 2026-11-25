package com.cresci.finanzas.core.data.repository

import com.cresci.finanzas.core.database.dao.CustomerDao
import com.cresci.finanzas.core.database.entity.CustomerEntity
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.model.Customer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CustomerRepositoryImpl(
    private val customerDao: CustomerDao,
) : CustomerRepository {

    override fun observeAll(businessId: String): Flow<List<Customer>> =
        customerDao.observeAll(businessId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun save(customer: Customer) {
        customerDao.upsert(customer.toEntity())
    }

    override suspend fun findById(id: String): Customer? =
        customerDao.findById(id)?.toDomain()
}

fun CustomerEntity.toDomain(): Customer = Customer(
    id = id,
    businessId = businessId,
    name = name,
    phone = phone,
    syncedAt = syncedAt,
)

fun Customer.toEntity(): CustomerEntity = CustomerEntity(
    id = id,
    businessId = businessId,
    name = name,
    phone = phone,
    syncedAt = syncedAt,
)
