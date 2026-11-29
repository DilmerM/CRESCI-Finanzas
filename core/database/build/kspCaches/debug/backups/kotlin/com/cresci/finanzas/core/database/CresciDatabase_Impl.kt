package com.cresci.finanzas.core.database

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.cresci.finanzas.core.database.dao.CustomerDao
import com.cresci.finanzas.core.database.dao.CustomerDao_Impl
import com.cresci.finanzas.core.database.dao.OutboxDao
import com.cresci.finanzas.core.database.dao.OutboxDao_Impl
import com.cresci.finanzas.core.database.dao.ProductDao
import com.cresci.finanzas.core.database.dao.ProductDao_Impl
import com.cresci.finanzas.core.database.dao.ReceivableEntryDao
import com.cresci.finanzas.core.database.dao.ReceivableEntryDao_Impl
import com.cresci.finanzas.core.database.dao.StockMovementDao
import com.cresci.finanzas.core.database.dao.StockMovementDao_Impl
import com.cresci.finanzas.core.database.dao.SupplierDao
import com.cresci.finanzas.core.database.dao.SupplierDao_Impl
import com.cresci.finanzas.core.database.dao.TransactionDao
import com.cresci.finanzas.core.database.dao.TransactionDao_Impl
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class CresciDatabase_Impl : CresciDatabase() {
  private val _transactionDao: Lazy<TransactionDao> = lazy {
    TransactionDao_Impl(this)
  }

  private val _customerDao: Lazy<CustomerDao> = lazy {
    CustomerDao_Impl(this)
  }

  private val _receivableEntryDao: Lazy<ReceivableEntryDao> = lazy {
    ReceivableEntryDao_Impl(this)
  }

  private val _productDao: Lazy<ProductDao> = lazy {
    ProductDao_Impl(this)
  }

  private val _stockMovementDao: Lazy<StockMovementDao> = lazy {
    StockMovementDao_Impl(this)
  }

  private val _supplierDao: Lazy<SupplierDao> = lazy {
    SupplierDao_Impl(this)
  }

  private val _outboxDao: Lazy<OutboxDao> = lazy {
    OutboxDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(5,
        "f052a3e22cd6f0a8f7f5461541e5960d", "ec151af2978821bfdf1465ce2a109a13") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` TEXT NOT NULL, `businessId` TEXT NOT NULL, `type` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `currency` TEXT NOT NULL, `date` TEXT NOT NULL, `note` TEXT NOT NULL, `reversesId` TEXT, `syncedAt` INTEGER, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `customers` (`id` TEXT NOT NULL, `businessId` TEXT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `syncedAt` INTEGER, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `receivable_entries` (`id` TEXT NOT NULL, `customerId` TEXT NOT NULL, `type` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `currency` TEXT NOT NULL, `date` TEXT NOT NULL, `note` TEXT NOT NULL, `syncedAt` INTEGER, PRIMARY KEY(`id`), FOREIGN KEY(`customerId`) REFERENCES `customers`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_receivable_entries_customerId` ON `receivable_entries` (`customerId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `products` (`id` TEXT NOT NULL, `businessId` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `sku` TEXT NOT NULL, `category` TEXT NOT NULL, `stock` INTEGER NOT NULL, `minStock` INTEGER NOT NULL, `costPriceMinor` INTEGER NOT NULL, `priceMinor` INTEGER NOT NULL, `unit` TEXT NOT NULL, `supplier` TEXT, `imagePathsJson` TEXT NOT NULL, `storageMode` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `stock_movements` (`id` TEXT NOT NULL, `businessId` TEXT NOT NULL, `productId` TEXT NOT NULL, `productName` TEXT NOT NULL, `type` TEXT NOT NULL, `quantityDelta` INTEGER NOT NULL, `unitCostMinor` INTEGER NOT NULL, `unitPriceMinor` INTEGER NOT NULL, `reason` TEXT NOT NULL, `userName` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `suppliers` (`id` TEXT NOT NULL, `businessId` TEXT NOT NULL, `name` TEXT NOT NULL, `contactName` TEXT NOT NULL, `phone` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `pendingOrderAmountMinor` INTEGER NOT NULL, `pendingOrderNote` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `attachments` (`id` TEXT NOT NULL, `ownerType` TEXT NOT NULL, `ownerId` TEXT NOT NULL, `localUri` TEXT NOT NULL, `remoteKey` TEXT, `status` TEXT NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `outbox` (`id` TEXT NOT NULL, `eventType` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `attempts` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `sync_state` (`id` INTEGER NOT NULL, `cursor` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'f052a3e22cd6f0a8f7f5461541e5960d')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `transactions`")
        connection.execSQL("DROP TABLE IF EXISTS `customers`")
        connection.execSQL("DROP TABLE IF EXISTS `receivable_entries`")
        connection.execSQL("DROP TABLE IF EXISTS `products`")
        connection.execSQL("DROP TABLE IF EXISTS `stock_movements`")
        connection.execSQL("DROP TABLE IF EXISTS `suppliers`")
        connection.execSQL("DROP TABLE IF EXISTS `attachments`")
        connection.execSQL("DROP TABLE IF EXISTS `outbox`")
        connection.execSQL("DROP TABLE IF EXISTS `sync_state`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsTransactions: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTransactions.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("businessId", TableInfo.Column("businessId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("amountMinor", TableInfo.Column("amountMinor", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("currency", TableInfo.Column("currency", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("date", TableInfo.Column("date", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("note", TableInfo.Column("note", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("reversesId", TableInfo.Column("reversesId", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTransactions.put("syncedAt", TableInfo.Column("syncedAt", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTransactions: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTransactions: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTransactions: TableInfo = TableInfo("transactions", _columnsTransactions,
            _foreignKeysTransactions, _indicesTransactions)
        val _existingTransactions: TableInfo = read(connection, "transactions")
        if (!_infoTransactions.equals(_existingTransactions)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |transactions(com.cresci.finanzas.core.database.entity.TransactionEntity).
              | Expected:
              |""".trimMargin() + _infoTransactions + """
              |
              | Found:
              |""".trimMargin() + _existingTransactions)
        }
        val _columnsCustomers: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCustomers.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomers.put("businessId", TableInfo.Column("businessId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomers.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomers.put("phone", TableInfo.Column("phone", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomers.put("syncedAt", TableInfo.Column("syncedAt", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCustomers: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCustomers: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoCustomers: TableInfo = TableInfo("customers", _columnsCustomers,
            _foreignKeysCustomers, _indicesCustomers)
        val _existingCustomers: TableInfo = read(connection, "customers")
        if (!_infoCustomers.equals(_existingCustomers)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |customers(com.cresci.finanzas.core.database.entity.CustomerEntity).
              | Expected:
              |""".trimMargin() + _infoCustomers + """
              |
              | Found:
              |""".trimMargin() + _existingCustomers)
        }
        val _columnsReceivableEntries: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsReceivableEntries.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("customerId", TableInfo.Column("customerId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("amountMinor", TableInfo.Column("amountMinor", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("currency", TableInfo.Column("currency", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("date", TableInfo.Column("date", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("note", TableInfo.Column("note", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReceivableEntries.put("syncedAt", TableInfo.Column("syncedAt", "INTEGER", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysReceivableEntries: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysReceivableEntries.add(TableInfo.ForeignKey("customers", "RESTRICT", "NO ACTION",
            listOf("customerId"), listOf("id")))
        val _indicesReceivableEntries: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesReceivableEntries.add(TableInfo.Index("index_receivable_entries_customerId", false,
            listOf("customerId"), listOf("ASC")))
        val _infoReceivableEntries: TableInfo = TableInfo("receivable_entries",
            _columnsReceivableEntries, _foreignKeysReceivableEntries, _indicesReceivableEntries)
        val _existingReceivableEntries: TableInfo = read(connection, "receivable_entries")
        if (!_infoReceivableEntries.equals(_existingReceivableEntries)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |receivable_entries(com.cresci.finanzas.core.database.entity.ReceivableEntryEntity).
              | Expected:
              |""".trimMargin() + _infoReceivableEntries + """
              |
              | Found:
              |""".trimMargin() + _existingReceivableEntries)
        }
        val _columnsProducts: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsProducts.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("businessId", TableInfo.Column("businessId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("description", TableInfo.Column("description", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("sku", TableInfo.Column("sku", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("category", TableInfo.Column("category", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("stock", TableInfo.Column("stock", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("minStock", TableInfo.Column("minStock", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("costPriceMinor", TableInfo.Column("costPriceMinor", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("priceMinor", TableInfo.Column("priceMinor", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("unit", TableInfo.Column("unit", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("supplier", TableInfo.Column("supplier", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("imagePathsJson", TableInfo.Column("imagePathsJson", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("storageMode", TableInfo.Column("storageMode", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("isArchived", TableInfo.Column("isArchived", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsProducts.put("createdAtEpochMs", TableInfo.Column("createdAtEpochMs", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysProducts: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesProducts: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoProducts: TableInfo = TableInfo("products", _columnsProducts, _foreignKeysProducts,
            _indicesProducts)
        val _existingProducts: TableInfo = read(connection, "products")
        if (!_infoProducts.equals(_existingProducts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |products(com.cresci.finanzas.core.database.entity.ProductEntity).
              | Expected:
              |""".trimMargin() + _infoProducts + """
              |
              | Found:
              |""".trimMargin() + _existingProducts)
        }
        val _columnsStockMovements: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsStockMovements.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("businessId", TableInfo.Column("businessId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("productId", TableInfo.Column("productId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("productName", TableInfo.Column("productName", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("quantityDelta", TableInfo.Column("quantityDelta", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("unitCostMinor", TableInfo.Column("unitCostMinor", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("unitPriceMinor", TableInfo.Column("unitPriceMinor", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("reason", TableInfo.Column("reason", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("userName", TableInfo.Column("userName", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStockMovements.put("createdAtEpochMs", TableInfo.Column("createdAtEpochMs",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysStockMovements: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesStockMovements: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoStockMovements: TableInfo = TableInfo("stock_movements", _columnsStockMovements,
            _foreignKeysStockMovements, _indicesStockMovements)
        val _existingStockMovements: TableInfo = read(connection, "stock_movements")
        if (!_infoStockMovements.equals(_existingStockMovements)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |stock_movements(com.cresci.finanzas.core.database.entity.StockMovementEntity).
              | Expected:
              |""".trimMargin() + _infoStockMovements + """
              |
              | Found:
              |""".trimMargin() + _existingStockMovements)
        }
        val _columnsSuppliers: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSuppliers.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("businessId", TableInfo.Column("businessId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("contactName", TableInfo.Column("contactName", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("phone", TableInfo.Column("phone", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("category", TableInfo.Column("category", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("notes", TableInfo.Column("notes", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("pendingOrderAmountMinor", TableInfo.Column("pendingOrderAmountMinor",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("pendingOrderNote", TableInfo.Column("pendingOrderNote", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSuppliers.put("createdAtEpochMs", TableInfo.Column("createdAtEpochMs", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSuppliers: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSuppliers: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSuppliers: TableInfo = TableInfo("suppliers", _columnsSuppliers,
            _foreignKeysSuppliers, _indicesSuppliers)
        val _existingSuppliers: TableInfo = read(connection, "suppliers")
        if (!_infoSuppliers.equals(_existingSuppliers)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |suppliers(com.cresci.finanzas.core.database.entity.SupplierEntity).
              | Expected:
              |""".trimMargin() + _infoSuppliers + """
              |
              | Found:
              |""".trimMargin() + _existingSuppliers)
        }
        val _columnsAttachments: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAttachments.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAttachments.put("ownerType", TableInfo.Column("ownerType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAttachments.put("ownerId", TableInfo.Column("ownerId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAttachments.put("localUri", TableInfo.Column("localUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAttachments.put("remoteKey", TableInfo.Column("remoteKey", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAttachments.put("status", TableInfo.Column("status", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAttachments: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAttachments: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAttachments: TableInfo = TableInfo("attachments", _columnsAttachments,
            _foreignKeysAttachments, _indicesAttachments)
        val _existingAttachments: TableInfo = read(connection, "attachments")
        if (!_infoAttachments.equals(_existingAttachments)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |attachments(com.cresci.finanzas.core.database.entity.AttachmentEntity).
              | Expected:
              |""".trimMargin() + _infoAttachments + """
              |
              | Found:
              |""".trimMargin() + _existingAttachments)
        }
        val _columnsOutbox: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsOutbox.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOutbox.put("eventType", TableInfo.Column("eventType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOutbox.put("payloadJson", TableInfo.Column("payloadJson", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOutbox.put("attempts", TableInfo.Column("attempts", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOutbox.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysOutbox: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesOutbox: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoOutbox: TableInfo = TableInfo("outbox", _columnsOutbox, _foreignKeysOutbox,
            _indicesOutbox)
        val _existingOutbox: TableInfo = read(connection, "outbox")
        if (!_infoOutbox.equals(_existingOutbox)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |outbox(com.cresci.finanzas.core.database.entity.OutboxEntity).
              | Expected:
              |""".trimMargin() + _infoOutbox + """
              |
              | Found:
              |""".trimMargin() + _existingOutbox)
        }
        val _columnsSyncState: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSyncState.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSyncState.put("cursor", TableInfo.Column("cursor", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSyncState: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSyncState: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSyncState: TableInfo = TableInfo("sync_state", _columnsSyncState,
            _foreignKeysSyncState, _indicesSyncState)
        val _existingSyncState: TableInfo = read(connection, "sync_state")
        if (!_infoSyncState.equals(_existingSyncState)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |sync_state(com.cresci.finanzas.core.database.entity.SyncStateEntity).
              | Expected:
              |""".trimMargin() + _infoSyncState + """
              |
              | Found:
              |""".trimMargin() + _existingSyncState)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "transactions", "customers",
        "receivable_entries", "products", "stock_movements", "suppliers", "attachments", "outbox",
        "sync_state")
  }

  public override fun clearAllTables() {
    super.performClear(true, "transactions", "receivable_entries", "customers", "products",
        "stock_movements", "suppliers", "attachments", "outbox", "sync_state")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(TransactionDao::class, TransactionDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CustomerDao::class, CustomerDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ReceivableEntryDao::class,
        ReceivableEntryDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ProductDao::class, ProductDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(StockMovementDao::class, StockMovementDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SupplierDao::class, SupplierDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(OutboxDao::class, OutboxDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun transactionDao(): TransactionDao = _transactionDao.value

  public override fun customerDao(): CustomerDao = _customerDao.value

  public override fun receivableEntryDao(): ReceivableEntryDao = _receivableEntryDao.value

  public override fun productDao(): ProductDao = _productDao.value

  public override fun stockMovementDao(): StockMovementDao = _stockMovementDao.value

  public override fun supplierDao(): SupplierDao = _supplierDao.value

  public override fun outboxDao(): OutboxDao = _outboxDao.value
}
