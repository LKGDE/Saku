package com.saku.finance.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.saku.finance.domain.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val monthlyBudget: Long = 0L,
    val isDefault: Boolean = false
)
