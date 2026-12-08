package com.saku.finance.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.saku.finance.domain.model.TransactionType

@Entity(
    tableName = "pending_transactions",
    indices = [
        Index(value = ["detectedAtMillis"])
    ]
)
data class PendingTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: TransactionType,
    val amount: Long,
    val merchant: String,
    val rawTitle: String,
    val rawText: String,
    val sourcePackage: String,
    val categoryId: Long,
    val timestampMillis: Long,
    val detectedAtMillis: Long,
    val notificationKey: String,
    val notificationPostTime: Long
)
