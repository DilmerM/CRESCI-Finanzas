package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Supplier(
    val id: String,
    val businessId: String,
    val name: String,
    val contactName: String = "",
    val phone: String = "",
    val category: String = "General",
    val notes: String = "",
    val pendingOrderAmountMinor: Long = 0L,
    val pendingOrderNote: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
