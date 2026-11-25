package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "receivable_entries",
    foreignKeys = [
        ForeignKey(
            entity        = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns  = ["customerId"],
            onDelete      = ForeignKey.RESTRICT,
        )
    ],
    indices = [Index("customerId")],
)
data class ReceivableEntryEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val type: String,         // "CHARGE" | "PAYMENT"
    val amountMinor: Long,
    val currency: String,
    val date: String,         // ISO-8601
    val note: String,
    val syncedAt: Long?,
)
