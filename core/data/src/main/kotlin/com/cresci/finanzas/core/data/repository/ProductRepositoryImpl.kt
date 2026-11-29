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

    override suspend fun adjustStock(productId: String, delta: Int) {
        if (delta != 0) {
            productDao.adjustStock(productId, delta)
        }
    }

    override suspend fun setArchived(productId: String, archived: Boolean) {
        productDao.setArchived(productId, archived)
    }

    override suspend fun deleteProduct(productId: String) {
        productDao.delete(productId)
    }

    override suspend fun ensureSeeded(businessId: String) {
        seedMutex.withLock {
            if (productDao.count(businessId) > 0) return
            val baseEpoch = 1_700_000_000_000L
            val initialCatalog = listOf(
                InventoryProduct(id = "1", businessId = businessId, name = "Coca Cola 600ml", category = "Bebidas", stock = 48, minStock = 12, unitPrice = Money(18_00L), unit = "Unidad", createdAtEpochMs = baseEpoch + 10),
                InventoryProduct(id = "2", businessId = businessId, name = "Arroz Blanco 1kg", category = "Abarrotes", stock = 25, minStock = 10, unitPrice = Money(24_50L), unit = "Kilogramo", createdAtEpochMs = baseEpoch + 9),
                InventoryProduct(id = "3", businessId = businessId, name = "Aceite Vegetal 1L", category = "Abarrotes", stock = 14, minStock = 8, unitPrice = Money(42_00L), unit = "Litro", createdAtEpochMs = baseEpoch + 8),
                InventoryProduct(id = "4", businessId = businessId, name = "Huevo Blanco 30 pzas", category = "Abarrotes", stock = 6, minStock = 8, unitPrice = Money(85_00L), unit = "Caja", createdAtEpochMs = baseEpoch + 7),
                InventoryProduct(id = "5", businessId = businessId, name = "Leche Entera 1L", category = "Lácteos", stock = 32, minStock = 10, unitPrice = Money(26_00L), unit = "Litro", createdAtEpochMs = baseEpoch + 6),
                InventoryProduct(id = "6", businessId = businessId, name = "Pan de Caja", category = "Abarrotes", stock = 20, minStock = 6, unitPrice = Money(35_00L), unit = "Paquete", createdAtEpochMs = baseEpoch + 5),
                InventoryProduct(id = "7", businessId = businessId, name = "Jabón de Baño", category = "Cuidado Personal", stock = 15, minStock = 5, unitPrice = Money(12_50L), unit = "Unidad", createdAtEpochMs = baseEpoch + 4),
                InventoryProduct(id = "8", businessId = businessId, name = "Frijoles 1kg", category = "Abarrotes", stock = 18, minStock = 6, unitPrice = Money(32_00L), unit = "Kilogramo", createdAtEpochMs = baseEpoch + 3),
                InventoryProduct(id = "9", businessId = businessId, name = "Sal de Mesa 1kg", category = "Abarrotes", stock = 30, minStock = 8, unitPrice = Money(8_00L), unit = "Kilogramo", createdAtEpochMs = baseEpoch + 2),
                InventoryProduct(id = "10", businessId = businessId, name = "Azúcar 1kg", category = "Abarrotes", stock = 22, minStock = 6, unitPrice = Money(22_00L), unit = "Kilogramo", createdAtEpochMs = baseEpoch + 1),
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
            description = description,
            sku = sku,
            category = category,
            stock = stock,
            minStock = minStock,
            costPrice = Money(costPriceMinor),
            unitPrice = Money(priceMinor),
            unit = unit,
            supplier = supplier,
            imagePaths = parsedImages.take(InventoryProduct.MAX_IMAGES),
            storageMode = mode,
            isArchived = isArchived,
            createdAtEpochMs = createdAtEpochMs,
        )
    }

    private fun InventoryProduct.toEntity(): ProductEntity = ProductEntity(
        id = id,
        businessId = businessId,
        name = name,
        description = description,
        sku = sku,
        category = category,
        stock = stock,
        minStock = minStock,
        costPriceMinor = costPrice.amountMinor,
        priceMinor = unitPrice.amountMinor,
        unit = unit,
        supplier = supplier,
        imagePathsJson = json.encodeToString(stringListSerializer, imagePaths.take(InventoryProduct.MAX_IMAGES)),
        storageMode = storageMode.name,
        isArchived = isArchived,
        createdAtEpochMs = createdAtEpochMs,
    )
}
