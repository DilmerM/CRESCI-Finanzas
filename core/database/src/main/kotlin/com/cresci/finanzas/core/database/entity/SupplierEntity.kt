package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val name: String,
    val contactName: String,
    val phone: String,
    val category: String,
    val notes: String,
    val pendingOrderAmountMinor: Long,
    val pendingOrderNote: String,
    val createdAtEpochMs: Long,
)
