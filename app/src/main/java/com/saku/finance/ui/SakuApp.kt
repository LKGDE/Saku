package com.saku.finance.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.notification.PaymentNotificationManager
import com.saku.finance.ui.components.PendingReviewSheet
import com.saku.finance.ui.components.ProfileEditorDialog
import com.saku.finance.ui.components.TransactionEditorDraft
import com.saku.finance.ui.components.TransactionEditorSheet
import com.saku.finance.ui.screens.AnalyticsScreen
import com.saku.finance.ui.screens.BudgetSettingsScreen
import com.saku.finance.ui.screens.HomeScreen
import com.saku.finance.ui.theme.LocalSakuColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class SakuTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Ringkasan", Icons.Rounded.Home),
    ANALYTICS("Analitik", Icons.Rounded.PieChart),
    SETTINGS("Atur", Icons.Rounded.Tune)
}

@Composable
fun SakuApp(
    uiState: SakuUiState,
    viewModel: SakuViewModel,
    pendingEditId: Long? = null,
    showPendingReviewRequest: Boolean = false,
    onPendingEditConsumed: () -> Unit = {},
    onShowPendingReviewConsumed: () -> Unit = {}
) {
    val sakuColors = LocalSakuColors.current
    var currentTab by remember { mutableStateOf(SakuTab.HOME) }
    var showEditor by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionWithCategory?>(null) }
    var editingDraft by remember { mutableStateOf<TransactionEditorDraft?>(null) }
    var showPendingReview by rememberSaveable { mutableStateOf(false) }
    var pendingPromptShown by rememberSaveable { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(uri)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.backupMessages.collect { message ->
            backupMessage = message
        }
    }

    LaunchedEffect(pendingEditId, uiState.pendingLoaded, uiState.pendingTransactions) {
        val requestedId = pendingEditId ?: return@LaunchedEffect
        if (!uiState.pendingLoaded) return@LaunchedEffect
        pendingPromptShown = true
        val pending = uiState.pendingTransactions.firstOrNull { it.id == requestedId }
        if (pending != null) {
            editingTransaction = null
            editingDraft = pending.toEditorDraft()
            showEditor = true
            showPendingReview = false
        } else if (uiState.pendingTransactions.isNotEmpty()) {
            showPendingReview = true
        }
        onPendingEditConsumed()
    }

    LaunchedEffect(showPendingReviewRequest, uiState.pendingLoaded, uiState.pendingTransactions) {
        if (!showPendingReviewRequest || !uiState.pendingLoaded) return@LaunchedEffect
        pendingPromptShown = true
        if (uiState.pendingTransactions.isNotEmpty()) {
            showPendingReview = true
        }
        onShowPendingReviewConsumed()
    }

    LaunchedEffect(uiState.pendingLoaded, uiState.pendingTransactions.size) {
        if (!uiState.pendingLoaded) return@LaunchedEffect
        if (!pendingPromptShown && uiState.pendingTransactions.isNotEmpty()) {
            if (showEditor || showProfileEditor) return@LaunchedEffect
            pendingPromptShown = true
            showPendingReview = true
        }
        if (uiState.pendingTransactions.isEmpty()) {
            showPendingReview = false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingTransaction = null
                        editingDraft = null
                        showEditor = true
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah transaksi"
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, sakuColors.cardBorder)
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            SakuTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = sakuColors.subtleSurface,
                                        unselectedIconColor = sakuColors.mutedText,
                                        unselectedTextColor = sakuColors.mutedText
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, sakuColors.cardBorder)
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            SakuTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    alwaysShowLabel = true
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 1100.dp)
                            .fillMaxSize()
                    ) {
                        when (currentTab) {
                            SakuTab.HOME -> {
                                HomeScreen(
                                    uiState = uiState,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onToggleTheme = {
                                        val next = if (sakuColors.isDark) ThemeMode.LIGHT else ThemeMode.AMOLED_DARK
                                        viewModel.setThemeMode(next)
                                    },
                                    onSelectFilter = viewModel::setFilterType,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onEditTransaction = { item ->
                                        editingDraft = null
                                        editingTransaction = item
                                        showEditor = true
                                    },
                                    onNavigateToBudget = { currentTab = SakuTab.SETTINGS },
                                    onOpenPending = { showPendingReview = true }
                                )
                            }

                            SakuTab.ANALYTICS -> {
                                AnalyticsScreen(
                                    uiState = uiState,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth
                                )
                            }

                            SakuTab.SETTINGS -> {
                                BudgetSettingsScreen(
                                    uiState = uiState,
                                    onEditProfile = { showProfileEditor = true },
                                    onSetCurrency = viewModel::setCurrencyCode,
                                    onSetLanguage = viewModel::setLanguageCode,
                                    onSetMonthlyBudget = viewModel::setMonthlyBudget,
                                    onSetCategoryBudget = viewModel::setCategoryBudget,
                                    onAddCategory = viewModel::addCategory,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetAutoDetectPayments = viewModel::setAutoDetectPayments,
                                    onBackup = { backupLauncher.launch(backupFileName()) },
                                    onRestore = { showRestoreConfirm = true },
                                    onClearAllTransactions = viewModel::clearAllTransactions
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showProfileEditor) {
            ProfileEditorDialog(
                profile = uiState.userProfile,
                onDismiss = { showProfileEditor = false },
                onSaveName = viewModel::updateUserName,
                onPickPhoto = { uri -> viewModel.updateProfilePhoto(context, uri) },
                onRemovePhoto = { viewModel.removeProfilePhoto(context) }
            )
        }

        if (showEditor) {
            TransactionEditorSheet(
                categories = uiState.categories,
                editingTransaction = editingTransaction,
                initialDraft = editingDraft,
                onDismiss = {
                    showEditor = false
                    editingTransaction = null
                    editingDraft = null
                },
                onSave = { editingId, pendingId, type, amount, categoryId, note, timestampMillis ->
                    viewModel.saveTransaction(
                        editingId = editingId,
                        pendingId = pendingId,
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        note = note,
                        timestampMillis = timestampMillis
                    )
                    if (pendingId != null) {
                        PaymentNotificationManager.cancelPending(context, pendingId)
                    }
                },
                onDelete = viewModel::deleteTransaction
            )
        }

        if (showPendingReview && uiState.pendingTransactions.isNotEmpty()) {
            PendingReviewSheet(
                pendingTransactions = uiState.pendingTransactions,
                categories = uiState.categories,
                onConfirm = { pending ->
                    viewModel.confirmPendingTransaction(pending.id)
                    PaymentNotificationManager.cancelPending(context, pending.id)
                },
                onEdit = { pending ->
                    showPendingReview = false
                    editingTransaction = null
                    editingDraft = pending.toEditorDraft()
                    showEditor = true
                },
                onIgnore = { pending ->
                    viewModel.ignorePendingTransaction(pending.id)
                    PaymentNotificationManager.cancelPending(context, pending.id)
                },
                onDismiss = { showPendingReview = false }
            )
        }

        if (showRestoreConfirm) {
            AlertDialog(
                onDismissRequest = { showRestoreConfirm = false },
                title = { Text("Pulihkan Data?") },
                text = {
                    Text(
                        "Seluruh riwayat pemasukan dan pengeluaran, kategori, anggaran, " +
                            "dan preferensi saat ini akan diganti dengan isi file cadangan."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showRestoreConfirm = false
                            restoreLauncher.launch(
                                arrayOf(
                                    "application/json",
                                    "text/plain",
                                    "application/octet-stream"
                                )
                            )
                        }
                    ) {
                        Text("Pilih File")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRestoreConfirm = false }) {
                        Text("Batal")
                    }
                }
            )
        }

        backupMessage?.let { message ->
            AlertDialog(
                onDismissRequest = { backupMessage = null },
                title = { Text("Cadangan Data") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { backupMessage = null }) {
                        Text("Tutup")
                    }
                }
            )
        }
    }
}

private fun backupFileName(): String {
    val stamp = LocalDateTime.now()
        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
    return "saku-backup-$stamp.json"
}

private fun PendingTransactionEntity.toEditorDraft(): TransactionEditorDraft {
    return TransactionEditorDraft(
        pendingId = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        note = merchant.ifBlank { rawTitle },
        timestampMillis = timestampMillis
    )
}
