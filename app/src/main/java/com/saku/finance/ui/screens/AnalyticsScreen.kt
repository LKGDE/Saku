package com.saku.finance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.CategoryBreakdown
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.SakuUiState
import com.saku.finance.ui.components.CategoryDonutChart
import com.saku.finance.ui.components.CategoryIcons
import com.saku.finance.ui.components.MonthSelectorRow
import com.saku.finance.ui.components.SakuCard
import com.saku.finance.ui.components.SixMonthTrendChart
import com.saku.finance.ui.theme.LocalSakuColors
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: SakuUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val activeBreakdown = if (selectedType == TransactionType.EXPENSE) {
        uiState.expenseBreakdown
    } else {
        uiState.incomeBreakdown
    }
    val activeTotal = if (selectedType == TransactionType.EXPENSE) {
        uiState.summary.totalExpense
    } else {
        uiState.summary.totalIncome
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analitik",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Ringkasan & arus kas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sakuColors.mutedText
                    )
                }
                MonthSelectorRow(
                    selectedMonth = uiState.selectedMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }
        }

        // 6-Month Cashflow Trend Card
        item {
            SakuCard {
                Text(
                    text = "Tren 6 Bulan Terakhir",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Perbandingan pemasukan vs pengeluaran",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
                Spacer(modifier = Modifier.height(16.dp))
                SixMonthTrendChart(points = uiState.sixMonthTrend)
            }
        }

        // Category Breakdown Donut Card
        item {
            SakuCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Proporsi Kategori",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChartToggleChip(
                            label = "Keluar",
                            selected = selectedType == TransactionType.EXPENSE,
                            onClick = { selectedType = TransactionType.EXPENSE }
                        )
                        ChartToggleChip(
                            label = "Masuk",
                            selected = selectedType == TransactionType.INCOME,
                            onClick = { selectedType = TransactionType.INCOME }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryDonutChart(
                        breakdown = activeBreakdown,
                        centerLabel = if (selectedType == TransactionType.EXPENSE) "Total Keluar" else "Total Masuk",
                        centerTotal = activeTotal
                    )
                }

                if (activeBreakdown.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Belum ada data ${if (selectedType == TransactionType.EXPENSE) "pengeluaran" else "pemasukan"} pada bulan ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sakuColors.mutedText
                    )
                }
            }
        }

        if (activeBreakdown.isNotEmpty()) {
            items(
                items = activeBreakdown,
                key = { it.category.id }
            ) { item ->
                BreakdownCategoryRow(item = item)
            }
        }
    }
}

@Composable
private fun ChartToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else sakuColors.subtleSurface,
        border = if (selected) null else BorderStroke(1.dp, sakuColors.cardBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else sakuColors.mutedText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun BreakdownCategoryRow(item: CategoryBreakdown) {
    val sakuColors = LocalSakuColors.current
    val catColor = Color(item.category.colorHex)
    val percentInt = (item.percentage * 100f).roundToInt()

    SakuCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryIcons.resolve(item.category.iconKey),
                    contentDescription = item.category.name,
                    tint = catColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = FinanceCalculator.formatCurrency(item.totalAmount),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { item.percentage.coerceIn(0f, 1f) },
                    color = catColor,
                    trackColor = sakuColors.subtleSurface,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$percentInt% dari total",
                        style = MaterialTheme.typography.labelSmall,
                        color = sakuColors.mutedText
                    )
                    if (item.category.monthlyBudget > 0L) {
                        val budgetPct = (item.budgetProgress * 100f).roundToInt()
                        Text(
                            text = "Anggaran $budgetPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.budgetProgress > 1f) sakuColors.expense else sakuColors.mutedText
                        )
                    }
                }
            }
        }
    }
}
