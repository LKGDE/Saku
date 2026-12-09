package com.saku.finance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.model.CurrencyCatalog
import com.saku.finance.domain.model.LanguageCatalog
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.SakuUiState
import com.saku.finance.ui.components.AutoDetectSettingsCard
import com.saku.finance.ui.components.CategoryIcons
import com.saku.finance.ui.components.MonthlyBudgetAlert
import com.saku.finance.ui.components.ProfileAvatar
import com.saku.finance.ui.components.SakuCard
import com.saku.finance.ui.theme.LocalSakuColors
import kotlin.math.roundToInt

@Composable
fun BudgetSettingsScreen(
    uiState: SakuUiState,
    onEditProfile: () -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetMonthlyBudget: (Long) -> Unit,
    onSetCategoryBudget: (Long, Long) -> Unit,
    onAddCategory: (String, TransactionType, String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAutoDetectPayments: (Boolean) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onClearAllTransactions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    var showMonthlyBudgetDialog by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategoryEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { it.type == TransactionType.EXPENSE }
    }
    val spendingByCategoryId = remember(uiState.expenseBreakdown) {
        uiState.expenseBreakdown.associate { it.category.id to it.totalAmount }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Atur & Anggaran",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Kendalikan batas pengeluaran & tema aplikasi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
            }
        }

        item {
            SakuCard(onClick = onEditProfile) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        profile = uiState.userProfile,
                        size = 58.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.userProfile.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Atur nama dan foto profil",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah profil",
                        tint = sakuColors.mutedText
                    )
                }
            }
        }

        // Monthly Budget Card
        item {
            SakuCard(onClick = { showMonthlyBudgetDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anggaran Pengeluaran Bulanan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sakuColors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.summary.budgetLimit > 0L) {
                                FinanceCalculator.formatCurrency(uiState.summary.budgetLimit)
                            } else {
                                "Belum diatur"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah anggaran bulanan",
                        tint = sakuColors.mutedText
                    )
                }

                if (uiState.summary.budgetLimit > 0L) {
                    val progress = uiState.summary.budgetProgress
                    val pct = (progress * 100f).roundToInt()
                    val remaining = uiState.summary.budgetLimit - uiState.summary.totalExpense
                    val barColor = when {
                        progress >= 1f -> sakuColors.expense
                        progress >= 0.8f -> sakuColors.warning
                        else -> sakuColors.income
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = sakuColors.subtleSurface,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Terpakai $pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (progress >= 1f) sakuColors.expense else sakuColors.mutedText
                        )
                        Text(
                            text = if (remaining >= 0L) {
                                "Sisa ${FinanceCalculator.formatCurrency(remaining)}"
                            } else {
                                "Melebihi ${FinanceCalculator.formatCurrency(-remaining)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remaining >= 0L) sakuColors.income else sakuColors.expense
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MonthlyBudgetAlert(
                        spentAmount = uiState.summary.totalExpense,
                        budgetLimit = uiState.summary.budgetLimit
                    )
                }
            }
        }

        item {
            val currency = CurrencyCatalog.find(uiState.currencyCode)
            SakuCard(onClick = { showCurrencyDialog = true }) {
                Column {
                    Text(
                        text = "Mata Uang",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${currency.code} - ${currency.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sakuColors.mutedText
                    )
                }
            }
        }

        item {
            val language = LanguageCatalog.find(uiState.languageCode)
            SakuCard(onClick = { showLanguageDialog = true }) {
                Column {
                    Text(
                        text = "Bahasa",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = language.nativeName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = sakuColors.mutedText
                    )
                }
            }
        }

        // Theme Mode Selector Card
        item {
            SakuCard {
                Text(
                    text = "Tampilan Layar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "AMOLED Gelap menghemat baterai layar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionChip(
                        label = "AMOLED",
                        selected = uiState.themeMode == ThemeMode.AMOLED_DARK,
                        onClick = { onSetThemeMode(ThemeMode.AMOLED_DARK) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionChip(
                        label = "Terang",
                        selected = uiState.themeMode == ThemeMode.LIGHT,
                        onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionChip(
                        label = "Sistem",
                        selected = uiState.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Notification-based payment detection
        item {
            AutoDetectSettingsCard(
                autoDetectEnabled = uiState.autoDetectPayments,
                pendingCount = uiState.pendingTransactions.size,
                onEnabledChange = onSetAutoDetectPayments
            )
        }

        // Backup & restore
        item {
            SakuCard {
                Text(
                    text = "Cadangan Data",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Simpan seluruh riwayat pemasukan dan pengeluaran, kategori, " +
                        "serta anggaran ke file. Data dapat dipulihkan kapan saja.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onBackup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cadangkan Data")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestore,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pulihkan Data")
                }
            }
        }

        // Category Budget Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batas per Kategori",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = { showAddCategoryDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kategori")
                }
            }
        }

        items(
            items = expenseCategories,
            key = { it.id }
        ) { category ->
            val spent = spendingByCategoryId[category.id] ?: 0L
            CategoryBudgetCard(
                category = category,
                spent = spent,
                onEditBudget = { editingCategoryBudget = category },
                onDelete = if (!category.isDefault) {
                    { onDeleteCategory(category) }
                } else null
            )
        }

        // Reset Data Card
        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = { showClearDataDialog = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, sakuColors.expense.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = sakuColors.expense),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Hapus Semua Catatan Transaksi")
            }
        }
    }

    if (showMonthlyBudgetDialog) {
        BudgetInputDialog(
            title = "Anggaran Bulanan",
            subtitle = "Masukkan batas pengeluaran per bulan (isi 0 untuk menonaktifkan).",
            initialAmount = uiState.summary.budgetLimit,
            onDismiss = { showMonthlyBudgetDialog = false },
            onSave = { amount ->
                onSetMonthlyBudget(amount)
                showMonthlyBudgetDialog = false
            }
        )
    }

    editingCategoryBudget?.let { category ->
        BudgetInputDialog(
            title = "Anggaran ${category.name}",
            subtitle = "Batas pengeluaran bulanan untuk kategori ini (0 = tanpa batas).",
            initialAmount = category.monthlyBudget,
            onDismiss = { editingCategoryBudget = null },
            onSave = { amount ->
                onSetCategoryBudget(category.id, amount)
                editingCategoryBudget = null
            }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onAdd = { name, type, iconKey, colorHex ->
                onAddCategory(name, type, iconKey, colorHex)
                showAddCategoryDialog = false
            }
        )
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Pilih Mata Uang") },
            text = {
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(CurrencyCatalog.options, key = { it.code }) { currency ->
                        TextButton(
                            onClick = {
                                onSetCurrency(currency.code)
                                showCurrencyDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${currency.code} - ${currency.displayName}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCurrencyDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Pilih Bahasa") },
            text = {
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(LanguageCatalog.options, key = { it.code }) { language ->
                        TextButton(
                            onClick = {
                                onSetLanguage(language.code)
                                showLanguageDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${language.nativeName} (${language.displayName})",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Hapus Semua Transaksi?") },
            text = {
                Text("Seluruh riwayat pemasukan dan pengeluaran akan dihapus permanen. Kategori dan anggaran tetap tersimpan.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllTransactions()
                        showClearDataDialog = false
                    }
                ) {
                    Text("Hapus", color = sakuColors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else sakuColors.subtleSurface,
        border = if (selected) null else BorderStroke(1.dp, sakuColors.cardBorder)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    category: CategoryEntity,
    spent: Long,
    onEditBudget: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val sakuColors = LocalSakuColors.current
    val catColor = Color(category.colorHex)

    SakuCard(onClick = onEditBudget) {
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
                    imageVector = CategoryIcons.resolve(category.iconKey),
                    contentDescription = category.name,
                    tint = catColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (category.monthlyBudget > 0L) {
                        "${FinanceCalculator.formatCompactCurrency(spent)} / ${FinanceCalculator.formatCompactCurrency(category.monthlyBudget)}"
                    } else {
                        "Terpakai ${FinanceCalculator.formatCompactCurrency(spent)} • Tanpa batas"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = sakuColors.mutedText
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus kategori",
                        tint = sakuColors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (category.monthlyBudget > 0L) {
            val progress = (spent.toFloat() / category.monthlyBudget.toFloat()).coerceAtLeast(0f)
            val barColor = when {
                progress > 1f -> sakuColors.expense
                progress >= 0.8f -> sakuColors.warning
                else -> catColor
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = barColor,
                trackColor = sakuColors.subtleSurface,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
        }
    }
}

@Composable
private fun BudgetInputDialog(
    title: String,
    subtitle: String,
    initialAmount: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var digits by remember(initialAmount) {
        mutableStateOf(if (initialAmount > 0L) initialAmount.toString() else "")
    }
    val parsed = digits.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = digits,
                    onValueChange = { input ->
                        digits = input.filter { it.isDigit() }.take(12)
                    },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp ") },
                    supportingText = {
                        Text(
                            if (parsed > 0L) FinanceCalculator.formatCurrency(parsed)
                            else "Tanpa batas anggaran"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(parsed) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAdd: (String, TransactionType, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var iconKey by remember { mutableStateOf("shopping_bag") }
    var colorHex by remember { mutableLongStateOf(CategoryIcons.presetColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kategori Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("Nama kategori") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeOptionChip(
                        label = "Pengeluaran",
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionChip(
                        label = "Pemasukan",
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Pilih Warna", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.presetColors.forEach { preset ->
                        val selected = preset == colorHex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(preset))
                                .then(
                                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = preset }
                        )
                    }
                }

                Text("Pilih Ikon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.availableIcons.take(12).forEach { (key, vector) ->
                        val selected = key == iconKey
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { iconKey = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.2f) else LocalSakuColors.current.subtleSurface,
                            border = if (selected) BorderStroke(1.dp, Color(colorHex)) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = vector,
                                    contentDescription = key,
                                    tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, type, iconKey, colorHex) },
                enabled = name.isNotBlank()
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
