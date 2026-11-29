package com.cresci.finanzas.core.database.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.cresci.finanzas.core.database.entity.ProductEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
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
          "INSERT OR REPLACE INTO `products` (`id`,`businessId`,`name`,`description`,`sku`,`category`,`stock`,`minStock`,`costPriceMinor`,`priceMinor`,`unit`,`supplier`,`imagePathsJson`,`storageMode`,`isArchived`,`createdAtEpochMs`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProductEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.businessId)
        statement.bindText(3, entity.name)
        statement.bindText(4, entity.description)
        statement.bindText(5, entity.sku)
        statement.bindText(6, entity.category)
        statement.bindLong(7, entity.stock.toLong())
        statement.bindLong(8, entity.minStock.toLong())
        statement.bindLong(9, entity.costPriceMinor)
        statement.bindLong(10, entity.priceMinor)
        statement.bindText(11, entity.unit)
        val _tmpSupplier: String? = entity.supplier
        if (_tmpSupplier == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpSupplier)
        }
        statement.bindText(13, entity.imagePathsJson)
        statement.bindText(14, entity.storageMode)
        val _tmp: Int = if (entity.isArchived) 1 else 0
        statement.bindLong(15, _tmp.toLong())
        statement.bindLong(16, entity.createdAtEpochMs)
      }
    }
    this.__insertAdapterOfProductEntity_1 = object : EntityInsertAdapter<ProductEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `products` (`id`,`businessId`,`name`,`description`,`sku`,`category`,`stock`,`minStock`,`costPriceMinor`,`priceMinor`,`unit`,`supplier`,`imagePathsJson`,`storageMode`,`isArchived`,`createdAtEpochMs`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProductEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.businessId)
        statement.bindText(3, entity.name)
        statement.bindText(4, entity.description)
        statement.bindText(5, entity.sku)
        statement.bindText(6, entity.category)
        statement.bindLong(7, entity.stock.toLong())
        statement.bindLong(8, entity.minStock.toLong())
        statement.bindLong(9, entity.costPriceMinor)
        statement.bindLong(10, entity.priceMinor)
        statement.bindText(11, entity.unit)
        val _tmpSupplier: String? = entity.supplier
        if (_tmpSupplier == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpSupplier)
        }
        statement.bindText(13, entity.imagePathsJson)
        statement.bindText(14, entity.storageMode)
        val _tmp: Int = if (entity.isArchived) 1 else 0
        statement.bindLong(15, _tmp.toLong())
        statement.bindLong(16, entity.createdAtEpochMs)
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
        val _columnIndexOfDescription: Int = getColumnIndexOrThrow(_stmt, "description")
        val _columnIndexOfSku: Int = getColumnIndexOrThrow(_stmt, "sku")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfStock: Int = getColumnIndexOrThrow(_stmt, "stock")
        val _columnIndexOfMinStock: Int = getColumnIndexOrThrow(_stmt, "minStock")
        val _columnIndexOfCostPriceMinor: Int = getColumnIndexOrThrow(_stmt, "costPriceMinor")
        val _columnIndexOfPriceMinor: Int = getColumnIndexOrThrow(_stmt, "priceMinor")
        val _columnIndexOfUnit: Int = getColumnIndexOrThrow(_stmt, "unit")
        val _columnIndexOfSupplier: Int = getColumnIndexOrThrow(_stmt, "supplier")
        val _columnIndexOfImagePathsJson: Int = getColumnIndexOrThrow(_stmt, "imagePathsJson")
        val _columnIndexOfStorageMode: Int = getColumnIndexOrThrow(_stmt, "storageMode")
        val _columnIndexOfIsArchived: Int = getColumnIndexOrThrow(_stmt, "isArchived")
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
          val _tmpDescription: String
          _tmpDescription = _stmt.getText(_columnIndexOfDescription)
          val _tmpSku: String
          _tmpSku = _stmt.getText(_columnIndexOfSku)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpStock: Int
          _tmpStock = _stmt.getLong(_columnIndexOfStock).toInt()
          val _tmpMinStock: Int
          _tmpMinStock = _stmt.getLong(_columnIndexOfMinStock).toInt()
          val _tmpCostPriceMinor: Long
          _tmpCostPriceMinor = _stmt.getLong(_columnIndexOfCostPriceMinor)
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
          val _tmpIsArchived: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsArchived).toInt()
          _tmpIsArchived = _tmp != 0
          val _tmpCreatedAtEpochMs: Long
          _tmpCreatedAtEpochMs = _stmt.getLong(_columnIndexOfCreatedAtEpochMs)
          _item =
              ProductEntity(_tmpId,_tmpBusinessId,_tmpName,_tmpDescription,_tmpSku,_tmpCategory,_tmpStock,_tmpMinStock,_tmpCostPriceMinor,_tmpPriceMinor,_tmpUnit,_tmpSupplier,_tmpImagePathsJson,_tmpStorageMode,_tmpIsArchived,_tmpCreatedAtEpochMs)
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

  public override suspend fun adjustStock(productId: String, delta: Int) {
    val _sql: String = "UPDATE products SET stock = MAX(0, stock + ?) WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, productId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setArchived(productId: String, archived: Boolean) {
    val _sql: String = "UPDATE products SET isArchived = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (archived) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, productId)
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
