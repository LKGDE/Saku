package com.saku.finance.data.repository

import com.saku.finance.data.local.DefaultCategories
import com.saku.finance.data.local.dao.BackupDao
import com.saku.finance.data.local.dao.CategoryDao
import com.saku.finance.data.local.dao.PendingTransactionDao
import com.saku.finance.data.local.dao.TransactionDao
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.data.local.entity.TransactionEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.notification.MerchantCategoryClassifier
import com.saku.finance.domain.util.FinanceCalculator
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

data class BackupSnapshot(
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>
)

class SakuRepository(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val pendingTransactionDao: PendingTransactionDao,
    private val backupDao: BackupDao
) {
    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

    fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryDao.observeCategoriesByType(type)

    fun observeAllTransactions(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllTransactions()

    fun observePendingTransactions(): Flow<List<PendingTransactionEntity>> =
        pendingTransactionDao.observeAll()

    fun observeMonthTransactions(yearMonth: YearMonth): Flow<List<TransactionWithCategory>> {
        val (startMillis, endMillis) = FinanceCalculator.monthBoundsMillis(yearMonth)
        return transactionDao.observeTransactionsInRange(startMillis, endMillis)
    }

    suspend fun ensureDefaultCategories() {
        categoryDao.removeDuplicateDefaultCategories()
        if (categoryDao.getCategoryCount() == 0) {
            categoryDao.insertAll(DefaultCategories.items)
        }
    }

    suspend fun getPendingTransactionsOnce(): List<PendingTransactionEntity> =
        pendingTransactionDao.getAll()

    suspend fun getPendingTransaction(id: Long): PendingTransactionEntity? =
        pendingTransactionDao.getById(id)

    suspend fun addPendingTransaction(
        pendingTransaction: PendingTransactionEntity,
        duplicateWindowMillis: Long = 120_000L
    ): Long? {
        if (pendingTransaction.amount <= 0L) return null
        val duplicates = pendingTransactionDao.countRecentDuplicates(
            sourcePackage = pendingTransaction.sourcePackage,
            amount = pendingTransaction.amount,
            merchant = pendingTransaction.merchant,
            sinceMillis = pendingTransaction.detectedAtMillis - duplicateWindowMillis
        )
        if (duplicates > 0) return null
        return pendingTransactionDao.insert(pendingTransaction)
    }

    suspend fun deletePendingTransaction(id: Long) {
        pendingTransactionDao.deleteById(id)
    }

    suspend fun confirmPendingTransaction(
        id: Long,
        categoryIdOverride: Long? = null,
        amountOverride: Long? = null,
        noteOverride: String? = null,
        timestampOverride: Long? = null,
        typeOverride: TransactionType? = null
    ): Long? {
        val pending = pendingTransactionDao.getById(id) ?: return null
        val type = typeOverride ?: pending.type
        val category = resolvePendingCategory(
            type = type,
            preferredCategoryId = categoryIdOverride ?: pending.categoryId,
            merchant = pending.merchant,
            rawText = pending.rawText
        ) ?: return null

        // Claim the pending row before inserting so a double tap on the
        // notification action cannot create the same transaction twice.
        if (pendingTransactionDao.deleteById(id) == 0) return null

        return transactionDao.insert(
            TransactionEntity(
                type = type,
                amount = amountOverride ?: pending.amount,
                categoryId = category.id,
                note = (noteOverride ?: pending.merchant).trim(),
                timestampMillis = timestampOverride ?: pending.timestampMillis
            )
        )
    }

    suspend fun resolveAutoCategoryId(
        type: TransactionType,
        merchant: String,
        rawText: String
    ): Long? {
        val suggestedName = MerchantCategoryClassifier.suggestCategoryName(
            merchant = merchant,
            rawText = rawText,
            type = type
        )
        val suggested = suggestedName?.let { categoryDao.findByTypeAndName(type, it) }
        val fallback = categoryDao.findByTypeAndName(type, "Lainnya")
            ?: categoryDao.getCategoriesByType(type).firstOrNull()

        return suggested?.id ?: fallback?.id
    }

    private suspend fun resolvePendingCategory(
        type: TransactionType,
        preferredCategoryId: Long,
        merchant: String,
        rawText: String
    ): CategoryEntity? {
        val preferred = categoryDao.getById(preferredCategoryId)
            ?.takeIf { it.type == type }
        if (preferred != null) return preferred

        val suggestedName = MerchantCategoryClassifier.suggestCategoryName(
            merchant = merchant,
            rawText = rawText,
            type = type
        )
        val suggested = suggestedName?.let { categoryDao.findByTypeAndName(type, it) }
        return suggested
            ?: categoryDao.findByTypeAndName(type, "Lainnya")
            ?: categoryDao.getCategoriesByType(type).firstOrNull()
    }

    suspend fun addTransaction(
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        note: String,
        timestampMillis: Long
    ) {
        transactionDao.insert(
            TransactionEntity(
                type = type,
                amount = amount,
                categoryId = categoryId,
                note = note.trim(),
                timestampMillis = timestampMillis
            )
        )
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.update(transaction.copy(note = transaction.note.trim()))
    }

    suspend fun deleteTransaction(transactionId: Long) {
        transactionDao.deleteById(transactionId)
    }

    suspend fun addCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long,
        monthlyBudget: Long = 0L
    ): Long {
        return categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                type = type,
                iconKey = iconKey,
                colorHex = colorHex,
                monthlyBudget = monthlyBudget.coerceAtLeast(0L),
                isDefault = false
            )
        )
    }

    suspend fun updateCategoryBudget(categoryId: Long, budget: Long) {
        categoryDao.updateMonthlyBudget(categoryId, budget.coerceAtLeast(0L))
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        if (!category.isDefault) {
            categoryDao.delete(category)
        }
    }

    suspend fun clearAllTransactions() {
        transactionDao.deleteAll()
        pendingTransactionDao.deleteAll()
    }

    suspend fun getBackupSnapshot(): BackupSnapshot {
        return BackupSnapshot(
            categories = backupDao.getCategories(),
            transactions = backupDao.getTransactions()
        )
    }

    suspend fun restoreBackup(snapshot: BackupSnapshot) {
        backupDao.replaceAll(snapshot.categories, snapshot.transactions)
    }
}
