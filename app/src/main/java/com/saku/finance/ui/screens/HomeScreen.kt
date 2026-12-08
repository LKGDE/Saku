package com.saku.finance.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.SakuUiState
import com.saku.finance.ui.components.MonthSelectorRow
import com.saku.finance.ui.components.MonthlyBudgetAlert
import com.saku.finance.ui.components.SakuCard
import com.saku.finance.ui.components.TransactionRow
import com.saku.finance.ui.theme.LocalSakuColors
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: SakuUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectFilter: (TransactionType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEditTransaction: (TransactionWithCategory) -> Unit,
    onNavigateToBudget: () -> Unit,
    onOpenPending: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    var showSearch by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saku",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Catatan keuangan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sakuColors.mutedText
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (sakuColors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Ganti tema",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    MonthSelectorRow(
                        selectedMonth = uiState.selectedMonth,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth
                    )
                }
            }
        }

        val pendingTransactions = uiState.pendingTransactions
        if (pendingTransactions.isNotEmpty()) {
            item {
                PendingDetectionBanner(
                    count = pendingTransactions.size,
                    total = pendingTransactions.sumOf { it.amount },
                    onClick = onOpenPending
                )
            }
        }

        // Balance Hero Card
        item {
            SakuCard {
                Text(
                    text = "Saldo Bulan Ini",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = FinanceCalculator.formatCurrency(uiState.summary.netBalance),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CashflowMiniPill(
                        label = "Pemasukan",
                        amount = uiState.summary.totalIncome,
                        color = sakuColors.income,
                        isIncome = true,
                        modifier = Modifier.weight(1f)
                    )
                    CashflowMiniPill(
                        label = "Pengeluaran",
                        amount = uiState.summary.totalExpense,
                        color = sakuColors.expense,
                        isIncome = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = sakuColors.cardBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // Monthly Budget Indicator
                if (uiState.summary.budgetLimit > 0L) {
                    val progress = uiState.summary.budgetProgress
                    val pct = (progress * 100).roundToInt()
                    val barColor = when {
                        progress >= 1f -> sakuColors.expense
                        progress >= 0.8f -> sakuColors.warning
                        else -> sakuColors.income
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToBudget),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Anggaran terpakai $pct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (progress >= 1f) sakuColors.expense else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Batas ${FinanceCalculator.formatCompactCurrency(uiState.summary.budgetLimit)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = sakuColors.subtleSurface,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonthlyBudgetAlert(
                        spentAmount = uiState.summary.totalExpense,
                        budgetLimit = uiState.summary.budgetLimit
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToBudget)
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belum ada batas anggaran bulan ini",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                        Text(
                            text = "Atur →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Filter & Search Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipPill(
                            label = "Semua",
                            selected = uiState.filterType == null,
                            onClick = { onSelectFilter(null) }
                        )
                        FilterChipPill(
                            label = "Pengeluaran",
                            selected = uiState.filterType == TransactionType.EXPENSE,
                            onClick = { onSelectFilter(TransactionType.EXPENSE) }
                        )
                        FilterChipPill(
                            label = "Pemasukan",
                            selected = uiState.filterType == TransactionType.INCOME,
                            onClick = { onSelectFilter(TransactionType.INCOME) }
                        )
                    }
                    IconButton(
                        onClick = {
                            if (showSearch) onSearchQueryChange("")
                            showSearch = !showSearch
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Cari transaksi",
                            tint = sakuColors.mutedText
                        )
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Cari catatan atau kategori...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = sakuColors.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaksi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${uiState.filteredTransactions.size} catatan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
            }
        }

        if (uiState.filteredTransactions.isEmpty()) {
            item {
                SakuCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(sakuColors.subtleSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = sakuColors.mutedText
                            )
                        }
                        Text(
                            text = "Belum ada transaksi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tekan tombol + di kanan bawah untuk mencatat pemasukan atau pengeluaran.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.filteredTransactions,
                key = { it.transaction.id }
            ) { item ->
                TransactionRow(
                    item = item,
                    onClick = { onEditTransaction(item) }
                )
                HorizontalDivider(
                    color = sakuColors.cardBorder.copy(alpha = 0.55f),
                    thickness = 0.7.dp
                )
            }
        }
    }
}

@Composable
private fun PendingDetectionBanner(
    count: Int,
    total: Long,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current

    SakuCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(sakuColors.warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = sakuColors.warning,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count transaksi menunggu konfirmasi",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Total ${FinanceCalculator.formatCurrency(total)} • Ketuk untuk meninjau",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = sakuColors.mutedText
            )
        }
    }
}

@Composable
private fun CashflowMiniPill(
    label: String,
    amount: Long,
    color: Color,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = sakuColors.subtleSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = sakuColors.mutedText
                )
                Text(
                    text = FinanceCalculator.formatCompactCurrency(amount),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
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
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, sakuColors.cardBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else sakuColors.mutedText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
