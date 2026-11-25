package com.cresci.finanzas.core.database.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.cresci.finanzas.core.database.entity.TransactionEntity
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class TransactionDao_Impl(
  __db: RoomDatabase,
) : TransactionDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTransactionEntity: EntityInsertAdapter<TransactionEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTransactionEntity = object : EntityInsertAdapter<TransactionEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `transactions` (`id`,`businessId`,`type`,`amountMinor`,`currency`,`date`,`note`,`reversesId`,`syncedAt`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TransactionEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.businessId)
        statement.bindText(3, entity.type)
        statement.bindLong(4, entity.amountMinor)
        statement.bindText(5, entity.currency)
        statement.bindText(6, entity.date)
        statement.bindText(7, entity.note)
        val _tmpReversesId: String? = entity.reversesId
        if (_tmpReversesId == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpReversesId)
        }
        val _tmpSyncedAt: Long? = entity.syncedAt
        if (_tmpSyncedAt == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpSyncedAt)
        }
      }
    }
  }

  public override suspend fun insert(entity: TransactionEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfTransactionEntity.insert(_connection, entity)
  }

  public override fun observeAll(businessId: String): Flow<List<TransactionEntity>> {
    val _sql: String = "SELECT * FROM transactions WHERE businessId = ? ORDER BY date DESC, id DESC"
    return createFlow(__db, false, arrayOf("transactions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, businessId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBusinessId: Int = getColumnIndexOrThrow(_stmt, "businessId")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfAmountMinor: Int = getColumnIndexOrThrow(_stmt, "amountMinor")
        val _columnIndexOfCurrency: Int = getColumnIndexOrThrow(_stmt, "currency")
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfReversesId: Int = getColumnIndexOrThrow(_stmt, "reversesId")
        val _columnIndexOfSyncedAt: Int = getColumnIndexOrThrow(_stmt, "syncedAt")
        val _result: MutableList<TransactionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TransactionEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpBusinessId: String
          _tmpBusinessId = _stmt.getText(_columnIndexOfBusinessId)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpAmountMinor: Long
          _tmpAmountMinor = _stmt.getLong(_columnIndexOfAmountMinor)
          val _tmpCurrency: String
          _tmpCurrency = _stmt.getText(_columnIndexOfCurrency)
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpReversesId: String?
          if (_stmt.isNull(_columnIndexOfReversesId)) {
            _tmpReversesId = null
          } else {
            _tmpReversesId = _stmt.getText(_columnIndexOfReversesId)
          }
          val _tmpSyncedAt: Long?
          if (_stmt.isNull(_columnIndexOfSyncedAt)) {
            _tmpSyncedAt = null
          } else {
            _tmpSyncedAt = _stmt.getLong(_columnIndexOfSyncedAt)
          }
          _item =
              TransactionEntity(_tmpId,_tmpBusinessId,_tmpType,_tmpAmountMinor,_tmpCurrency,_tmpDate,_tmpNote,_tmpReversesId,_tmpSyncedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeFilteredLimited(
    businessId: String,
    startDate: String,
    endDate: String,
    limit: Int,
  ): Flow<List<TransactionEntity>> {
    val _sql: String = """
        |
        |        SELECT * FROM transactions
        |        WHERE businessId = ?
        |          AND date >= ?
        |          AND date <= ?
        |        ORDER BY date DESC, id DESC
        |        LIMIT ?
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("transactions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, businessId)
        _argIndex = 2
        _stmt.bindText(_argIndex, startDate)
        _argIndex = 3
        _stmt.bindText(_argIndex, endDate)
        _argIndex = 4
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBusinessId: Int = getColumnIndexOrThrow(_stmt, "businessId")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfAmountMinor: Int = getColumnIndexOrThrow(_stmt, "amountMinor")
        val _columnIndexOfCurrency: Int = getColumnIndexOrThrow(_stmt, "currency")
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfReversesId: Int = getColumnIndexOrThrow(_stmt, "reversesId")
        val _columnIndexOfSyncedAt: Int = getColumnIndexOrThrow(_stmt, "syncedAt")
        val _result: MutableList<TransactionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TransactionEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpBusinessId: String
          _tmpBusinessId = _stmt.getText(_columnIndexOfBusinessId)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpAmountMinor: Long
          _tmpAmountMinor = _stmt.getLong(_columnIndexOfAmountMinor)
          val _tmpCurrency: String
          _tmpCurrency = _stmt.getText(_columnIndexOfCurrency)
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpReversesId: String?
          if (_stmt.isNull(_columnIndexOfReversesId)) {
            _tmpReversesId = null
          } else {
            _tmpReversesId = _stmt.getText(_columnIndexOfReversesId)
          }
          val _tmpSyncedAt: Long?
          if (_stmt.isNull(_columnIndexOfSyncedAt)) {
            _tmpSyncedAt = null
          } else {
            _tmpSyncedAt = _stmt.getLong(_columnIndexOfSyncedAt)
          }
          _item =
              TransactionEntity(_tmpId,_tmpBusinessId,_tmpType,_tmpAmountMinor,_tmpCurrency,_tmpDate,_tmpNote,_tmpReversesId,_tmpSyncedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeTotals(businessId: String): Flow<TransactionTotalsTuple> {
    val _sql: String = """
        |
        |        SELECT
        |            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS totalIncomeMinor,
        |            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS totalExpenseMinor
        |        FROM transactions
        |        WHERE businessId = ?
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("transactions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, businessId)
        val _columnIndexOfTotalIncomeMinor: Int = 0
        val _columnIndexOfTotalExpenseMinor: Int = 1
        val _result: TransactionTotalsTuple
        if (_stmt.step()) {
          val _tmpTotalIncomeMinor: Long
          _tmpTotalIncomeMinor = _stmt.getLong(_columnIndexOfTotalIncomeMinor)
          val _tmpTotalExpenseMinor: Long
          _tmpTotalExpenseMinor = _stmt.getLong(_columnIndexOfTotalExpenseMinor)
          _result = TransactionTotalsTuple(_tmpTotalIncomeMinor,_tmpTotalExpenseMinor)
        } else {
          error("The query result was empty, but expected a single row to return a NON-NULL object of type <com.cresci.finanzas.core.database.dao.TransactionTotalsTuple>.")
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun findById(id: String): TransactionEntity? {
    val _sql: String = "SELECT * FROM transactions WHERE id = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBusinessId: Int = getColumnIndexOrThrow(_stmt, "businessId")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfAmountMinor: Int = getColumnIndexOrThrow(_stmt, "amountMinor")
        val _columnIndexOfCurrency: Int = getColumnIndexOrThrow(_stmt, "currency")
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfReversesId: Int = getColumnIndexOrThrow(_stmt, "reversesId")
        val _columnIndexOfSyncedAt: Int = getColumnIndexOrThrow(_stmt, "syncedAt")
        val _result: TransactionEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpBusinessId: String
          _tmpBusinessId = _stmt.getText(_columnIndexOfBusinessId)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpAmountMinor: Long
          _tmpAmountMinor = _stmt.getLong(_columnIndexOfAmountMinor)
          val _tmpCurrency: String
          _tmpCurrency = _stmt.getText(_columnIndexOfCurrency)
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpReversesId: String?
          if (_stmt.isNull(_columnIndexOfReversesId)) {
            _tmpReversesId = null
          } else {
            _tmpReversesId = _stmt.getText(_columnIndexOfReversesId)
          }
          val _tmpSyncedAt: Long?
          if (_stmt.isNull(_columnIndexOfSyncedAt)) {
            _tmpSyncedAt = null
          } else {
            _tmpSyncedAt = _stmt.getLong(_columnIndexOfSyncedAt)
          }
          _result =
              TransactionEntity(_tmpId,_tmpBusinessId,_tmpType,_tmpAmountMinor,_tmpCurrency,_tmpDate,_tmpNote,_tmpReversesId,_tmpSyncedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: String) {
    val _sql: String = "DELETE FROM transactions WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
