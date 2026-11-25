package com.cresci.finanzas.core.database.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.cresci.finanzas.core.database.entity.ProductEntity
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
public class ProductDao_Impl(
  __db: RoomDatabase,
) : ProductDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfProductEntity: EntityInsertAdapter<ProductEntity>

  private val __insertAdapterOfProductEntity_1: EntityInsertAdapter<ProductEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfProductEntity = object : EntityInsertAdapter<ProductEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `products` (`id`,`businessId`,`name`,`stock`,`minStock`,`priceMinor`,`unit`,`supplier`,`imagePathsJson`,`storageMode`,`createdAtEpochMs`) VALUES (?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProductEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.businessId)
        statement.bindText(3, entity.name)
        statement.bindLong(4, entity.stock.toLong())
        statement.bindLong(5, entity.minStock.toLong())
        statement.bindLong(6, entity.priceMinor)
        statement.bindText(7, entity.unit)
        val _tmpSupplier: String? = entity.supplier
        if (_tmpSupplier == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpSupplier)
        }
        statement.bindText(9, entity.imagePathsJson)
        statement.bindText(10, entity.storageMode)
        statement.bindLong(11, entity.createdAtEpochMs)
      }
    }
    this.__insertAdapterOfProductEntity_1 = object : EntityInsertAdapter<ProductEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `products` (`id`,`businessId`,`name`,`stock`,`minStock`,`priceMinor`,`unit`,`supplier`,`imagePathsJson`,`storageMode`,`createdAtEpochMs`) VALUES (?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProductEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.businessId)
        statement.bindText(3, entity.name)
        statement.bindLong(4, entity.stock.toLong())
        statement.bindLong(5, entity.minStock.toLong())
        statement.bindLong(6, entity.priceMinor)
        statement.bindText(7, entity.unit)
        val _tmpSupplier: String? = entity.supplier
        if (_tmpSupplier == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpSupplier)
        }
        statement.bindText(9, entity.imagePathsJson)
        statement.bindText(10, entity.storageMode)
        statement.bindLong(11, entity.createdAtEpochMs)
      }
    }
  }

  public override suspend fun upsert(product: ProductEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfProductEntity.insert(_connection, product)
  }

  public override suspend fun insertAllIgnore(products: List<ProductEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfProductEntity_1.insert(_connection, products)
  }

  public override fun observeAll(businessId: String): Flow<List<ProductEntity>> {
    val _sql: String = """
        |
        |        SELECT * FROM products
        |        WHERE businessId = ?
        |        ORDER BY createdAtEpochMs DESC, id DESC
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("products")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, businessId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBusinessId: Int = getColumnIndexOrThrow(_stmt, "businessId")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfStock: Int = getColumnIndexOrThrow(_stmt, "stock")
        val _columnIndexOfMinStock: Int = getColumnIndexOrThrow(_stmt, "minStock")
        val _columnIndexOfPriceMinor: Int = getColumnIndexOrThrow(_stmt, "priceMinor")
        val _columnIndexOfUnit: Int = getColumnIndexOrThrow(_stmt, "unit")
        val _columnIndexOfSupplier: Int = getColumnIndexOrThrow(_stmt, "supplier")
        val _columnIndexOfImagePathsJson: Int = getColumnIndexOrThrow(_stmt, "imagePathsJson")
        val _columnIndexOfStorageMode: Int = getColumnIndexOrThrow(_stmt, "storageMode")
        val _columnIndexOfCreatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "createdAtEpochMs")
        val _result: MutableList<ProductEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ProductEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpBusinessId: String
          _tmpBusinessId = _stmt.getText(_columnIndexOfBusinessId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpStock: Int
          _tmpStock = _stmt.getLong(_columnIndexOfStock).toInt()
          val _tmpMinStock: Int
          _tmpMinStock = _stmt.getLong(_columnIndexOfMinStock).toInt()
          val _tmpPriceMinor: Long
          _tmpPriceMinor = _stmt.getLong(_columnIndexOfPriceMinor)
          val _tmpUnit: String
          _tmpUnit = _stmt.getText(_columnIndexOfUnit)
          val _tmpSupplier: String?
          if (_stmt.isNull(_columnIndexOfSupplier)) {
            _tmpSupplier = null
          } else {
            _tmpSupplier = _stmt.getText(_columnIndexOfSupplier)
          }
          val _tmpImagePathsJson: String
          _tmpImagePathsJson = _stmt.getText(_columnIndexOfImagePathsJson)
          val _tmpStorageMode: String
          _tmpStorageMode = _stmt.getText(_columnIndexOfStorageMode)
          val _tmpCreatedAtEpochMs: Long
          _tmpCreatedAtEpochMs = _stmt.getLong(_columnIndexOfCreatedAtEpochMs)
          _item =
              ProductEntity(_tmpId,_tmpBusinessId,_tmpName,_tmpStock,_tmpMinStock,_tmpPriceMinor,_tmpUnit,_tmpSupplier,_tmpImagePathsJson,_tmpStorageMode,_tmpCreatedAtEpochMs)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun count(businessId: String): Int {
    val _sql: String = "SELECT COUNT(*) FROM products WHERE businessId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, businessId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun decrementStock(productId: String, quantity: Int) {
    val _sql: String = "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, quantity.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, productId)
        _argIndex = 3
        _stmt.bindLong(_argIndex, quantity.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun delete(productId: String) {
    val _sql: String = "DELETE FROM products WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, productId)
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
