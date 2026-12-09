package com.saku.finance.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY isDefault DESC, id ASC")
    fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY isDefault DESC, id ASC")
    suspend fun getCategoriesByType(type: TransactionType): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Query(
        "SELECT * FROM categories " +
            "WHERE type = :type AND LOWER(name) = LOWER(:name) LIMIT 1"
    )
    suspend fun findByTypeAndName(type: TransactionType, name: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Query(
        """
        UPDATE categories
        SET monthlyBudget = (
            SELECT MAX(duplicate.monthlyBudget)
            FROM categories AS duplicate
            WHERE duplicate.isDefault = 1
                AND duplicate.name = categories.name
                AND duplicate.type = categories.type
        )
        WHERE isDefault = 1
            AND id = (
                SELECT MIN(canonical.id)
                FROM categories AS canonical
                WHERE canonical.isDefault = 1
                    AND canonical.name = categories.name
                    AND canonical.type = categories.type
            )
        """
    )
    suspend fun preserveDefaultCategoryBudgets()

    @Query(
        """
        UPDATE transactions
        SET categoryId = (
            SELECT MIN(canonical.id)
            FROM categories AS duplicate
            JOIN categories AS canonical
                ON canonical.name = duplicate.name
                AND canonical.type = duplicate.type
                AND canonical.isDefault = 1
            WHERE duplicate.id = transactions.categoryId
                AND duplicate.isDefault = 1
        )
        WHERE categoryId IN (
            SELECT duplicate.id
            FROM categories AS duplicate
            WHERE duplicate.isDefault = 1
                AND duplicate.id != (
                    SELECT MIN(canonical.id)
                    FROM categories AS canonical
                    WHERE canonical.isDefault = 1
                        AND canonical.name = duplicate.name
                        AND canonical.type = duplicate.type
                )
        )
        """
    )
    suspend fun reassignTransactionsFromDuplicateDefaults()

    @Query(
        """
        DELETE FROM categories
        WHERE isDefault = 1
            AND id NOT IN (
                SELECT MIN(id)
                FROM categories
                WHERE isDefault = 1
                GROUP BY name, type
            )
        """
    )
    suspend fun deleteDuplicateDefaultCategories()

    @Transaction
    suspend fun removeDuplicateDefaultCategories() {
        preserveDefaultCategoryBudgets()
        reassignTransactionsFromDuplicateDefaults()
        deleteDuplicateDefaultCategories()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("UPDATE categories SET monthlyBudget = :budget WHERE id = :categoryId")
    suspend fun updateMonthlyBudget(categoryId: Long, budget: Long)
}
