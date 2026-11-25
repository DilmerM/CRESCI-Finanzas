package com.cresci.finanzas.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cresci.finanzas.core.database.entity.ReceivableEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceivableEntryDao {
    @Query("SELECT * FROM receivable_entries WHERE customerId = :customerId ORDER BY date DESC")
    fun observeByCustomer(customerId: String): Flow<List<ReceivableEntryEntity>>

    /**
     * Calcula el saldo en BD para evitar cargar toda la lista.
     * CHARGE suma (+), PAYMENT resta (-).
     */
    @Query("""
        SELECT SUM(CASE WHEN type = 'CHARGE' THEN amountMinor ELSE -amountMinor END)
        FROM receivable_entries
        WHERE customerId = :customerId
    """)
    fun observeBalance(customerId: String): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ReceivableEntryEntity)
}
