package com.saku.finance.data.backup

import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SakuBackupCodecTest {

    private fun category(id: Long = 1L) = BackupCategory(
        id = id,
        name = "Makan & Minum",
        type = TransactionType.EXPENSE,
        iconKey = "restaurant",
        colorHex = 0xFFF43F5EL,
        monthlyBudget = 1_000_000L,
        isDefault = true
    )

    private fun transaction(id: Long = 1L, categoryId: Long = 1L) = BackupTransaction(
        id = id,
        type = TransactionType.EXPENSE,
        amount = 15_000L,
        categoryId = categoryId,
        note = "Makan siang",
        timestampMillis = 1_770_000_000_000L
    )

    private fun backup(
        version: Int = SAKU_BACKUP_VERSION,
        categories: List<BackupCategory> = listOf(category()),
        transactions: List<BackupTransaction> = listOf(transaction())
    ) = SakuBackup(
        version = version,
        exportedAtMillis = 1_770_000_000_000L,
        monthlyBudget = 5_000_000L,
        currencyCode = "IDR",
        languageCode = "id",
        themeMode = ThemeMode.AMOLED_DARK,
        userName = "Pengguna",
        categories = categories,
        transactions = transactions
    )

    @Test
    fun roundTripsCompleteHistory() {
        val original = backup(
            transactions = listOf(
                transaction(id = 1L),
                transaction(id = 2L),
                transaction(id = 3L)
            )
        )

        val decoded = SakuBackupCodec.decode(SakuBackupCodec.encode(original))

        assertEquals(original, decoded)
        assertEquals(3, decoded.transactions.size)
    }

    @Test
    fun allowsEmptyTransactionHistory() {
        SakuBackupCodec.validate(backup(transactions = emptyList()))
    }

    @Test
    fun rejectsUnsupportedVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            SakuBackupCodec.validate(backup(version = SAKU_BACKUP_VERSION + 1))
        }
    }

    @Test
    fun rejectsTransactionWithMissingCategory() {
        assertThrows(IllegalArgumentException::class.java) {
            SakuBackupCodec.validate(
                backup(transactions = listOf(transaction(categoryId = 99L)))
            )
        }
    }

    @Test
    fun rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException::class.java) {
            SakuBackupCodec.validate(
                backup(transactions = listOf(transaction().copy(amount = 0L)))
            )
        }
    }

    @Test
    fun rejectsMalformedJson() {
        assertThrows(IllegalArgumentException::class.java) {
            SakuBackupCodec.decode("{not a backup")
        }
    }
}
