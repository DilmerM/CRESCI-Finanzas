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
import com.cresci.finanzas.core.database.dao.TransactionDao
import com.cresci.finanzas.core.database.entity.AttachmentEntity
import com.cresci.finanzas.core.database.entity.CustomerEntity
import com.cresci.finanzas.core.database.entity.OutboxEntity
import com.cresci.finanzas.core.database.entity.ProductEntity
import com.cresci.finanzas.core.database.entity.ReceivableEntryEntity
import com.cresci.finanzas.core.database.entity.SyncStateEntity
import com.cresci.finanzas.core.database.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CustomerEntity::class,
        ReceivableEntryEntity::class,
        ProductEntity::class,
        AttachmentEntity::class,
        OutboxEntity::class,
        SyncStateEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class CresciDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun customerDao(): CustomerDao
    abstract fun receivableEntryDao(): ReceivableEntryDao
    abstract fun productDao(): ProductDao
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

        fun create(context: Context): CresciDatabase =
            Room.databaseBuilder(context, CresciDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
