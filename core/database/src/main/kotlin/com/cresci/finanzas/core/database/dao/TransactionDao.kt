package com.cresci.finanzas.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cresci.finanzas.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

data class TransactionTotalsTuple(
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE businessId = :businessId ORDER BY date DESC, id DESC")
    fun observeAll(businessId: String): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE businessId = :businessId
          AND date >= :startDate
          AND date <= :endDate
        ORDER BY date DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeFilteredLimited(
        businessId: String,
        startDate: String,
        endDate: String,
        limit: Int,
    ): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS totalIncomeMinor,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS totalExpenseMinor
        FROM transactions
        WHERE businessId = :businessId
        """
    )
    fun observeTotals(businessId: String): Flow<TransactionTotalsTuple>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): TransactionEntity?

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}
