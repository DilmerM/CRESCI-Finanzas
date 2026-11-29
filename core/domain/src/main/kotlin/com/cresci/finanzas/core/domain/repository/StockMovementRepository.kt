package com.cresci.finanzas.core.domain.repository

import com.cresci.finanzas.core.model.StockMovement
import kotlinx.coroutines.flow.Flow

interface StockMovementRepository {
    fun observeAll(businessId: String = "demo-business"): Flow<List<StockMovement>>
    suspend fun recordMovement(movement: StockMovement)
}
