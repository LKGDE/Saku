package com.saku.finance.data.repository

import com.saku.finance.data.local.DefaultCategories
import com.saku.finance.data.local.dao.CategoryDao
import com.saku.finance.data.local.dao.TransactionDao
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

class SakuRepository(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao
) {
    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

    fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryDao.observeCategoriesByType(type)

    fun observeAllTransactions(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllTransactions()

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
    }
}
