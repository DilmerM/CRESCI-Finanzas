package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

enum class StockMovementType(val label: String) {
    SALE("Venta"),
    ENTRY("Entrada"),
    ADJUSTMENT("Ajuste / Merma"),
}

@Serializable
data class StockMovement(
    val id: String = UuidV7.generate(),
    val businessId: String = "demo-business",
    val productId: String,
    val productName: String,
    val type: StockMovementType,
    val quantityDelta: Int,
    val unitCostMinor: Long = 0L,
    val unitPriceMinor: Long = 0L,
    val reason: String = "",
    val userName: String = "Usuario Local",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
