package com.saku.finance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.theme.LocalSakuColors
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

data class TransactionEditorDraft(
    val pendingId: Long,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val note: String,
    val timestampMillis: Long
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    categories: List<CategoryEntity>,
    editingTransaction: TransactionWithCategory?,
    initialDraft: TransactionEditorDraft? = null,
    onDismiss: () -> Unit,
    onSave: (
        editingId: Long?,
        pendingId: Long?,
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        note: String,
        timestampMillis: Long
    ) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(editingTransaction, initialDraft) {
        mutableStateOf(
            editingTransaction?.transaction?.type
                ?: initialDraft?.type
                ?: TransactionType.EXPENSE
        )
    }
    var amountDigits by remember(editingTransaction, initialDraft) {
        mutableStateOf(
            editingTransaction?.transaction?.amount?.toString()
                ?: initialDraft?.amount?.toString()
                ?: ""
        )
    }
    var note by remember(editingTransaction, initialDraft) {
        mutableStateOf(
            editingTransaction?.transaction?.note
                ?: initialDraft?.note
                ?: ""
        )
    }
    var timestampMillis by remember(editingTransaction, initialDraft) {
        mutableLongStateOf(
            editingTransaction?.transaction?.timestampMillis
                ?: initialDraft?.timestampMillis
                ?: System.currentTimeMillis()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType }
    }

    var selectedCategoryId by remember(editingTransaction, initialDraft, selectedType, filteredCategories) {
        val existingId = editingTransaction?.transaction?.categoryId ?: initialDraft?.categoryId
        val validExisting = filteredCategories.firstOrNull { it.id == existingId }?.id
        mutableLongStateOf(validExisting ?: filteredCategories.firstOrNull()?.id ?: 0L)
    }

    val parsedAmount = amountDigits.toLongOrNull() ?: 0L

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        editingTransaction != null -> "Ubah Transaksi"
                        initialDraft != null -> "Konfirmasi Transaksi"
                        else -> "Catat Transaksi"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                if (editingTransaction != null) {
                    IconButton(
                        onClick = {
                            onDelete(editingTransaction.transaction.id)
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus transaksi",
                            tint = sakuColors.expense
                        )
                    }
                }
            }

            // Segmented Type Selector
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sakuColors.subtleSurface,
                border = BorderStroke(1.dp, sakuColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TypeSegmentButton(
                        label = "Pengeluaran",
                        selected = selectedType == TransactionType.EXPENSE,
                        accentColor = sakuColors.expense,
                        onClick = { selectedType = TransactionType.EXPENSE },
                        modifier = Modifier.weight(1f)
                    )
                    TypeSegmentButton(
                        label = "Pemasukan",
                        selected = selectedType == TransactionType.INCOME,
                        accentColor = sakuColors.income,
                        onClick = { selectedType = TransactionType.INCOME },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Amount Input + Live Preview
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }.take(12)
                        amountDigits = clean.trimStart('0').ifEmpty {
                            if (clean.isNotEmpty()) "0" else ""
                        }
                    },
                    label = { Text("Nominal (Rp)") },
                    placeholder = { Text("Contoh: 25000") },
                    prefix = { Text("Rp ") },
                    supportingText = {
                        if (parsedAmount > 0L) {
                            Text(FinanceCalculator.formatCurrency(parsedAmount))
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (selectedType == TransactionType.INCOME) sakuColors.income else sakuColors.expense,
                        unfocusedBorderColor = sakuColors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Amount Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickValues = listOf(10_000L to "+10rb", 25_000L to "+25rb", 50_000L to "+50rb", 100_000L to "+100rb")
                    quickValues.forEach { (value, label) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    amountDigits = (parsedAmount + value).toString()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = sakuColors.subtleSurface,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Category Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge,
                    color = sakuColors.mutedText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { category ->
                        val isSelected = category.id == selectedCategoryId
                        val catColor = Color(category.colorHex)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCategoryId = category.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) catColor.copy(alpha = 0.18f) else sakuColors.subtleSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) catColor else sakuColors.cardBorder
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.resolve(category.iconKey),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Note & Date
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                label = { Text("Catatan (opsional)") },
                placeholder = { Text("Misal: Kopi pagi, bensin, gaji") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = sakuColors.cardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = sakuColors.subtleSurface,
                border = BorderStroke(1.dp, sakuColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = sakuColors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Tanggal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                    }
                    Text(
                        text = FinanceCalculator.formatDateLabel(timestampMillis),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Save Button
            val canSave = parsedAmount > 0L && selectedCategoryId > 0L
            Button(
                onClick = {
                    onSave(
                        editingTransaction?.transaction?.id,
                        initialDraft?.pendingId,
                        selectedType,
                        parsedAmount,
                        selectedCategoryId,
                        note,
                        timestampMillis
                    )
                    onDismiss()
                },
                enabled = canSave,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = when {
                        editingTransaction != null -> "Perbarui"
                        initialDraft != null -> "Simpan Transaksi"
                        else -> "Simpan"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val initialUtcMillis = Instant.ofEpochMilli(timestampMillis)
            .atZone(zone)
            .toLocalDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedDate = Instant.ofEpochMilli(utcMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            val currentTime = Instant.ofEpochMilli(timestampMillis)
                                .atZone(zone)
                                .toLocalTime()
                            timestampMillis = pickedDate
                                .atTime(currentTime.takeIf { it != LocalTime.MIDNIGHT } ?: LocalTime.NOON)
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TypeSegmentButton(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)) else null
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) accentColor else LocalSakuColors.current.mutedText
            )
        }
    }
}
