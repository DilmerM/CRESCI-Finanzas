package com.cresci.finanzas.core.data.repository

import com.cresci.finanzas.core.database.dao.SupplierDao
import com.cresci.finanzas.core.database.entity.SupplierEntity
import com.cresci.finanzas.core.domain.repository.SupplierRepository
import com.cresci.finanzas.core.model.Supplier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SupplierRepositoryImpl(
    private val supplierDao: SupplierDao,
) : SupplierRepository {

    override fun observeAll(businessId: String): Flow<List<Supplier>> =
        supplierDao.observeAll(businessId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun save(supplier: Supplier) {
        supplierDao.upsert(supplier.toEntity())
    }

    override suspend fun deleteById(id: String) {
        supplierDao.deleteById(id)
    }

    override suspend fun findById(id: String): Supplier? =
        supplierDao.findById(id)?.toDomain()
}

fun SupplierEntity.toDomain(): Supplier = Supplier(
    id = id,
    businessId = businessId,
    name = name,
    contactName = contactName,
    phone = phone,
    category = category,
    notes = notes,
    pendingOrderAmountMinor = pendingOrderAmountMinor,
    pendingOrderNote = pendingOrderNote,
    createdAtEpochMs = createdAtEpochMs,
)

fun Supplier.toEntity(): SupplierEntity = SupplierEntity(
    id = id,
    businessId = businessId,
    name = name,
    contactName = contactName,
    phone = phone,
    category = category,
    notes = notes,
    pendingOrderAmountMinor = pendingOrderAmountMinor,
    pendingOrderNote = pendingOrderNote,
    createdAtEpochMs = createdAtEpochMs,
)
