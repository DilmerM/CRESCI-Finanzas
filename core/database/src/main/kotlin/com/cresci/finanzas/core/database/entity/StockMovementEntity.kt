package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val productId: String,
    val productName: String,
    val type: String,
    val quantityDelta: Int,
    val unitCostMinor: Long,
    val unitPriceMinor: Long,
    val reason: String,
    val userName: String,
    val createdAtEpochMs: Long,
)
