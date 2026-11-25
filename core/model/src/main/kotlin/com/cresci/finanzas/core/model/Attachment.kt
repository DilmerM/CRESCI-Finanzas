package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

enum class AttachmentStatus { PENDING, UPLOADING, UPLOADED, ERROR }
enum class AttachmentOwnerType { TRANSACTION, RECEIVABLE_ENTRY, PRODUCT }

/**
 * Adjunto (foto de ticket, comprobante, etc.).
 * [localUri]  → ruta local mientras no se sube.
 * [remoteKey] → clave en Cloudflare R2 / MinIO (null hasta subir).
 * Nunca se guarda la URL firmada completa.
 */
@Serializable
data class Attachment(
    val id: String,
    val ownerType: AttachmentOwnerType,
    val ownerId: String,
    val localUri: String,
    val remoteKey: String? = null,
    val status: AttachmentStatus = AttachmentStatus.PENDING,
)
