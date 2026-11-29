package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

/**
 * Estrategia de persistencia para productos e imágenes según plan de negocio:
 *
 * - [LOCAL_ONLY] (Plan normal / fase actual): Toda la información e imágenes del producto
 *   (previamente optimizadas y convertidas a WebP) se almacenan exclusivamente en el teléfono.
 * - [CLOUD_SYNC] (Futura suscripción): Cuando se habilite el almacenamiento en la nube,
 *   los usuarios con suscripción podrán optar por sincronizar productos e imágenes a la nube.
 *
 * TODO(Negocio-Suscripcion): Al activar almacenamiento en la nube para suscriptores,
 *  evaluar la preferencia del usuario y permitir alternar entre [LOCAL_ONLY] y [CLOUD_SYNC].
 */
enum class ProductStorageMode {
    LOCAL_ONLY,
    CLOUD_SYNC,
}

/**
 * Producto registrado en el inventario del negocio.
 *
 * [imagePaths] mantiene el orden visual elegido por el usuario (máximo 3 imágenes):
 * índice 0 = Portada (1ª), índice 1 = 2ª, índice 2 = 3ª.
 */
@Serializable
data class InventoryProduct(
    val id: String = UuidV7.generate(),
    val businessId: String = "demo-business",
    val name: String,
    val description: String = "",
    val sku: String = "",
    val category: String = "General",
    val stock: Int,
    val minStock: Int = 0,
    val costPrice: Money = Money(0L),
    val unitPrice: Money,
    val unit: String,
    val supplier: String? = null,
    val imagePaths: List<String> = emptyList(),
    val storageMode: ProductStorageMode = ProductStorageMode.LOCAL_ONLY,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
) {
    /** Ruta de la imagen principal (portada) que se muestra en listados y venta rápida. */
    val coverImagePath: String?
        get() = imagePaths.firstOrNull()

    companion object {
        const val MAX_IMAGES = 3
    }
}
