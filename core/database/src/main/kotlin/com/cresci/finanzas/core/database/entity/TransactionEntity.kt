package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val type: String,            // "INCOME" | "EXPENSE"
    val amountMinor: Long,
    val currency: String,
    val date: String,            // ISO-8601 LocalDate
    val note: String,
    val reversesId: String?,
    val syncedAt: Long?,         // epoch-ms, null = pendiente
)
