package com.cresci.finanzas.core.database.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.cresci.finanzas.core.database.entity.ReceivableEntryEntity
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
public class ReceivableEntryDao_Impl(
  __db: RoomDatabase,
) : ReceivableEntryDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfReceivableEntryEntity: EntityInsertAdapter<ReceivableEntryEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfReceivableEntryEntity = object :
        EntityInsertAdapter<ReceivableEntryEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `receivable_entries` (`id`,`customerId`,`type`,`amountMinor`,`currency`,`date`,`note`,`syncedAt`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ReceivableEntryEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.customerId)
        statement.bindText(3, entity.type)
        statement.bindLong(4, entity.amountMinor)
        statement.bindText(5, entity.currency)
        statement.bindText(6, entity.date)
        statement.bindText(7, entity.note)
        val _tmpSyncedAt: Long? = entity.syncedAt
        if (_tmpSyncedAt == null) {
          statement.bindNull(8)
        } else {
          statement.bindLong(8, _tmpSyncedAt)
        }
      }
    }
  }

  public override suspend fun insert(entity: ReceivableEntryEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfReceivableEntryEntity.insert(_connection, entity)
  }

  public override fun observeByCustomer(customerId: String): Flow<List<ReceivableEntryEntity>> {
    val _sql: String = "SELECT * FROM receivable_entries WHERE customerId = ? ORDER BY date DESC"
    return createFlow(__db, false, arrayOf("receivable_entries")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, customerId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCustomerId: Int = getColumnIndexOrThrow(_stmt, "customerId")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfAmountMinor: Int = getColumnIndexOrThrow(_stmt, "amountMinor")
        val _columnIndexOfCurrency: Int = getColumnIndexOrThrow(_stmt, "currency")
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfSyncedAt: Int = getColumnIndexOrThrow(_stmt, "syncedAt")
        val _result: MutableList<ReceivableEntryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReceivableEntryEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCustomerId: String
          _tmpCustomerId = _stmt.getText(_columnIndexOfCustomerId)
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
          val _tmpSyncedAt: Long?
          if (_stmt.isNull(_columnIndexOfSyncedAt)) {
            _tmpSyncedAt = null
          } else {
            _tmpSyncedAt = _stmt.getLong(_columnIndexOfSyncedAt)
          }
          _item =
              ReceivableEntryEntity(_tmpId,_tmpCustomerId,_tmpType,_tmpAmountMinor,_tmpCurrency,_tmpDate,_tmpNote,_tmpSyncedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeBalance(customerId: String): Flow<Long?> {
    val _sql: String = """
        |
        |        SELECT SUM(CASE WHEN type = 'CHARGE' THEN amountMinor ELSE -amountMinor END)
        |        FROM receivable_entries
        |        WHERE customerId = ?
        |    
        """.trimMargin()
    return createFlow(__db, false, arrayOf("receivable_entries")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, customerId)
        val _result: Long?
        if (_stmt.step()) {
          val _tmp: Long?
          if (_stmt.isNull(0)) {
            _tmp = null
          } else {
            _tmp = _stmt.getLong(0)
          }
          _result = _tmp
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
