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
        "berhasil masuk",
        "bi-fast masuk",
        "bi fast masuk",
        "bi-fast kredit",
        "bi fast kredit",
        "bi-fast diterima",
        "bi fast diterima"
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
        "saldo bertambah",
        "bi-fast masuk",
        "bi fast masuk",
        "bi-fast kredit",
        "bi fast kredit",
        "bi-fast diterima",
        "bi fast diterima"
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

    private val OUTGOING_TRANSFER_PATTERN = Regex(
        """(?i)\b(?:transfer|bi[\s-]?fast)\b[^|\n]{0,80}?\bke\b"""
    )

    private val INCOMING_TO_SELF_PATTERN = Regex(
        """(?i)\bke\s+(?:rekening|akun|saldo)\s+(?:anda|kamu|saya)\b"""
    )

    private val AMOUNT_PATTERN = Regex(
        """(?i)(?:rp\.?|idr)\s*([0-9]+(?:[.,][0-9]+)*)(?:\s*(rb|ribu|k|jt|juta|m|miliar|milyar))?\b"""
    )

    private val EXPLICIT_FEE_PREFIX_PATTERN = Regex(
        """(?i)\b(?:biaya\s+(?:admin|transfer|layanan|transaksi|bank)|admin|fee)\b""" +
            """(?:\s+(?:antar\s+)?bank)?""" +
            """\s*:?\s*(?:(?:sebesar|senilai|sejumlah)\s*:?\s*)?$"""
    )

    private val BARE_FEE_PREFIX_PATTERN = Regex(
        """(?i)\bbiaya\b\s*:?\s*$"""
    )

    private val TOTAL_PREFIX_PATTERN = Regex(
        """(?i)\b(?:grand\s+total|""" +
            """total(?:\s+(?:bayar|pembayaran|transaksi|biaya|belanja|diterima|masuk))?|""" +
            """jumlah(?:\s+(?:bayar|pembayaran|transaksi|biaya|diterima|masuk))?)\b\s*:?\s*$"""
    )

    private const val MAX_AMOUNT = 1_000_000_000_000L
    private const val MAX_FEE_AMOUNT = 250_000L
    private const val FEE_PREFIX_WINDOW = 48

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
        val amount = findAmount(combined, type) ?: return null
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
        if (INCOMING_TO_SELF_PATTERN.containsMatchIn(normalized)) {
            return TransactionType.INCOME
        }
        if (OUTGOING_TRANSFER_PATTERN.containsMatchIn(normalized)) {
            return TransactionType.EXPENSE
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

    private data class DetectedAmount(
        val amount: Long,
        val isFee: Boolean,
        val isTotal: Boolean
    )

    private fun findAmount(text: String, type: TransactionType): Long? {
        val detected = mutableListOf<DetectedAmount>()
        var primarySeen = false

        for (match in AMOUNT_PATTERN.findAll(text)) {
            val rawAmount = match.groupValues[1]
            val suffix = match.groupValues[2].takeIf { it.isNotBlank() }
            val amount = parseNominal(rawAmount, suffix) ?: continue

            val prefixStart = (match.range.first - FEE_PREFIX_WINDOW).coerceAtLeast(0)
            val prefix = text.substring(prefixStart, match.range.first)
            val isFee = EXPLICIT_FEE_PREFIX_PATTERN.containsMatchIn(prefix) ||
                (primarySeen && BARE_FEE_PREFIX_PATTERN.containsMatchIn(prefix))
            val isTotal = TOTAL_PREFIX_PATTERN.containsMatchIn(prefix)
            if (!isFee) primarySeen = true

            detected += DetectedAmount(amount, isFee, isTotal)
        }

        // A stated total already includes any fee shown on the same receipt.
        if (type == TransactionType.EXPENSE) {
            detected.firstOrNull { it.isTotal }?.let { return it.amount }
        }

        val primary = detected.firstOrNull { !it.isFee }?.amount ?: return null
        if (type == TransactionType.INCOME) return primary

        var total = primary
        for (item in detected) {
            if (!item.isFee || item.amount > MAX_FEE_AMOUNT) continue
            total += item.amount
            if (total > MAX_AMOUNT) return null
        }

        return total.takeIf { it > 0L }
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

        return amount.takeIf { it in 1L..MAX_AMOUNT }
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
