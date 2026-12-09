package com.saku.finance.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.saku.finance.data.local.dao.BackupDao
import com.saku.finance.data.local.dao.CategoryDao
import com.saku.finance.data.local.dao.PendingTransactionDao
import com.saku.finance.data.local.dao.TransactionDao
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.data.local.entity.TransactionEntity

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, PendingTransactionEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(SakuConverters::class)
abstract class SakuDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun pendingTransactionDao(): PendingTransactionDao
    abstract fun backupDao(): BackupDao

    companion object {
        @Volatile
        private var INSTANCE: SakuDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `merchant` TEXT NOT NULL,
                        `rawTitle` TEXT NOT NULL,
                        `rawText` TEXT NOT NULL,
                        `sourcePackage` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `detectedAtMillis` INTEGER NOT NULL,
                        `notificationKey` TEXT NOT NULL,
                        `notificationPostTime` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pending_transactions_detectedAtMillis` " +
                        "ON `pending_transactions` (`detectedAtMillis`)"
                )
            }
        }

        fun getInstance(context: Context): SakuDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SakuDatabase::class.java,
                    "saku_finance.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
