package com.cresci.finanzas.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cresci.finanzas.core.database.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query(
        """
        SELECT * FROM products
        WHERE businessId = :businessId
        ORDER BY createdAtEpochMs DESC, id DESC
        """
    )
    fun observeAll(businessId: String): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products WHERE businessId = :businessId")
    suspend fun count(businessId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(products: List<ProductEntity>)

    @Query("UPDATE products SET stock = stock - :quantity WHERE id = :productId AND stock >= :quantity")
    suspend fun decrementStock(productId: String, quantity: Int)

    @Query("UPDATE products SET stock = MAX(0, stock + :delta) WHERE id = :productId")
    suspend fun adjustStock(productId: String, delta: Int)

    @Query("UPDATE products SET isArchived = :archived WHERE id = :productId")
    suspend fun setArchived(productId: String, archived: Boolean)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun delete(productId: String)
}
