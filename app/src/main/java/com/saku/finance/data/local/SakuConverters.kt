package com.saku.finance.data.local

import androidx.room.TypeConverter
import com.saku.finance.domain.model.TransactionType

class SakuConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        TransactionType.entries.firstOrNull { it.name == value } ?: TransactionType.EXPENSE
}
