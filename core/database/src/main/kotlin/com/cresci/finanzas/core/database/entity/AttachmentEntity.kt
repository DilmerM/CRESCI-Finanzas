package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val ownerType: String,    // "TRANSACTION" | "RECEIVABLE_ENTRY"
    val ownerId: String,
    val localUri: String,
    val remoteKey: String?,   // null hasta subir
    val status: String,       // "PENDING" | "UPLOADING" | "UPLOADED" | "ERROR"
)
