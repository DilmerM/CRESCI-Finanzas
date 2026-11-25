package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Customer(
    val id: String,           // UUIDv7
    val businessId: String,
    val name: String,
    val phone: String = "",   // para enlace wa.me
    val syncedAt: Long? = null,
)
