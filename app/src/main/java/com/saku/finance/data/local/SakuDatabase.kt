package com.saku.finance.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.saku.finance.data.local.dao.CategoryDao
import com.saku.finance.data.local.dao.TransactionDao
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionEntity

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(SakuConverters::class)
abstract class SakuDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: SakuDatabase? = null

        fun getInstance(context: Context): SakuDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SakuDatabase::class.java,
                    "saku_finance.db"
                )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
