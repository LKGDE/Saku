package com.saku.finance.domain.util

import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Currency

data class MonthlySummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val netBalance: Long,
    val budgetLimit: Long,
    val budgetProgress: Float
)

data class CategoryBreakdown(
    val category: CategoryEntity,
    val totalAmount: Long,
    val percentage: Float,
    val budgetProgress: Float
)

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val label: String,
    val income: Long,
    val expense: Long
)

object FinanceCalculator {
    @Volatile
    private var activeCurrencyCode = "IDR"
    @Volatile
    private var activeLanguageCode = "id"

    fun setRegionalPreferences(currencyCode: String, languageCode: String) {
        activeCurrencyCode = currencyCode.uppercase()
        activeLanguageCode = languageCode.lowercase()
    }

    private fun locale(): Locale {
        val code = activeLanguageCode.split("-", "_").firstOrNull()?.ifBlank { "id" } ?: "id"
        return Locale(code)
    }

    fun formatCurrency(amount: Long, showPlusSign: Boolean = false): String {
        val currency = runCatching { Currency.getInstance(activeCurrencyCode) }.getOrNull()
        val formatter = NumberFormat.getCurrencyInstance(locale())
        if (currency != null) {
            formatter.currency = currency
            formatter.maximumFractionDigits = 0
        }
        val formatted = formatter.format(kotlin.math.abs(amount))
        val prefix = if (currency == null) "$activeCurrencyCode " else ""
        val absFormatted = formatted.removePrefix("-").ifBlank { formatted }
        return when {
            amount < 0 -> "-$absFormatted"
            showPlusSign && amount > 0 -> "+$absFormatted"
            else -> if (currency == null) "$prefix$absFormatted" else absFormatted
        }
    }

    fun formatCompactCurrency(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val prefix = if (amount < 0) "-" else ""
        val symbol = runCatching { Currency.getInstance(activeCurrencyCode).symbol }.getOrElse { activeCurrencyCode }
        return when {
            abs >= 1_000_000_000L -> "${prefix}${symbol} ${formatDecimal(abs / 1_000_000_000.0)}B"
            abs >= 1_000_000L -> "${prefix}${symbol} ${formatDecimal(abs / 1_000_000.0)}M"
            abs >= 1_000L -> "${prefix}${symbol} ${formatDecimal(abs / 1_000.0)}K"
            else -> formatCurrency(amount)
        }
    }

    fun formatRupiah(amount: Long, showPlusSign: Boolean = false): String {
        val indonesianLocale = Locale("id", "ID")
        val formatter = NumberFormat.getNumberInstance(indonesianLocale)
        val absFormatted = formatter.format(kotlin.math.abs(amount))
        return when {
            amount < 0 -> "-Rp $absFormatted"
            showPlusSign && amount > 0 -> "+Rp $absFormatted"
            else -> "Rp $absFormatted"
        }
    }

    fun formatCompactRupiah(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> "${prefix}Rp ${formatDecimal(abs / 1_000_000_000.0)}M"
            abs >= 1_000_000L -> "${prefix}Rp ${formatDecimal(abs / 1_000_000.0)}jt"
            abs >= 1_000L -> "${prefix}Rp ${abs / 1_000L}rb"
            else -> "${prefix}Rp $abs"
        }
    }

    private fun formatDecimal(value: Double): String {
        val rounded = (value * 10).toLong()
        return if (rounded % 10L == 0L) {
            (rounded / 10L).toString()
        } else {
            "${rounded / 10L},${rounded % 10L}"
        }
    }

    fun formatMonthYear(yearMonth: YearMonth): String {
        val indonesianLocale = locale()
        val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indonesianLocale)
        val raw = yearMonth.format(monthYearFormatter)
        return raw.replaceFirstChar { it.titlecase(indonesianLocale) }
    }

    fun formatShortMonth(yearMonth: YearMonth): String {
        val indonesianLocale = locale()
        val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", indonesianLocale)
        return yearMonth.format(shortMonthFormatter)
            .replace(".", "")
            .replaceFirstChar { it.titlecase(indonesianLocale) }
    }

    fun formatDateLabel(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): String {
        val date = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        val indonesianLocale = locale()
        val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", indonesianLocale)
        return when (date) {
            today -> if (activeLanguageCode.startsWith("id")) "Hari ini" else "Today"
            today.minusDays(1) -> if (activeLanguageCode.startsWith("id")) "Kemarin" else "Yesterday"
            else -> date.format(dayHeaderFormatter).replaceFirstChar { it.titlecase(indonesianLocale) }
        }
    }

    fun formatShortDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale())
        return date.format(shortDateFormatter)
    }

    fun monthBoundsMillis(
        yearMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val start = yearMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return start to end
    }

    fun computeMonthlySummary(
        transactions: List<TransactionWithCategory>,
        budgetLimit: Long
    ): MonthlySummary {
        var income = 0L
        var expense = 0L
        for (item in transactions) {
            when (item.transaction.type) {
                TransactionType.INCOME -> income += item.transaction.amount
                TransactionType.EXPENSE -> expense += item.transaction.amount
            }
        }
        val progress = if (budgetLimit > 0L) {
            (expense.toFloat() / budgetLimit.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }
        return MonthlySummary(
            totalIncome = income,
            totalExpense = expense,
            netBalance = income - expense,
            budgetLimit = budgetLimit,
            budgetProgress = progress
        )
    }

    fun computeCategoryBreakdown(
        transactions: List<TransactionWithCategory>,
        type: TransactionType
    ): List<CategoryBreakdown> {
        val filtered = transactions.filter { it.transaction.type == type }
        val grandTotal = filtered.sumOf { it.transaction.amount }
        if (grandTotal <= 0L) return emptyList()

        return filtered
            .groupBy { it.category }
            .map { (category, items) ->
                val total = items.sumOf { it.transaction.amount }
                val budgetProgress = if (category.monthlyBudget > 0L) {
                    (total.toFloat() / category.monthlyBudget.toFloat()).coerceAtLeast(0f)
                } else {
                    0f
                }
                CategoryBreakdown(
                    category = category,
                    totalAmount = total,
                    percentage = total.toFloat() / grandTotal.toFloat(),
                    budgetProgress = budgetProgress
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun computeSixMonthTrend(
        allTransactions: List<TransactionWithCategory>,
        anchorMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MonthlyTrendPoint> {
        val months = (5 downTo 0).map { offset -> anchorMonth.minusMonths(offset.toLong()) }
        val grouped = allTransactions.groupBy { item ->
            YearMonth.from(Instant.ofEpochMilli(item.transaction.timestampMillis).atZone(zoneId))
        }
        return months.map { ym ->
            val items = grouped[ym].orEmpty()
            val income = items.filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amount }
            val expense = items.filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amount }
            MonthlyTrendPoint(
                yearMonth = ym,
                label = formatShortMonth(ym),
                income = income,
                expense = expense
            )
        }
    }
}
