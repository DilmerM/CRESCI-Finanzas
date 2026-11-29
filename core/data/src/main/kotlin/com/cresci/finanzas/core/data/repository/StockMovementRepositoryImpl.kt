package com.cresci.finanzas.core.data.repository

import com.cresci.finanzas.core.database.dao.StockMovementDao
import com.cresci.finanzas.core.database.entity.StockMovementEntity
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.model.StockMovement
import com.cresci.finanzas.core.model.StockMovementType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StockMovementRepositoryImpl(
    private val stockMovementDao: StockMovementDao,
) : StockMovementRepository {

    override fun observeAll(businessId: String): Flow<List<StockMovement>> =
        stockMovementDao.observeAll(businessId).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun recordMovement(movement: StockMovement) {
        stockMovementDao.insert(movement.toEntity())
    }

    private fun StockMovementEntity.toDomain(): StockMovement = StockMovement(
        id = id,
        businessId = businessId,
        productId = productId,
        productName = productName,
        type = StockMovementType.entries.firstOrNull { it.name == type } ?: StockMovementType.ADJUSTMENT,
        quantityDelta = quantityDelta,
        unitCostMinor = unitCostMinor,
        unitPriceMinor = unitPriceMinor,
        reason = reason,
        userName = userName,
        createdAtEpochMs = createdAtEpochMs,
    )

    private fun StockMovement.toEntity(): StockMovementEntity = StockMovementEntity(
        id = id,
        businessId = businessId,
        productId = productId,
        productName = productName,
        type = type.name,
        quantityDelta = quantityDelta,
        unitCostMinor = unitCostMinor,
        unitPriceMinor = unitPriceMinor,
        reason = reason,
        userName = userName,
        createdAtEpochMs = createdAtEpochMs,
    )
}
