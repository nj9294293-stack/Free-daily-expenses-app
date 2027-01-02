package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.model.PaymentMode
import com.example.data.model.ThemePreference
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.HisabRepository
import com.example.data.sync.AuthManager
import com.example.data.sync.SignInResult
import com.example.data.sync.SyncManager
import com.example.util.DateUtils
import com.example.util.InrFormatter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    TIMELINE("Timeline"),
    ANALYTICS("Analytics"),
    BACKUP("Backup")
}

enum class DateRangeFilter(val label: String) {
    THIS_MONTH("This Month"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time")
}

data class CategorySlice(
    val category: CategoryEntity,
    val total: Double,
    val count: Int,
    val percentage: Float
)

data class PaymentSplit(
    val mode: PaymentMode,
    val total: Double,
    val count: Int,
    val percentage: Float
)

data class DailyBarPoint(
    val day: Int,
    val dateIso: String,
    val total: Double,
    val count: Int
)

data class DayGroup(
    val dateIso: String,
    val label: String,
    val total: Double,
    val expenses: List<ExpenseEntity>
)

data class FrequentExpenseTemplate(
    val title: String,
    val amount: Double,
    val categoryId: String,
    val paymentMode: PaymentMode,
    val usageCount: Int
)

data class TimelineFilters(
    val searchQuery: String = "",
    val selectedCategoryId: String? = null,
    val selectedPaymentMode: PaymentMode? = null,
    val dateRange: DateRangeFilter = DateRangeFilter.THIS_MONTH
)

data class SnackbarEvent(
    val message: String,
    val undoExpense: ExpenseEntity? = null
)

data class HisabUiState(
    val selectedYearMonth: String = DateUtils.currentYearMonth(),
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val categories: List<CategoryEntity> = emptyList(),
    val categoryMap: Map<String, CategoryEntity> = emptyMap(),
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val monthExpenses: List<ExpenseEntity> = emptyList(),
    val monthTotal: Double = 0.0,
    val previousMonthTotal: Double = 0.0,
    val monthBudget: Double = 40000.0,
    val budgetRemaining: Double = 40000.0,
    val budgetProgress: Float = 0f,
    val todayTotal: Double = 0.0,
    val todayCount: Int = 0,
    val dailyAverage: Double = 0.0,
    val categoryBreakdown: List<CategorySlice> = emptyList(),
    val paymentBreakdown: List<PaymentSplit> = emptyList(),
    val dailyTrend: List<DailyBarPoint> = emptyList(),
    val frequentTemplates: List<FrequentExpenseTemplate> = emptyList(),
    val timelineFilters: TimelineFilters = TimelineFilters(),
    val timelineGroups: List<DayGroup> = emptyList(),
    val timelineFilteredTotal: Double = 0.0,
    val timelineFilteredCount: Int = 0,
    val hasAnyExpenses: Boolean = false,
    val isLoading: Boolean = true
)

data class FamilySyncUiState(
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val familyId: String? = null,
    val lastSyncedAt: Long? = null,
    val isAuthBusy: Boolean = false,
    val isSyncBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class HisabViewModel(
    private val repository: HisabRepository,
    private val themePreferences: ThemePreferences,
    private val authManager: AuthManager,
    private val syncManager: SyncManager
) : ViewModel() {

    private val _selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _timelineFilters = MutableStateFlow(TimelineFilters())
    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab

    private val _showExpenseSheet = MutableStateFlow(false)
    val showExpenseSheet: StateFlow<Boolean> = _showExpenseSheet

    private val _editingExpense = MutableStateFlow<ExpenseEntity?>(null)
    val editingExpense: StateFlow<ExpenseEntity?> = _editingExpense

    private val _showBudgetDialog = MutableStateFlow(false)
    val showBudgetDialog: StateFlow<Boolean> = _showBudgetDialog

    private val _showClearDialog = MutableStateFlow(false)
    val showClearDialog: StateFlow<Boolean> = _showClearDialog

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val _expandedDates = MutableStateFlow<Set<String>?>(null)
    val expandedDates: StateFlow<Set<String>?> = _expandedDates

    private data class CoreDataBundle(
        val categories: List<CategoryEntity>,
        val expenses: List<ExpenseEntity>,
        val budgets: List<MonthlyBudgetEntity>,
        val defaultBudget: Double,
        val themePref: ThemePreference
    )

    private val coreDataFlow = combine(
        repository.categories,
        repository.expenses,
        repository.budgets,
        themePreferences.defaultBudget,
        themePreferences.themePreference
    ) { categories, expenses, budgets, defaultBudget, themePref ->
        CoreDataBundle(categories, expenses, budgets, defaultBudget, themePref)
    }

    val uiState: StateFlow<HisabUiState> = combine(
        coreDataFlow,
        _selectedYearMonth,
        _timelineFilters
    ) { core, selectedYm, filters ->
        computeUiState(core, selectedYm, filters)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HisabUiState()
    )

    private val _syncTransient = MutableStateFlow(SyncTransientState())

    private data class SyncTransientState(
        val isAuthBusy: Boolean = false,
        val isSyncBusy: Boolean = false,
        val statusMessage: String? = null,
        val isError: Boolean = false
    )

    val familySyncState: StateFlow<FamilySyncUiState> = combine(
        authManager.currentUser,
        themePreferences.familyId,
        themePreferences.lastSyncedAt,
        _syncTransient
    ) { user, familyId, lastSyncedAt, transient ->
        FamilySyncUiState(
            isSignedIn = user != null,
            userEmail = user?.email,
            familyId = familyId,
            lastSyncedAt = lastSyncedAt,
            isAuthBusy = transient.isAuthBusy,
            isSyncBusy = transient.isSyncBusy,
            statusMessage = transient.statusMessage,
            isError = transient.isError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FamilySyncUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
    }

    override fun onCleared() {
        authManager.release()
        super.onCleared()
    }

    // ---- Family Cloud Sync ----
    fun signInWithGoogle(uiContext: Context) {
        viewModelScope.launch {
            _syncTransient.update { it.copy(isAuthBusy = true, statusMessage = null, isError = false) }
            when (val result = authManager.signInWithGoogle(uiContext)) {
                is SignInResult.Success -> {
                    _syncTransient.update {
                        it.copy(
                            isAuthBusy = false,
                            statusMessage = "Signed in as ${result.user.email ?: "Google user"}",
                            isError = false
                        )
                    }
                    _snackbarEvents.emit(SnackbarEvent("Signed in to Google"))
                }
                is SignInResult.Cancelled -> {
                    _syncTransient.update { it.copy(isAuthBusy = false) }
                }
                is SignInResult.Error -> {
                    _syncTransient.update {
                        it.copy(isAuthBusy = false, statusMessage = result.message, isError = true)
                    }
                }
            }
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            _syncTransient.update { it.copy(isAuthBusy = true, statusMessage = null, isError = false) }
            authManager.signOut()
            _syncTransient.update { it.copy(isAuthBusy = false, statusMessage = "Signed out", isError = false) }
            _snackbarEvents.emit(SnackbarEvent("Signed out"))
        }
    }

    fun createFamily() {
        viewModelScope.launch {
            _syncTransient.update { it.copy(isSyncBusy = true, statusMessage = null, isError = false) }
            syncManager.createFamily()
                .onSuccess { familyId ->
                    themePreferences.setFamilyId(familyId)
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = "Family created! Share code $familyId with your second phone.",
                            isError = false
                        )
                    }
                    _snackbarEvents.emit(SnackbarEvent("Family $familyId created"))
                }
                .onFailure { err ->
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = err.localizedMessage ?: "Failed to create family.",
                            isError = true
                        )
                    }
                }
        }
    }

    fun joinFamily(rawFamilyId: String) {
        viewModelScope.launch {
            _syncTransient.update { it.copy(isSyncBusy = true, statusMessage = null, isError = false) }
            syncManager.joinFamily(rawFamilyId)
                .onSuccess { familyId ->
                    themePreferences.setFamilyId(familyId)
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = "Joined family $familyId. Tap Sync Now to merge expenses.",
                            isError = false
                        )
                    }
                    _snackbarEvents.emit(SnackbarEvent("Joined family $familyId"))
                }
                .onFailure { err ->
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = err.localizedMessage ?: "Failed to join family.",
                            isError = true
                        )
                    }
                }
        }
    }

    fun syncNow() {
        val currentFamilyId = familySyncState.value.familyId
        if (currentFamilyId.isNullOrBlank()) {
            _syncTransient.update {
                it.copy(statusMessage = "Create or join a family first.", isError = true)
            }
            return
        }
        viewModelScope.launch {
            _syncTransient.update { it.copy(isSyncBusy = true, statusMessage = null, isError = false) }
            syncManager.syncNow(currentFamilyId)
                .onSuccess { summary ->
                    themePreferences.setLastSyncedAt(summary.syncedAt)
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = "Synced! Pushed ${summary.pushedCount}, pulled ${summary.pulledCount}.",
                            isError = false
                        )
                    }
                    _snackbarEvents.emit(
                        SnackbarEvent("Synced (${summary.pushedCount} up, ${summary.pulledCount} down)")
                    )
                }
                .onFailure { err ->
                    _syncTransient.update {
                        it.copy(
                            isSyncBusy = false,
                            statusMessage = err.localizedMessage ?: "Sync failed. Check connection & rules.",
                            isError = true
                        )
                    }
                }
        }
    }

    fun leaveFamily() {
        viewModelScope.launch {
            themePreferences.clearFamilySync()
            _syncTransient.update {
                it.copy(statusMessage = "Disconnected from family sync. Local data kept safe.", isError = false)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun shiftMonth(delta: Int) {
        _selectedYearMonth.update { DateUtils.shiftYearMonth(it, delta) }
        _expandedDates.value = null
    }

    fun jumpToCurrentMonth() {
        _selectedYearMonth.value = DateUtils.currentYearMonth()
        _expandedDates.value = null
    }

    fun toggleDarkLightMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
            themePreferences.setThemePreference(next)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            themePreferences.setThemePreference(preference)
        }
    }

    fun openAddExpenseSheet() {
        _editingExpense.value = null
        _showExpenseSheet.value = true
    }

    fun openEditExpenseSheet(expense: ExpenseEntity) {
        _editingExpense.value = expense
        _showExpenseSheet.value = true
    }

    fun dismissExpenseSheet() {
        _showExpenseSheet.value = false
        _editingExpense.value = null
    }

    fun openBudgetDialog() {
        _showBudgetDialog.value = true
    }

    fun dismissBudgetDialog() {
        _showBudgetDialog.value = false
    }

    fun openClearDialog() {
        _showClearDialog.value = true
    }

    fun dismissClearDialog() {
        _showClearDialog.value = false
    }

    fun toggleDateExpanded(dateIso: String, currentGroups: List<DayGroup>) {
        val current = _expandedDates.value ?: defaultExpandedDates(currentGroups)
        _expandedDates.value = if (current.contains(dateIso)) {
            current - dateIso
        } else {
            current + dateIso
        }
    }

    fun expandAllDates(groups: List<DayGroup>) {
        _expandedDates.value = groups.map { it.dateIso }.toSet()
    }

    fun collapseAllDates() {
        _expandedDates.value = emptySet()
    }

    private fun defaultExpandedDates(groups: List<DayGroup>): Set<String> {
        return groups.take(2).map { it.dateIso }.toSet()
    }

    // Filters
    fun updateSearchQuery(query: String) {
        _timelineFilters.update { it.copy(searchQuery = query) }
    }

    fun toggleCategoryFilter(categoryId: String?) {
        _timelineFilters.update { current ->
            val next = if (categoryId == null || current.selectedCategoryId == categoryId) null else categoryId
            current.copy(selectedCategoryId = next)
        }
    }

    fun togglePaymentFilter(mode: PaymentMode?) {
        _timelineFilters.update { current ->
            val next = if (mode == null || current.selectedPaymentMode == mode) null else mode
            current.copy(selectedPaymentMode = next)
        }
    }

    fun setDateRangeFilter(range: DateRangeFilter) {
        _timelineFilters.update { it.copy(dateRange = range) }
    }

    fun clearAllFilters() {
        _timelineFilters.value = TimelineFilters()
    }

    // CRUD
    fun saveExpense(
        amount: Double,
        categoryId: String,
        paymentMode: PaymentMode,
        dateIso: String,
        note: String,
        editing: ExpenseEntity?
    ) {
        if (amount <= 0.0 || amount.isNaN()) return
        viewModelScope.launch {
            if (editing != null) {
                repository.updateExpense(
                    editing.copy(
                        amount = amount,
                        categoryId = categoryId,
                        paymentMode = paymentMode.id,
                        dateIso = dateIso,
                        note = note.trim()
                    )
                )
                _snackbarEvents.emit(SnackbarEvent("Updated ${InrFormatter.format(amount)}"))
            } else {
                repository.addExpense(
                    amount = amount,
                    categoryId = categoryId,
                    paymentMode = paymentMode,
                    dateIso = dateIso,
                    note = note.trim()
                )
                // If user added an expense in a different month than currently selected, jump smoothly
                val expenseYm = DateUtils.yearMonthOf(dateIso)
                if (expenseYm != _selectedYearMonth.value) {
                    _selectedYearMonth.value = expenseYm
                }
                _snackbarEvents.emit(SnackbarEvent("Added ${InrFormatter.format(amount)}"))
            }
            dismissExpenseSheet()
        }
    }

    fun quickAddTemplate(template: FrequentExpenseTemplate) {
        viewModelScope.launch {
            repository.addExpense(
                amount = template.amount,
                categoryId = template.categoryId,
                paymentMode = template.paymentMode,
                dateIso = DateUtils.todayIso(),
                note = template.title
            )
            _selectedYearMonth.value = DateUtils.currentYearMonth()
            _snackbarEvents.emit(SnackbarEvent("Quick added ${InrFormatter.format(template.amount)}"))
        }
    }

    fun duplicateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.duplicateExpense(expense)
            _snackbarEvents.emit(SnackbarEvent("Duplicated ${InrFormatter.format(expense.amount)} to Today"))
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense.id)
            _snackbarEvents.emit(
                SnackbarEvent(
                    message = "Deleted ${InrFormatter.format(expense.amount)}",
                    undoExpense = expense
                )
            )
        }
    }

    fun undoDelete(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.restoreSingleExpense(expense)
            _snackbarEvents.emit(SnackbarEvent("Restored ${InrFormatter.format(expense.amount)}"))
        }
    }

    fun addCustomCategory(
        name: String,
        iconKey: String,
        colorHex: Long,
        onCreated: (CategoryEntity) -> Unit
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val created = repository.addCustomCategory(trimmed, iconKey, colorHex)
            onCreated(created)
            _snackbarEvents.emit(SnackbarEvent("Created category \"${created.name}\""))
        }
    }

    fun saveMonthlyBudget(amount: Double) {
        if (amount < 0.0 || amount.isNaN()) return
        viewModelScope.launch {
            repository.setMonthlyBudget(_selectedYearMonth.value, amount)
            themePreferences.setDefaultBudget(amount)
            _showBudgetDialog.value = false
            _snackbarEvents.emit(SnackbarEvent("Budget set to ${InrFormatter.format(amount)}"))
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleData()
            _selectedYearMonth.value = DateUtils.currentYearMonth()
            _expandedDates.value = null
            _snackbarEvents.emit(SnackbarEvent("Sample hisab data loaded"))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _showClearDialog.value = false
            _expandedDates.value = null
            _snackbarEvents.emit(SnackbarEvent("All expenses cleared"))
        }
    }

    suspend fun generateCsvExport(): String = repository.exportCsv()

    suspend fun generateJsonBackup(): String = repository.exportJsonBackup()

    fun restoreFromJson(jsonText: String) {
        viewModelScope.launch {
            val result = repository.restoreJsonBackup(jsonText)
            result.onSuccess { info ->
                _expandedDates.value = null
                _snackbarEvents.emit(
                    SnackbarEvent("Restored ${info.expensesRestored} expenses & ${info.budgetsRestored} budgets")
                )
            }.onFailure { err ->
                _snackbarEvents.emit(
                    SnackbarEvent("Restore failed: ${err.message ?: "Invalid JSON file"}")
                )
            }
        }
    }

    fun notifyExportSuccess(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(SnackbarEvent(message))
        }
    }

    private fun computeUiState(
        core: CoreDataBundle,
        selectedYm: String,
        filters: TimelineFilters
    ): HisabUiState {
        val categoryMap = core.categories.associateBy { it.id }
        val prevYm = DateUtils.shiftYearMonth(selectedYm, -1)
        val todayIso = DateUtils.todayIso()

        val monthExpenses = core.expenses.filter { DateUtils.yearMonthOf(it.dateIso) == selectedYm }
        val prevMonthTotal = core.expenses
            .filter { DateUtils.yearMonthOf(it.dateIso) == prevYm }
            .sumOf { it.amount }

        val monthTotal = monthExpenses.sumOf { it.amount }
        val monthBudget = core.budgets.firstOrNull { it.yearMonth == selectedYm }?.amount ?: core.defaultBudget
        val budgetRemaining = monthBudget - monthTotal
        val budgetProgress = if (monthBudget > 0.0) (monthTotal / monthBudget).toFloat() else 0f

        val todayExpenses = core.expenses.filter { it.dateIso == todayIso }
        val todayTotal = todayExpenses.sumOf { it.amount }
        val todayCount = todayExpenses.size

        val elapsedDays = DateUtils.elapsedDaysInMonth(selectedYm)
        val dailyAverage = if (monthTotal > 0.0) monthTotal / elapsedDays else 0.0

        // Category breakdown
        val catBreakdown = monthExpenses
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val cat = categoryMap[catId] ?: CategoryEntity(catId, "Misc", "misc", 0xFF64748BL, false, 99)
                val sum = list.sumOf { it.amount }
                val pct = if (monthTotal > 0.0) (sum / monthTotal * 100.0).toFloat() else 0f
                CategorySlice(cat, sum, list.size, pct)
            }
            .sortedByDescending { it.total }

        // Payment mode breakdown (always show all 4 modes cleanly sorted by share)
        val modeTotals = monthExpenses.groupBy { PaymentMode.fromId(it.paymentMode) }
        val paymentBreakdown = PaymentMode.entries.map { mode ->
            val list = modeTotals[mode].orEmpty()
            val sum = list.sumOf { it.amount }
            val pct = if (monthTotal > 0.0) (sum / monthTotal * 100.0).toFloat() else 0f
            PaymentSplit(mode, sum, list.size, pct)
        }.sortedByDescending { it.total }

        // Daily trend across selected month
        val daysCount = DateUtils.daysInMonth(selectedYm)
        val byDate = monthExpenses.groupBy { it.dateIso }
        val dailyTrend = (1..daysCount).map { day ->
            val iso = DateUtils.dateIsoForMonthDay(selectedYm, day)
            val list = byDate[iso].orEmpty()
            DailyBarPoint(day = day, dateIso = iso, total = list.sumOf { it.amount }, count = list.size)
        }

        // Smart Frequent / Repeat Last templates
        val frequentTemplates = core.expenses
            .filter { it.note.isNotBlank() || it.amount > 0 }
            .groupBy { Triple(it.categoryId, it.note.trim().lowercase(), it.amount.toLong()) }
            .values
            .map { group ->
                val latest = group.maxByOrNull { it.createdAt } ?: group.first()
                val title = latest.note.ifBlank { categoryMap[latest.categoryId]?.name ?: "Expense" }
                FrequentExpenseTemplate(
                    title = title,
                    amount = latest.amount,
                    categoryId = latest.categoryId,
                    paymentMode = PaymentMode.fromId(latest.paymentMode),
                    usageCount = group.size
                )
            }
            .sortedWith(compareByDescending<FrequentExpenseTemplate> { it.usageCount }.thenBy { it.amount })
            .take(6)

        // Filtered Timeline Groups
        val query = filters.searchQuery.trim().lowercase()
        val last7Start = DateUtils.daysAgoIso(6)
        val last30Start = DateUtils.daysAgoIso(29)

        val filteredList = core.expenses.filter { e ->
            val inRange = when (filters.dateRange) {
                DateRangeFilter.THIS_MONTH -> DateUtils.yearMonthOf(e.dateIso) == selectedYm
                DateRangeFilter.LAST_7_DAYS -> e.dateIso >= last7Start
                DateRangeFilter.LAST_30_DAYS -> e.dateIso >= last30Start
                DateRangeFilter.ALL_TIME -> true
            }
            val matchesCat = filters.selectedCategoryId == null || e.categoryId == filters.selectedCategoryId
            val matchesMode = filters.selectedPaymentMode == null || e.paymentMode == filters.selectedPaymentMode.id
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                val catName = categoryMap[e.categoryId]?.name?.lowercase().orEmpty()
                val modeName = PaymentMode.fromId(e.paymentMode).label.lowercase()
                e.note.lowercase().contains(query) ||
                    catName.contains(query) ||
                    modeName.contains(query) ||
                    e.amount.toLong().toString().contains(query)
            }
            inRange && matchesCat && matchesMode && matchesQuery
        }

        val timelineGroups = filteredList
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
            .map { (dateIso, list) ->
                DayGroup(
                    dateIso = dateIso,
                    label = DateUtils.formatDateGroupLabel(dateIso),
                    total = list.sumOf { it.amount },
                    expenses = list.sortedWith(compareByDescending<ExpenseEntity> { it.createdAt }.thenByDescending { it.id })
                )
            }

        return HisabUiState(
            selectedYearMonth = selectedYm,
            themePreference = core.themePref,
            categories = core.categories,
            categoryMap = categoryMap,
            allExpenses = core.expenses,
            monthExpenses = monthExpenses,
            monthTotal = monthTotal,
            previousMonthTotal = prevMonthTotal,
            monthBudget = monthBudget,
            budgetRemaining = budgetRemaining,
            budgetProgress = budgetProgress,
            todayTotal = todayTotal,
            todayCount = todayCount,
            dailyAverage = dailyAverage,
            categoryBreakdown = catBreakdown,
            paymentBreakdown = paymentBreakdown,
            dailyTrend = dailyTrend,
            frequentTemplates = frequentTemplates,
            timelineFilters = filters,
            timelineGroups = timelineGroups,
            timelineFilteredTotal = filteredList.sumOf { it.amount },
            timelineFilteredCount = filteredList.size,
            hasAnyExpenses = core.expenses.isNotEmpty(),
            isLoading = false
        )
    }

    class Factory(
        private val repository: HisabRepository,
        private val themePreferences: ThemePreferences,
        private val authManager: AuthManager,
        private val syncManager: SyncManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HisabViewModel(repository, themePreferences, authManager, syncManager) as T
        }
    }
}
