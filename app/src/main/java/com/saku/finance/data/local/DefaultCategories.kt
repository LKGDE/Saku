package com.saku.finance.data.local

import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.domain.model.TransactionType

object DefaultCategories {
    val items: List<CategoryEntity> = listOf(
        // Pengeluaran (Expense)
        CategoryEntity(
            name = "Makan & Minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorHex = 0xFFF43F5EL,
            isDefault = true
        ),
        CategoryEntity(
            name = "Transportasi",
            type = TransactionType.EXPENSE,
            iconKey = "directions_car",
            colorHex = 0xFFF59E0BL,
            isDefault = true
        ),
        CategoryEntity(
            name = "Belanja",
            type = TransactionType.EXPENSE,
            iconKey = "shopping_bag",
            colorHex = 0xFF8B5CF6L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Tagihan & Utilitas",
            type = TransactionType.EXPENSE,
            iconKey = "receipt_long",
            colorHex = 0xFF3B82F6L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Hiburan",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorHex = 0xFFEC4899L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Kesehatan",
            type = TransactionType.EXPENSE,
            iconKey = "favorite",
            colorHex = 0xFF14B8A6L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Pendidikan",
            type = TransactionType.EXPENSE,
            iconKey = "school",
            colorHex = 0xFF6366F1L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Lainnya",
            type = TransactionType.EXPENSE,
            iconKey = "more_horiz",
            colorHex = 0xFF64748BL,
            isDefault = true
        ),

        // Pemasukan (Income)
        CategoryEntity(
            name = "Gaji",
            type = TransactionType.INCOME,
            iconKey = "payments",
            colorHex = 0xFF10B981L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Bonus",
            type = TransactionType.INCOME,
            iconKey = "card_giftcard",
            colorHex = 0xFF34D399L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Usaha",
            type = TransactionType.INCOME,
            iconKey = "storefront",
            colorHex = 0xFF06B6D4L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Investasi",
            type = TransactionType.INCOME,
            iconKey = "trending_up",
            colorHex = 0xFF22C55EL,
            isDefault = true
        ),
        CategoryEntity(
            name = "Hadiah",
            type = TransactionType.INCOME,
            iconKey = "redeem",
            colorHex = 0xFFA855F7L,
            isDefault = true
        ),
        CategoryEntity(
            name = "Lainnya",
            type = TransactionType.INCOME,
            iconKey = "more_horiz",
            colorHex = 0xFF64748BL,
            isDefault = true
        )
    )
}
