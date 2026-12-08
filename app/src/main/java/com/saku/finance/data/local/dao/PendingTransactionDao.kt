package com.saku.finance.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.saku.finance.data.local.entity.PendingTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingTransactionDao {
    @Query(
        "SELECT * FROM pending_transactions " +
            "ORDER BY detectedAtMillis DESC, id DESC"
    )
    fun observeAll(): Flow<List<PendingTransactionEntity>>

    @Query(
        "SELECT * FROM pending_transactions " +
            "ORDER BY detectedAtMillis DESC, id DESC"
    )
    suspend fun getAll(): List<PendingTransactionEntity>

    @Query("SELECT * FROM pending_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PendingTransactionEntity?

    @Query(
        "SELECT COUNT(*) FROM pending_transactions " +
            "WHERE sourcePackage = :sourcePackage " +
            "AND amount = :amount " +
            "AND merchant = :merchant " +
            "AND detectedAtMillis >= :sinceMillis"
    )
    suspend fun countRecentDuplicates(
        sourcePackage: String,
        amount: Long,
        merchant: String,
        sinceMillis: Long
    ): Int

    @Insert
    suspend fun insert(pendingTransaction: PendingTransactionEntity): Long

    @Query("DELETE FROM pending_transactions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM pending_transactions")
    suspend fun deleteAll()
}
