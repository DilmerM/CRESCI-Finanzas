package com.cresci.finanzas.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cresci.finanzas.core.database.dao.CustomerDao
import com.cresci.finanzas.core.database.dao.OutboxDao
import com.cresci.finanzas.core.database.dao.ProductDao
import com.cresci.finanzas.core.database.dao.ReceivableEntryDao
import com.cresci.finanzas.core.database.dao.StockMovementDao
import com.cresci.finanzas.core.database.dao.SupplierDao
import com.cresci.finanzas.core.database.dao.TransactionDao
import com.cresci.finanzas.core.database.entity.AttachmentEntity
import com.cresci.finanzas.core.database.entity.CustomerEntity
import com.cresci.finanzas.core.database.entity.OutboxEntity
import com.cresci.finanzas.core.database.entity.ProductEntity
import com.cresci.finanzas.core.database.entity.ReceivableEntryEntity
import com.cresci.finanzas.core.database.entity.StockMovementEntity
import com.cresci.finanzas.core.database.entity.SupplierEntity
import com.cresci.finanzas.core.database.entity.SyncStateEntity
import com.cresci.finanzas.core.database.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CustomerEntity::class,
        ReceivableEntryEntity::class,
        ProductEntity::class,
        StockMovementEntity::class,
        SupplierEntity::class,
        AttachmentEntity::class,
        OutboxEntity::class,
        SyncStateEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class CresciDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun customerDao(): CustomerDao
    abstract fun receivableEntryDao(): ReceivableEntryDao
    abstract fun productDao(): ProductDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun supplierDao(): SupplierDao
    abstract fun outboxDao(): OutboxDao

    companion object {
        const val DATABASE_NAME = "cresci.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `products` (
                        `id` TEXT NOT NULL,
                        `businessId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `stock` INTEGER NOT NULL,
                        `minStock` INTEGER NOT NULL,
                        `priceMinor` INTEGER NOT NULL,
                        `unit` TEXT NOT NULL,
                        `supplier` TEXT,
                        `imagePathsJson` TEXT NOT NULL,
                        `storageMode` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `sku` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `costPriceMinor` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stock_movements` (
                        `id` TEXT NOT NULL,
                        `businessId` TEXT NOT NULL,
                        `productId` TEXT NOT NULL,
                        `productName` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `quantityDelta` INTEGER NOT NULL,
                        `unitCostMinor` INTEGER NOT NULL,
                        `unitPriceMinor` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `userName` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `suppliers` (
                        `id` TEXT NOT NULL,
                        `businessId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `contactName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `pendingOrderAmountMinor` INTEGER NOT NULL,
                        `pendingOrderNote` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): CresciDatabase =
            Room.databaseBuilder(context, CresciDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
    }
}
