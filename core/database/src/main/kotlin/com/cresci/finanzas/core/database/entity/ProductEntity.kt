package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val name: String,
    val description: String = "",
    val sku: String = "",
    val category: String = "General",
    val stock: Int,
    val minStock: Int,
    val costPriceMinor: Long = 0L,
    val priceMinor: Long,
    val unit: String,
    val supplier: String?,
    /** Arreglo JSON ordenado de rutas locales (.webp). Índice 0 = Portada. */
    val imagePathsJson: String,
    /** "LOCAL_ONLY" (plan normal actual) | futuro "CLOUD_SYNC" (plan con suscripción). */
    val storageMode: String,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long,
)
