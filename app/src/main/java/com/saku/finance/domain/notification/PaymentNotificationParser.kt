package com.saku.finance.domain.notification

import com.saku.finance.domain.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode

data class PaymentNotificationPayload(
    val packageName: String,
    val title: String,
    val text: String,
    val bigText: String = "",
    val subText: String = "",
    val postTimeMillis: Long = System.currentTimeMillis()
)

data class ParsedPaymentNotification(
    val type: TransactionType,
    val amount: Long,
    val merchant: String,
    val rawTitle: String,
    val rawText: String,
    val timestampMillis: Long
)

/**
 * Heuristic parser for Indonesian bank and e-wallet payment notifications.
 *
 * It intentionally errs on the side of false negatives: a false positive creates
 * an unwanted pending transaction, while a missed notification can still be
 * entered manually.
 */
object PaymentNotificationParser {

    private val INCOME_KEYWORDS = listOf(
        "dana masuk",
        "uang masuk",
        "dana diterima",
        "uang diterima",
        "transfer masuk",
        "menerima transfer",
        "menerima dana",
        "anda menerima",
        "kamu menerima",
        "pemasukan",
        "credited",
        "incoming transfer",
        "saldo bertambah",
        "berhasil masuk"
    )

    private val STRONG_INCOME_KEYWORDS = listOf(
        "dana masuk",
        "uang masuk",
        "transfer masuk",
        "dana diterima",
        "uang diterima",
        "menerima transfer",
        "menerima dana",
        "anda menerima",
        "kamu menerima",
        "berhasil masuk",
        "saldo bertambah"
    )

    private val EXPENSE_KEYWORDS = listOf(
        "pembayaran",
        "pembelian",
        "qris",
        "payment",
        "purchase",
        "debit",
        "pengeluaran",
        "transfer berhasil",
        "berhasil transfer",
        "transfer ke",
        "bayar",
        "paid",
        "transaksi berhasil"
    )

    private val IGNORED_KEYWORDS = listOf(
        "otp",
        "kode verifikasi",
        "jangan bagikan",
        "one time password",
        "top up",
        "topup",
        "isi saldo",
        "tarik tunai",
        "gagal",
        "failed",
        "dibatalkan",
        "cancelled",
        "canceled",
        "tidak berhasil",
        "kedaluwarsa",
        "jatuh tempo",
        "menunggu pembayaran",
        "belum dibayar",
        "sedang diproses",
        "diproses",
        "processing"
    )

    private val PROMO_KEYWORDS = listOf(
        "promo",
        "voucher",
        "diskon",
        "cashback",
        "poin",
        "reward",
        "undian"
    )

    private val SUCCESS_KEYWORDS = listOf(
        "berhasil",
        "sukses",
        "success",
        "paid"
    )

    private val AMOUNT_PATTERN = Regex(
        """(?i)(?:rp\.?|idr)\s*([0-9]+(?:[.,][0-9]+)*)(?:\s*(rb|ribu|k|jt|juta|m|miliar|milyar))?"""
    )

    private val MERCHANT_BEFORE_AMOUNT_PATTERN = Regex(
        """(?i)\b(?:untuk|kepada|merchant(?:\s*:)?|di|ke|pada)\s+([A-Za-z0-9][A-Za-z0-9 .,'&/+\-]{1,80}?)\s+(?=sebesar\b|senilai\b|sejumlah\b)"""
    )

    private val MERCHANT_EXPLICIT_PATTERN = Regex(
        """(?i)\bmerchant\s*:?\s*([A-Za-z0-9][A-Za-z0-9 .,'&/+\-]{1,80}?)(?=\s*(?:rp\.?|idr)\b|[.;|\n]|$)"""
    )

    private val MERCHANT_FROM_PATTERN = Regex(
        """(?i)\bdari\s+([A-Za-z0-9][A-Za-z0-9 .,'&/+\-]{1,80}?)(?=\s*(?:sebesar|senilai|sejumlah)\b|\s*(?:rp\.?|idr)\b|[.;|\n]|$)"""
    )

    private val MERCHANT_AFTER_PREFIX_PATTERN = Regex(
        """(?i)\b(?:di|untuk|ke|kepada)\s+([A-Za-z0-9][A-Za-z0-9 .,'&/+\-]{1,80}?)(?=\s*(?:rp\.?|idr)\b|[.;|\n]|$)"""
    )

    private val GENERIC_MERCHANTS = setOf(
        "aplikasi",
        "aplikasi dana",
        "aplikasi seabank",
        "akun anda",
        "bank",
        "dana",
        "internet banking",
        "mobile banking",
        "ovo",
        "pembayaran",
        "pembayaran qris",
        "qris",
        "rekening anda",
        "saldo",
        "seabank",
        "transaksi",
        "transfer"
    )

    fun parse(payload: PaymentNotificationPayload): ParsedPaymentNotification? {
        val title = payload.title.trim()
        val body = listOf(payload.text, payload.bigText, payload.subText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("\n")

        if (title.isEmpty() && body.isEmpty()) return null

        val combined = listOf(title, body)
            .filter { it.isNotEmpty() }
            .joinToString(" | ")
        val normalized = normalize(combined)

        if (shouldIgnore(normalize(title), normalized)) return null

        val type = resolveType(title, normalized) ?: return null
        val amount = findAmount(combined) ?: return null
        val merchant = extractMerchant(combined, type)

        return ParsedPaymentNotification(
            type = type,
            amount = amount,
            merchant = merchant,
            rawTitle = title,
            rawText = body,
            timestampMillis = payload.postTimeMillis.takeIf { it > 0L }
                ?: System.currentTimeMillis()
        )
    }

    private fun shouldIgnore(normalizedTitle: String, normalized: String): Boolean {
        if (IGNORED_KEYWORDS.any { normalized.contains(it) }) return true

        val promoInTitle = PROMO_KEYWORDS.any { normalizedTitle.contains(it) }
        if (promoInTitle) return true

        // Payment receipts often mention earned points or cashback. Only treat
        // promo wording as a promo notification when there is no success marker.
        val promoInBody = PROMO_KEYWORDS.any { normalized.contains(it) }
        val hasSuccessMarker = SUCCESS_KEYWORDS.any { normalized.contains(it) }
        return promoInBody && !hasSuccessMarker
    }

    private fun resolveType(title: String, normalized: String): TransactionType? {
        val normalizedTitle = normalize(title)
        if (STRONG_INCOME_KEYWORDS.any { normalized.contains(it) }) {
            return TransactionType.INCOME
        }

        val incomeInTitle = INCOME_KEYWORDS.any { normalizedTitle.contains(it) }
        val expenseInTitle = EXPENSE_KEYWORDS.any { normalizedTitle.contains(it) }
        val incomeInBody = INCOME_KEYWORDS.any { normalized.contains(it) }
        val expenseInBody = EXPENSE_KEYWORDS.any { normalized.contains(it) }

        return when {
            incomeInTitle && !expenseInTitle -> TransactionType.INCOME
            expenseInTitle && !incomeInTitle -> TransactionType.EXPENSE
            incomeInTitle -> TransactionType.INCOME
            expenseInTitle -> TransactionType.EXPENSE
            incomeInBody && !expenseInBody -> TransactionType.INCOME
            expenseInBody && !incomeInBody -> TransactionType.EXPENSE
            incomeInBody || expenseInBody -> TransactionType.EXPENSE
            else -> null
        }
    }

    private fun findAmount(text: String): Long? {
        val match = AMOUNT_PATTERN.find(text) ?: return null
        val rawAmount = match.groupValues[1]
        val suffix = match.groupValues[2].takeIf { it.isNotBlank() }
        return parseNominal(rawAmount, suffix)
    }

    internal fun parseNominal(rawAmount: String, suffix: String?): Long? {
        val base = toBigDecimal(rawAmount, hasSuffix = suffix != null) ?: return null
        val multiplier = when (suffix?.lowercase()) {
            "rb", "ribu", "k" -> 1_000L
            "jt", "juta" -> 1_000_000L
            "m", "miliar", "milyar" -> 1_000_000_000L
            else -> 1L
        }
        val amount = base
            .multiply(BigDecimal.valueOf(multiplier))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()

        return amount.takeIf { it in 1L..1_000_000_000_000L }
    }

    private fun toBigDecimal(rawAmount: String, hasSuffix: Boolean): BigDecimal? {
        val raw = rawAmount.trim()
        if (raw.isEmpty()) return null

        val lastDot = raw.lastIndexOf('.')
        val lastComma = raw.lastIndexOf(',')
        var decimalIndex = -1

        if (lastDot >= 0 && lastComma >= 0) {
            val candidate = maxOf(lastDot, lastComma)
            if (raw.length - candidate - 1 in 1..2) {
                decimalIndex = candidate
            }
        } else if (lastDot >= 0 || lastComma >= 0) {
            val candidate = maxOf(lastDot, lastComma)
            val digitsAfterSeparator = raw.length - candidate - 1
            if (hasSuffix && digitsAfterSeparator in 1..2) {
                decimalIndex = candidate
            }
        }

        val normalized = if (decimalIndex >= 0) {
            val integerPart = raw.substring(0, decimalIndex).filter { it.isDigit() }
            val fractionPart = raw.substring(decimalIndex + 1).filter { it.isDigit() }
            "$integerPart.$fractionPart"
        } else {
            raw.filter { it.isDigit() }
        }

        if (normalized.isBlank() || normalized == ".") return null
        return normalized.toBigDecimalOrNull()
    }

    private fun extractMerchant(text: String, type: TransactionType): String {
        val patterns = listOf(
            MERCHANT_BEFORE_AMOUNT_PATTERN,
            MERCHANT_EXPLICIT_PATTERN,
            MERCHANT_FROM_PATTERN,
            MERCHANT_AFTER_PREFIX_PATTERN
        )

        for (pattern in patterns) {
            val raw = pattern.find(text)?.groupValues?.getOrNull(1) ?: continue
            val cleaned = cleanMerchant(raw)
            if (cleaned != null) return cleaned
        }

        return when (type) {
            TransactionType.INCOME -> "Pemasukan"
            TransactionType.EXPENSE -> "Pembayaran"
        }
    }

    private fun cleanMerchant(raw: String): String? {
        val cleaned = raw
            .replace(Regex("""(?i)\s+(?:telah|sudah)\b.*$"""), "")
            .replace(Regex("""(?i)\s+masuk\s+ke\s+(?:saldo|rekening|akun)\b.*$"""), "")
            .replace(Regex("""(?i)\s+(?:ke|di)\s+(?:saldo|rekening|akun)\b.*$"""), "")
            .replace(Regex("""(?i)\s+(?:berhasil|sebesar|senilai|sejumlah)\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.', ',', ';', ':', '|', '-')
            .take(60)

        if (cleaned.isBlank()) return null
        val normalized = cleaned.lowercase()
        if (normalized in GENERIC_MERCHANTS) return null
        if (normalized.startsWith("aplikasi ")) return null
        if (normalized.startsWith("rekening ")) return null
        if (normalized.startsWith("akun ")) return null
        return cleaned
    }

    private fun normalize(value: String): String {
        return value
            .lowercase()
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
