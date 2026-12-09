package com.saku.finance.data.backup

import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.domain.model.TransactionType
import kotlinx.serialization.Serializable

const val SAKU_BACKUP_VERSION = 1

@Serializable
data class SakuBackup(
    val version: Int = SAKU_BACKUP_VERSION,
    val exportedAtMillis: Long,
    val monthlyBudget: Long,
    val currencyCode: String,
    val languageCode: String,
    val themeMode: ThemeMode,
    val userName: String,
    val categories: List<BackupCategory>,
    val transactions: List<BackupTransaction>
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val monthlyBudget: Long,
    val isDefault: Boolean
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val note: String,
    val timestampMillis: Long
)
