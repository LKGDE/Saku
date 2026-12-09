package com.saku.finance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.theme.LocalSakuColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingReviewSheet(
    pendingTransactions: List<PendingTransactionEntity>,
    categories: List<CategoryEntity>,
    onConfirm: (PendingTransactionEntity) -> Unit,
    onEdit: (PendingTransactionEntity) -> Unit,
    onIgnore: (PendingTransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    if (pendingTransactions.isEmpty()) return

    val sakuColors = LocalSakuColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categoryById = categories.associateBy { it.id }
    val total = pendingTransactions.sumOf { it.amount }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Konfirmasi Transaksi",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Ada ${pendingTransactions.size} transaksi senilai total " +
                    "${FinanceCalculator.formatCurrency(total)} yang terdeteksi dari notifikasi. " +
                    "Periksa nominal dan kategorinya sebelum disimpan.",
                style = MaterialTheme.typography.bodyMedium,
                color = sakuColors.mutedText
            )

            pendingTransactions.forEach { pending ->
                val category = categoryById[pending.categoryId]
                val categoryColor = category?.let { Color(it.colorHex) } ?: sakuColors.mutedText
                val isIncome = pending.type == TransactionType.INCOME
                val amountPrefix = if (isIncome) "+" else "-"

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = sakuColors.subtleSurface,
                    border = BorderStroke(1.dp, sakuColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(categoryColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.resolve(category?.iconKey.orEmpty()),
                                    contentDescription = category?.name,
                                    tint = categoryColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pending.merchant.ifBlank {
                                        if (isIncome) "Pemasukan" else "Pembayaran"
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${category?.name ?: "Lainnya"} • " +
                                        FinanceCalculator.formatDateLabel(pending.timestampMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sakuColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = "$amountPrefix${FinanceCalculator.formatCurrency(pending.amount)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isIncome) sakuColors.income else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onConfirm(pending) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Ya, benar",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { onEdit(pending) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            TextButton(
                                onClick = { onIgnore(pending) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Bukan saya",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sakuColors.expense,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Transaksi yang belum dikonfirmasi tetap tersimpan di perangkat ini " +
                    "sampai Anda meninjaunya.",
                style = MaterialTheme.typography.bodySmall,
                color = sakuColors.mutedText
            )
        }
    }
}
