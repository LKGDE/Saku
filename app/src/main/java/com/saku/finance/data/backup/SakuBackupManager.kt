package com.saku.finance.data.backup

import android.content.Context
import android.net.Uri
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionEntity
import com.saku.finance.data.preferences.BackupPreferences
import com.saku.finance.data.preferences.UserPreferencesRepository
import com.saku.finance.data.repository.BackupSnapshot
import com.saku.finance.data.repository.SakuRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupSummary(
    val categoryCount: Int,
    val transactionCount: Int
)

class SakuBackupManager(
    private val context: Context,
    private val repository: SakuRepository,
    private val preferences: UserPreferencesRepository
) {

    suspend fun exportTo(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val snapshot = repository.getBackupSnapshot()
        val savedPreferences = preferences.getBackupPreferences()
        val backup = SakuBackup(
            exportedAtMillis = System.currentTimeMillis(),
            monthlyBudget = savedPreferences.monthlyBudget,
            currencyCode = savedPreferences.currencyCode,
            languageCode = savedPreferences.languageCode,
            themeMode = savedPreferences.themeMode,
            userName = savedPreferences.userName,
            categories = snapshot.categories.map { it.toBackupCategory() },
            transactions = snapshot.transactions.map { it.toBackupTransaction() }
        )

        val output = context.contentResolver.openOutputStream(uri)
            ?: error("Tidak dapat membuka file tujuan.")
        output.bufferedWriter().use { writer ->
            writer.write(SakuBackupCodec.encode(backup))
        }

        BackupSummary(
            categoryCount = backup.categories.size,
            transactionCount = backup.transactions.size
        )
    }

    suspend fun restoreFrom(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)
            ?.bufferedReader()
            ?.use { it.readText() }
            ?: error("Tidak dapat membaca file cadangan.")

        val backup = SakuBackupCodec.decode(raw)
        repository.restoreBackup(
            BackupSnapshot(
                categories = backup.categories.map { it.toEntity() },
                transactions = backup.transactions.map { it.toEntity() }
            )
        )
        preferences.restoreBackupPreferences(
            BackupPreferences(
                monthlyBudget = backup.monthlyBudget,
                currencyCode = backup.currencyCode,
                languageCode = backup.languageCode,
                themeMode = backup.themeMode,
                userName = backup.userName
            )
        )

        BackupSummary(
            categoryCount = backup.categories.size,
            transactionCount = backup.transactions.size
        )
    }
}

private fun CategoryEntity.toBackupCategory(): BackupCategory {
    return BackupCategory(
        id = id,
        name = name,
        type = type,
        iconKey = iconKey,
        colorHex = colorHex,
        monthlyBudget = monthlyBudget,
        isDefault = isDefault
    )
}

private fun BackupCategory.toEntity(): CategoryEntity {
    return CategoryEntity(
        id = id,
        name = name,
        type = type,
        iconKey = iconKey,
        colorHex = colorHex,
        monthlyBudget = monthlyBudget,
        isDefault = isDefault
    )
}

private fun TransactionEntity.toBackupTransaction(): BackupTransaction {
    return BackupTransaction(
        id = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        note = note,
        timestampMillis = timestampMillis
    )
}

private fun BackupTransaction.toEntity(): TransactionEntity {
    return TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        note = note,
        timestampMillis = timestampMillis
    )
}
