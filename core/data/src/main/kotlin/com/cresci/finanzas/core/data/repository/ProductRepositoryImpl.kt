package com.cresci.finanzas.core.data.repository

import com.cresci.finanzas.core.database.dao.ProductDao
import com.cresci.finanzas.core.database.entity.ProductEntity
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ProductStorageMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Implementación offline-first del catálogo de inventario sobre Room.
 *
 * REGLA DE NEGOCIO (Almacenamiento Local vs. Nube por Suscripción):
 * - Fase actual: tanto los usuarios de plan normal como cualquier alta de producto
 *   almacenan la información y las imágenes (optimizadas en WebP) de forma LOCAL en el teléfono.
 * - Plan normal (básico): SIEMPRE opera en [ProductStorageMode.LOCAL_ONLY], priorizando ahorro
 *   de espacio mediante compresión previa a WebP.
 * - Plan con suscripción (futura fase): podrá optar por almacenamiento/respaldo en la nube
 *   ([ProductStorageMode.CLOUD_SYNC]).
 *
 * TODO(Negocio-Suscripcion): Cuando se habilite la sincronización en la nube para suscriptores:
 *  1. Recibir/consultar si el usuario tiene suscripción activa Y activó respaldo en nube.
 *  2. Si opta por nube, encolar en `OutboxDao` el evento de producto + subir los `.webp` vía `AttachmentEntity`.
 *  3. Conservar copia local WebP como caché rápida de lectura en Venta de Productos.
 */
class ProductRepositoryImpl(
    private val productDao: ProductDao,
    private val json: Json,
) : ProductRepository {

    private val seedMutex = Mutex()
    private val stringListSerializer = ListSerializer(String.serializer())

    override fun observeAll(businessId: String): Flow<List<InventoryProduct>> =
        productDao.observeAll(businessId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun saveProduct(product: InventoryProduct) {
        // TODO(Negocio-Suscripcion): Reemplazar la coerción a LOCAL_ONLY cuando la nube esté implementada
        //  y el usuario con suscripción activa elija sincronizar sus productos en la nube.
        val resolvedStorageMode = when (product.storageMode) {
            ProductStorageMode.LOCAL_ONLY -> ProductStorageMode.LOCAL_ONLY
            ProductStorageMode.CLOUD_SYNC -> {
                // Por ahora la regla de negocio guarda localmente en el teléfono incluso si es candidato a nube.
                ProductStorageMode.LOCAL_ONLY
            }
        }

        val normalized = product.copy(
            imagePaths = product.imagePaths.take(InventoryProduct.MAX_IMAGES),
            storageMode = resolvedStorageMode,
            createdAtEpochMs = if (product.createdAtEpochMs > 0L) {
                product.createdAtEpochMs
            } else {
                System.currentTimeMillis()
            },
        )
        productDao.upsert(normalized.toEntity())
    }

    override suspend fun decrementStock(productId: String, quantity: Int) {
        if (quantity > 0) {
            productDao.decrementStock(productId, quantity)
        }
    }

    override suspend fun ensureSeeded(businessId: String) {
        seedMutex.withLock {
            if (productDao.count(businessId) > 0) return
            val baseEpoch = 1_700_000_000_000L
            val initialCatalog = listOf(
                InventoryProduct("1", businessId, "Coca Cola 600ml", 48, 12, Money(18_00L), "pza", createdAtEpochMs = baseEpoch + 10),
                InventoryProduct("2", businessId, "Arroz Blanco 1kg", 25, 10, Money(24_50L), "bolsa", createdAtEpochMs = baseEpoch + 9),
                InventoryProduct("3", businessId, "Aceite Vegetal 1L", 14, 8, Money(42_00L), "botella", createdAtEpochMs = baseEpoch + 8),
                InventoryProduct("4", businessId, "Huevo Blanco 30 pzas", 6, 8, Money(85_00L), "cono", createdAtEpochMs = baseEpoch + 7),
                InventoryProduct("5", businessId, "Leche Entera 1L", 32, 10, Money(26_00L), "tetra", createdAtEpochMs = baseEpoch + 6),
                InventoryProduct("6", businessId, "Pan de Caja", 20, 6, Money(35_00L), "paquete", createdAtEpochMs = baseEpoch + 5),
                InventoryProduct("7", businessId, "Jabón de Baño", 15, 5, Money(12_50L), "pza", createdAtEpochMs = baseEpoch + 4),
                InventoryProduct("8", businessId, "Frijoles 1kg", 18, 6, Money(32_00L), "bolsa", createdAtEpochMs = baseEpoch + 3),
                InventoryProduct("9", businessId, "Sal de Mesa 1kg", 30, 8, Money(8_00L), "bolsa", createdAtEpochMs = baseEpoch + 2),
                InventoryProduct("10", businessId, "Azúcar 1kg", 22, 6, Money(22_00L), "bolsa", createdAtEpochMs = baseEpoch + 1),
            )
            productDao.insertAllIgnore(initialCatalog.map { it.toEntity() })
        }
    }

    private fun ProductEntity.toDomain(): InventoryProduct {
        val parsedImages = runCatching {
            json.decodeFromString(stringListSerializer, imagePathsJson)
        }.getOrDefault(emptyList())
        val mode = ProductStorageMode.entries.firstOrNull { it.name == storageMode }
            ?: ProductStorageMode.LOCAL_ONLY
        return InventoryProduct(
            id = id,
            businessId = businessId,
            name = name,
            stock = stock,
            minStock = minStock,
            unitPrice = Money(priceMinor),
            unit = unit,
            supplier = supplier,
            imagePaths = parsedImages.take(InventoryProduct.MAX_IMAGES),
            storageMode = mode,
            createdAtEpochMs = createdAtEpochMs,
        )
    }

    private fun InventoryProduct.toEntity(): ProductEntity = ProductEntity(
        id = id,
        businessId = businessId,
        name = name,
        stock = stock,
        minStock = minStock,
        priceMinor = unitPrice.amountMinor,
        unit = unit,
        supplier = supplier,
        imagePathsJson = json.encodeToString(stringListSerializer, imagePaths.take(InventoryProduct.MAX_IMAGES)),
        storageMode = storageMode.name,
        createdAtEpochMs = createdAtEpochMs,
    )
}
