package com.saku.finance.data.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object SakuBackupCodec {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(backup: SakuBackup): String = json.encodeToString(backup)

    fun decode(raw: String): SakuBackup {
        val backup = try {
            json.decodeFromString<SakuBackup>(raw)
        } catch (error: SerializationException) {
            throw IllegalArgumentException("File cadangan tidak valid.", error)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("File cadangan tidak valid.", error)
        }
        validate(backup)
        return backup
    }

    fun validate(backup: SakuBackup) {
        require(backup.version == SAKU_BACKUP_VERSION) {
            "Versi cadangan tidak didukung."
        }
        require(backup.monthlyBudget >= 0L) { "Anggaran bulanan tidak valid." }
        require(backup.currencyCode.length == 3) { "Kode mata uang tidak valid." }
        require(backup.languageCode.isNotBlank()) { "Kode bahasa tidak valid." }
        require(backup.userName.isNotBlank()) { "Nama pengguna tidak valid." }

        require(backup.categories.isNotEmpty()) { "Cadangan tidak berisi kategori." }
        val categoryIds = backup.categories.map { it.id }
        require(categoryIds.all { it > 0L }) { "ID kategori tidak valid." }
        require(categoryIds.size == categoryIds.toSet().size) { "ID kategori duplikat." }
        require(backup.categories.all { it.name.isNotBlank() }) { "Nama kategori tidak valid." }
        require(backup.categories.all { it.monthlyBudget >= 0L }) {
            "Anggaran kategori tidak valid."
        }

        val transactionIds = backup.transactions.map { it.id }
        require(transactionIds.all { it > 0L }) { "ID transaksi tidak valid." }
        require(transactionIds.size == transactionIds.toSet().size) { "ID transaksi duplikat." }
        require(backup.transactions.all { it.amount > 0L }) { "Nominal transaksi tidak valid." }
        require(backup.transactions.all { it.categoryId in categoryIds }) {
            "Transaksi merujuk kategori yang tidak ada."
        }
        require(backup.transactions.all { it.timestampMillis > 0L }) {
            "Tanggal transaksi tidak valid."
        }
    }
}
