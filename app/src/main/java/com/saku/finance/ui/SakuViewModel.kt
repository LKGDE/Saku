package com.saku.finance.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.saku.finance.data.backup.SakuBackupManager
import com.saku.finance.data.local.entity.CategoryEntity
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.data.local.entity.TransactionEntity
import com.saku.finance.data.local.entity.TransactionWithCategory
import com.saku.finance.data.preferences.ProfileImageStorage
import com.saku.finance.data.preferences.UserPreferencesRepository
import com.saku.finance.data.preferences.UserProfile
import com.saku.finance.data.repository.SakuRepository
import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.CategoryBreakdown
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.domain.util.MonthlySummary
import com.saku.finance.domain.util.MonthlyTrendPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class SakuUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val themeMode: ThemeMode = ThemeMode.AMOLED_DARK,
    val currencyCode: String = "IDR",
    val languageCode: String = "id",
    val userProfile: UserProfile = UserProfile(),
    val autoDetectPayments: Boolean = false,
    val pendingTransactions: List<PendingTransactionEntity> = emptyList(),
    val pendingLoaded: Boolean = false,
    val summary: MonthlySummary = MonthlySummary(0L, 0L, 0L, 0L, 0f),
    val monthTransactions: List<TransactionWithCategory> = emptyList(),
    val filteredTransactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val expenseBreakdown: List<CategoryBreakdown> = emptyList(),
    val incomeBreakdown: List<CategoryBreakdown> = emptyList(),
    val sixMonthTrend: List<MonthlyTrendPoint> = emptyList(),
    val filterType: TransactionType? = null,
    val searchQuery: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class SakuViewModel(
    private val repository: SakuRepository,
    private val preferences: UserPreferencesRepository,
    private val backupManager: SakuBackupManager
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val filterType = MutableStateFlow<TransactionType?>(null)
    private val searchQuery = MutableStateFlow("")

    private val _backupMessages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val backupMessages: SharedFlow<String> = _backupMessages.asSharedFlow()

    private val monthTransactionsFlow = selectedMonth.flatMapLatest { ym ->
        repository.observeMonthTransactions(ym)
    }

    val uiState: StateFlow<SakuUiState> = combine(
        selectedMonth,
        preferences.themeMode,
        preferences.currencyCode,
        preferences.languageCode,
        preferences.monthlyBudget,
        preferences.userProfile,
        monthTransactionsFlow,
        repository.observeAllTransactions(),
        repository.observeAllCategories(),
        filterType,
        searchQuery,
        preferences.autoDetectPayments,
        repository.observePendingTransactions()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val month = values[0] as YearMonth
        val theme = values[1] as ThemeMode
        val currencyCode = values[2] as String
        val languageCode = values[3] as String
        val budget = values[4] as Long
        val profile = values[5] as UserProfile
        val monthTx = values[6] as List<TransactionWithCategory>
        val allTx = values[7] as List<TransactionWithCategory>
        val categories = values[8] as List<CategoryEntity>
        val activeFilter = values[9] as TransactionType?
        val query = values[10] as String
        val autoDetectPayments = values[11] as Boolean
        val pendingTransactions = values[12] as List<PendingTransactionEntity>

        val filtered = monthTx.filter { item ->
            val matchesType = activeFilter == null || item.transaction.type == activeFilter
            val normalizedQuery = query.trim().lowercase()
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.transaction.note.lowercase().contains(normalizedQuery) ||
                item.category.name.lowercase().contains(normalizedQuery)
            matchesType && matchesQuery
        }

        SakuUiState(
            selectedMonth = month,
            themeMode = theme,
            currencyCode = currencyCode,
            languageCode = languageCode,
            userProfile = profile,
            autoDetectPayments = autoDetectPayments,
            pendingTransactions = pendingTransactions,
            pendingLoaded = true,
            summary = FinanceCalculator.computeMonthlySummary(monthTx, budget),
            monthTransactions = monthTx,
            filteredTransactions = filtered,
            categories = categories,
            expenseBreakdown = FinanceCalculator.computeCategoryBreakdown(
                monthTx,
                TransactionType.EXPENSE
            ),
            incomeBreakdown = FinanceCalculator.computeCategoryBreakdown(
                monthTx,
                TransactionType.INCOME
            ),
            sixMonthTrend = FinanceCalculator.computeSixMonthTrend(allTx, month),
            filterType = activeFilter,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SakuUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun setFilterType(type: TransactionType?) {
        filterType.value = type
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            preferences.setCurrencyCode(code)
        }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch {
            preferences.setLanguageCode(code)
        }
    }

    fun setAutoDetectPayments(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoDetectPayments(enabled)
        }
    }

    fun setMonthlyBudget(amount: Long) {
        viewModelScope.launch {
            preferences.setMonthlyBudget(amount)
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            preferences.setUserName(name)
        }
    }

    fun updateProfilePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ProfileImageStorage.saveProfileImage(context.applicationContext, uri)
            if (savedPath != null) {
                preferences.setProfilePhoto(savedPath, System.currentTimeMillis())
            }
        }
    }

    fun removeProfilePhoto(context: Context) {
        viewModelScope.launch {
            ProfileImageStorage.clearProfileImage(context.applicationContext)
            preferences.setProfilePhoto(null, System.currentTimeMillis())
        }
    }

    fun setCategoryBudget(categoryId: Long, amount: Long) {
        viewModelScope.launch {
            repository.updateCategoryBudget(categoryId, amount)
        }
    }

    fun saveTransaction(
        editingId: Long?,
        pendingId: Long?,
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        note: String,
        timestampMillis: Long
    ) {
        if (amount <= 0L) return
        viewModelScope.launch {
            if (editingId == null) {
                if (pendingId != null) {
                    val confirmed = repository.confirmPendingTransaction(
                        id = pendingId,
                        categoryIdOverride = categoryId,
                        amountOverride = amount,
                        noteOverride = note,
                        timestampOverride = timestampMillis,
                        typeOverride = type
                    )
                    if (confirmed == null) {
                        // The pending row may have been confirmed elsewhere.
                        repository.addTransaction(
                            type = type,
                            amount = amount,
                            categoryId = categoryId,
                            note = note,
                            timestampMillis = timestampMillis
                        )
                    }
                } else {
                    repository.addTransaction(
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        note = note,
                        timestampMillis = timestampMillis
                    )
                }
            } else {
                repository.updateTransaction(
                    TransactionEntity(
                        id = editingId,
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        note = note,
                        timestampMillis = timestampMillis
                    )
                )
            }
        }
    }

    fun confirmPendingTransaction(pendingId: Long) {
        viewModelScope.launch {
            repository.confirmPendingTransaction(pendingId)
        }
    }

    fun ignorePendingTransaction(pendingId: Long) {
        viewModelScope.launch {
            repository.deletePendingTransaction(pendingId)
        }
    }

    fun deleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
        }
    }

    fun addCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(name, type, iconKey, colorHex)
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            repository.clearAllTransactions()
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val message = runCatching { backupManager.exportTo(uri) }
                .fold(
                    onSuccess = {
                        "Cadangan tersimpan: ${it.transactionCount} transaksi, " +
                            "${it.categoryCount} kategori."
                    },
                    onFailure = {
                        "Gagal membuat cadangan: ${it.message ?: "kesalahan tidak dikenal"}"
                    }
                )
            _backupMessages.emit(message)
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val message = runCatching { backupManager.restoreFrom(uri) }
                .fold(
                    onSuccess = {
                        "Data dipulihkan: ${it.transactionCount} transaksi, " +
                            "${it.categoryCount} kategori."
                    },
                    onFailure = {
                        "Gagal memulihkan data: ${it.message ?: "kesalahan tidak dikenal"}"
                    }
                )
            _backupMessages.emit(message)
        }
    }

    class Factory(
        private val repository: SakuRepository,
        private val preferences: UserPreferencesRepository,
        private val backupManager: SakuBackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SakuViewModel(repository, preferences, backupManager) as T
        }
    }
}
