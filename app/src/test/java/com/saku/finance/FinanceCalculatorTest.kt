package com.saku.finance

import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class FinanceCalculatorTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    private val foodCategory = CategoryEntity(
        id = 1L,
        name = "Makan & Minum",
        type = TransactionType.EXPENSE,
        iconKey = "restaurant",
        colorHex = 0xFFF43F5EL,
        monthlyBudget = 1_000_000L,
        isDefault = true
    )

    private val transportCategory = CategoryEntity(
        id = 2L,
        name = "Transportasi",
        type = TransactionType.EXPENSE,
        iconKey = "directions_car",
        colorHex = 0xFFF59E0BL,
        monthlyBudget = 0L,
        isDefault = true
    )

    private val salaryCategory = CategoryEntity(
        id = 3L,
        name = "Gaji",
        type = TransactionType.INCOME,
        iconKey = "payments",
        colorHex = 0xFF10B981L,
        monthlyBudget = 0L,
        isDefault = true
    )

    @Test
    fun formatRupiah_formatsPositiveNegativeAndCompactCorrectly() {
        assertEquals("Rp 25.000", FinanceCalculator.formatRupiah(25_000L))
        assertEquals("-Rp 150.000", FinanceCalculator.formatRupiah(-150_000L))
        assertEquals("+Rp 5.000.000", FinanceCalculator.formatRupiah(5_000_000L, showPlusSign = true))
        assertEquals("Rp 25rb", FinanceCalculator.formatCompactRupiah(25_000L))
        assertEquals("Rp 1,5jt", FinanceCalculator.formatCompactRupiah(1_500_000L))
        assertEquals("Rp 2jt", FinanceCalculator.formatCompactRupiah(2_000_000L))
    }

    @Test
    fun computeMonthlySummary_calculatesIncomeExpenseNetAndBudgetProgress() {
        val transactions = listOf(
            tx(1L, TransactionType.INCOME, 5_000_000L, salaryCategory, 1000L),
            tx(2L, TransactionType.EXPENSE, 750_000L, foodCategory, 2000L),
            tx(3L, TransactionType.EXPENSE, 250_000L, transportCategory, 3000L)
        )

        val summary = FinanceCalculator.computeMonthlySummary(transactions, budgetLimit = 2_000_000L)

        assertEquals(5_000_000L, summary.totalIncome)
        assertEquals(1_000_000L, summary.totalExpense)
        assertEquals(4_000_000L, summary.netBalance)
        assertEquals(0.5f, summary.budgetProgress, 0.001f)
    }

    @Test
    fun computeCategoryBreakdown_groupsAndSortsDescending() {
        val transactions = listOf(
            tx(1L, TransactionType.EXPENSE, 200_000L, transportCategory, 1000L),
            tx(2L, TransactionType.EXPENSE, 500_000L, foodCategory, 2000L),
            tx(3L, TransactionType.EXPENSE, 300_000L, foodCategory, 3000L),
            tx(4L, TransactionType.INCOME, 4_000_000L, salaryCategory, 4000L)
        )

        val breakdown = FinanceCalculator.computeCategoryBreakdown(transactions, TransactionType.EXPENSE)

        assertEquals(2, breakdown.size)
        assertEquals(foodCategory.id, breakdown[0].category.id)
        assertEquals(800_000L, breakdown[0].totalAmount)
        assertEquals(0.8f, breakdown[0].percentage, 0.001f)
        assertEquals(0.8f, breakdown[0].budgetProgress, 0.001f)

        assertEquals(transportCategory.id, breakdown[1].category.id)
        assertEquals(200_000L, breakdown[1].totalAmount)
        assertEquals(0.2f, breakdown[1].percentage, 0.001f)
    }

    @Test
    fun computeSixMonthTrend_returnsSixOrderedMonths() {
        val anchor = YearMonth.of(2026, 12)
        val decMillis = LocalDate.of(2026, 12, 1).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val octMillis = LocalDate.of(2026, 10, 15).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

        val transactions = listOf(
            tx(1L, TransactionType.INCOME, 6_000_000L, salaryCategory, decMillis),
            tx(2L, TransactionType.EXPENSE, 500_000L, foodCategory, octMillis)
        )

        val trend = FinanceCalculator.computeSixMonthTrend(transactions, anchor, zone)

        assertEquals(6, trend.size)
        assertEquals(YearMonth.of(2026, 7), trend.first().yearMonth)
        assertEquals(YearMonth.of(2026, 12), trend.last().yearMonth)
        assertEquals(6_000_000L, trend.last().income)
        assertEquals(500_000L, trend[3].expense)
        assertTrue(trend.all { it.label.isNotBlank() })
    }

    private fun tx(
        id: Long,
        type: TransactionType,
        amount: Long,
        category: CategoryEntity,
        millis: Long
    ): TransactionWithCategory {
        return TransactionWithCategory(
            transaction = TransactionEntity(
                id = id,
                type = type,
                amount = amount,
                categoryId = category.id,
                note = "",
                timestampMillis = millis
            ),
            category = category
        )
    }
}
