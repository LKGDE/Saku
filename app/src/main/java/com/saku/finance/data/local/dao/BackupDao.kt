package com.saku.finance.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionEntity

@Dao
abstract class BackupDao {

    @Query("SELECT * FROM categories ORDER BY id ASC")
    abstract suspend fun getCategories(): List<CategoryEntity>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    abstract suspend fun getTransactions(): List<TransactionEntity>

    @Query("DELETE FROM transactions")
    abstract suspend fun deleteTransactions()

    @Query("DELETE FROM pending_transactions")
    abstract suspend fun deletePendingTransactions()

    @Query("DELETE FROM categories")
    abstract suspend fun deleteCategories()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Transaction
    open suspend fun replaceAll(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ) {
        deleteTransactions()
        deletePendingTransactions()
        deleteCategories()
        insertCategories(categories)
        insertTransactions(transactions)
    }
}
