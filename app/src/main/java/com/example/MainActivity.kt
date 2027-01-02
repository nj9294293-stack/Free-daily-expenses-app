package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.HisabDatabase
import com.example.data.model.ThemePreference
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.HisabRepository
import com.example.data.sync.AuthManager
import com.example.data.sync.SyncManager
import com.example.ui.components.AddExpenseBottomSheet
import com.example.ui.components.BudgetEditorDialog
import com.example.ui.components.MonthSelectorHeader
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupSettingsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.theme.HisabTheme
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.HisabViewModel
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = HisabDatabase.getInstance(applicationContext)
        val repository = HisabRepository(db.hisabDao())
        val themePreferences = ThemePreferences(applicationContext)
        val authManager = AuthManager(applicationContext)
        val syncManager = SyncManager(db.hisabDao())
        val factory = HisabViewModel.Factory(repository, themePreferences, authManager, syncManager)

        setContent {
            val viewModel: HisabViewModel = viewModel(factory = factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> systemDark
            }

            HisabTheme(darkTheme = isDark) {
                HisabAppRoot(
                    viewModel = viewModel,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun HisabAppRoot(
    viewModel: HisabViewModel,
    isDark: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncState by viewModel.familySyncState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showExpenseSheet by viewModel.showExpenseSheet.collectAsStateWithLifecycle()
    val editingExpense by viewModel.editingExpense.collectAsStateWithLifecycle()
    val showBudgetDialog by viewModel.showBudgetDialog.collectAsStateWithLifecycle()
    val showClearDialog by viewModel.showClearDialog.collectAsStateWithLifecycle()
    val expandedDates by viewModel.expandedDates.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val extras = HisabThemeExtras.colors

    // Back handler returns to Dashboard from secondary tabs
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    // Listen for transient toast / undo events
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoExpense != null) "Undo" else null,
                duration = if (event.undoExpense != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoExpense != null) {
                viewModel.undoDelete(event.undoExpense)
            }
        }
    }

    // Zero-permission SAF launchers for CSV Export, JSON Backup Export & JSON Restore
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val csv = viewModel.generateCsvExport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.notifyExportSuccess("CSV exported successfully")
                }.onFailure {
                    viewModel.notifyExportSuccess("CSV export failed")
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val json = viewModel.generateJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.notifyExportSuccess("JSON backup saved safely")
                }.onFailure {
                    viewModel.notifyExportSuccess("JSON backup failed")
                }
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val jsonText = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Could not read file")
                    }
                }
                jsonText.onSuccess { text ->
                    viewModel.restoreFromJson(text)
                }.onFailure {
                    viewModel.notifyExportSuccess("Unable to open backup file")
                }
            }
        }
    }

    val screenTitle = when (currentTab) {
        AppTab.DASHBOARD -> "Hisab"
        AppTab.TIMELINE -> "Timeline"
        AppTab.ANALYTICS -> "Analytics"
        AppTab.BACKUP -> "Backup"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab != AppTab.BACKUP) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.openAddExpenseSheet()
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_expense)
                            )
                        },
                        text = {
                            Text(
                                text = "Add Expense",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier.testTag("fab_add_expense")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extras.cardBorder),
                        tonalElevation = if (extras.isDark) 0.dp else 2.dp
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectTab(tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = extras.mutedText,
                                        unselectedTextColor = extras.mutedText
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MonthSelectorHeader(
                        title = screenTitle,
                        yearMonth = state.selectedYearMonth,
                        isDark = isDark,
                        onPrevMonth = { viewModel.shiftMonth(-1) },
                        onNextMonth = { viewModel.shiftMonth(1) },
                        onJumpCurrent = { viewModel.jumpToCurrentMonth() },
                        onToggleTheme = { viewModel.toggleDarkLightMode(isDark) },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Crossfade(
                            targetState = currentTab,
                            label = "tab_crossfade",
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) { tab ->
                            when (tab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onEditBudget = { viewModel.openBudgetDialog() },
                                    onAddExpense = { viewModel.openAddExpenseSheet() },
                                    onLoadSample = { viewModel.loadSampleData() },
                                    onQuickAddTemplate = { viewModel.quickAddTemplate(it) },
                                    onEditExpense = { viewModel.openEditExpenseSheet(it) },
                                    onDuplicateExpense = { viewModel.duplicateExpense(it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onNavigateToTimeline = { viewModel.selectTab(AppTab.TIMELINE) },
                                    onNavigateToAnalytics = { viewModel.selectTab(AppTab.ANALYTICS) }
                                )

                                AppTab.TIMELINE -> TimelineScreen(
                                    state = state,
                                    expandedDates = expandedDates,
                                    onSearchChange = { viewModel.updateSearchQuery(it) },
                                    onSelectCategoryFilter = { viewModel.toggleCategoryFilter(it) },
                                    onSelectPaymentFilter = { viewModel.togglePaymentFilter(it) },
                                    onSelectDateRange = { viewModel.setDateRangeFilter(it) },
                                    onClearFilters = { viewModel.clearAllFilters() },
                                    onToggleDateExpanded = { iso, groups -> viewModel.toggleDateExpanded(iso, groups) },
                                    onExpandAll = { viewModel.expandAllDates(it) },
                                    onCollapseAll = { viewModel.collapseAllDates() },
                                    onEditExpense = { viewModel.openEditExpenseSheet(it) },
                                    onDuplicateExpense = { viewModel.duplicateExpense(it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onAddExpense = { viewModel.openAddExpenseSheet() },
                                    onLoadSample = { viewModel.loadSampleData() }
                                )

                                AppTab.ANALYTICS -> AnalyticsScreen(
                                    state = state,
                                    onAddExpense = { viewModel.openAddExpenseSheet() },
                                    onLoadSample = { viewModel.loadSampleData() },
                                    onFilterByCategory = { catId ->
                                        viewModel.clearAllFilters()
                                        viewModel.toggleCategoryFilter(catId)
                                        viewModel.selectTab(AppTab.TIMELINE)
                                    }
                                )

                                AppTab.BACKUP -> BackupSettingsScreen(
                                    state = state,
                                    syncState = syncState,
                                    onSignInGoogle = { viewModel.signInWithGoogle(context) },
                                    onSignOutGoogle = { viewModel.signOutGoogle() },
                                    onCreateFamily = { viewModel.createFamily() },
                                    onJoinFamily = { viewModel.joinFamily(it) },
                                    onSyncNow = { viewModel.syncNow() },
                                    onLeaveFamily = { viewModel.leaveFamily() },
                                    onFamilyCodeCopied = { viewModel.notifyExportSuccess("Family ID copied") },
                                    onSelectTheme = { viewModel.setThemePreference(it) },
                                    onEditBudget = { viewModel.openBudgetDialog() },
                                    onExportCsv = {
                                        exportCsvLauncher.launch("Hisab_Expenses_${DateUtils.fileTimestamp()}.csv")
                                    },
                                    onExportJson = {
                                        exportJsonLauncher.launch("Hisab_Backup_${DateUtils.fileTimestamp()}.json")
                                    },
                                    onRestoreJson = {
                                        restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onLoadSample = { viewModel.loadSampleData() },
                                    onClearAll = { viewModel.openClearDialog() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseSheet) {
        AddExpenseBottomSheet(
            categories = state.categories,
            frequentTemplates = state.frequentTemplates,
            editingExpense = editingExpense,
            onDismiss = { viewModel.dismissExpenseSheet() },
            onSave = { amount, categoryId, mode, dateIso, note ->
                viewModel.saveExpense(amount, categoryId, mode, dateIso, note, editingExpense)
            },
            onCreateCategory = { name, iconKey, colorHex, onCreated ->
                viewModel.addCustomCategory(name, iconKey, colorHex, onCreated)
            }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            yearMonth = state.selectedYearMonth,
            currentBudget = state.monthBudget,
            onDismiss = { viewModel.dismissBudgetDialog() },
            onSave = { viewModel.saveMonthlyBudget(it) }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissClearDialog() },
            title = { Text(stringResource(R.string.clear_dialog_title)) },
            text = { Text(stringResource(R.string.clear_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.clearAllData() },
                    colors = ButtonDefaults.textButtonColors(contentColor = extras.danger),
                    modifier = Modifier.testTag("confirm_clear_all_button")
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissClearDialog() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppTab.TIMELINE -> if (selected) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
    AppTab.ANALYTICS -> if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics
    AppTab.BACKUP -> if (selected) Icons.Rounded.CloudUpload else Icons.Outlined.CloudUpload
}
