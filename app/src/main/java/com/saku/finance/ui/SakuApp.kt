package com.saku.finance.ui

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.ui.components.ProfileEditorDialog
import com.saku.finance.ui.components.TransactionEditorSheet
import com.saku.finance.ui.screens.AnalyticsScreen
import com.saku.finance.ui.screens.BudgetSettingsScreen
import com.saku.finance.ui.screens.HomeScreen
import com.saku.finance.ui.theme.LocalSakuColors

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
    viewModel: SakuViewModel
) {
    val sakuColors = LocalSakuColors.current
    var currentTab by remember { mutableStateOf(SakuTab.HOME) }
    var showEditor by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionWithCategory?>(null) }
    val context = LocalContext.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingTransaction = null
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
                                        editingTransaction = item
                                        showEditor = true
                                    },
                                    onNavigateToBudget = { currentTab = SakuTab.SETTINGS }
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
                onDismiss = {
                    showEditor = false
                    editingTransaction = null
                },
                onSave = viewModel::saveTransaction,
                onDelete = viewModel::deleteTransaction
            )
        }
    }
}
