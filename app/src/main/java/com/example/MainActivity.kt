package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BravoDatabase
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.TransactionRepository
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.state.AppTab
import com.example.ui.state.UiEvent
import com.example.ui.theme.BravoExpensesTheme
import com.example.ui.viewmodel.BravoViewModel
import com.example.ui.viewmodel.BravoViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: BravoViewModel by viewModels {
        val database = BravoDatabase.getInstance(applicationContext)
        val repository = TransactionRepository(database.transactionDao())
        BravoViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BravoExpensesTheme {
                BravoExpensesApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BravoExpensesApp(viewModel: BravoViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var defaultEditorType by remember { mutableStateOf(TransactionType.DEBIT) }
    var pendingDeleteTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (currentTab != AppTab.DASHBOARD && !isEditorOpen) {
        BackHandler {
            currentTab = AppTab.DASHBOARD
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(AppTab.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Home, "nav_dashboard"),
            NavDestination(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.History, "nav_history"),
            NavDestination(AppTab.REPORTS, R.string.nav_reports, Icons.Rounded.Assessment, "nav_reports")
        )
    }

    val openNewTransaction: (TransactionType) -> Unit = { type ->
        editingTransaction = null
        defaultEditorType = type
        isEditorOpen = true
    }

    val openEditTransaction: (TransactionEntity) -> Unit = { tx ->
        editingTransaction = tx
        defaultEditorType = tx.type
        isEditorOpen = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentTab == dest.tab,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab != AppTab.REPORTS) {
                    FloatingActionButton(
                        onClick = { openNewTransaction(TransactionType.DEBIT) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add)
                        )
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
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentTab == dest.tab,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                    ) {
                        when (currentTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                state = uiState,
                                onAddTransaction = openNewTransaction,
                                onEditTransaction = openEditTransaction,
                                onDeleteTransaction = { tx -> pendingDeleteTransaction = tx },
                                onViewAllHistory = { sectionFilter ->
                                    viewModel.resetHistoryFilters()
                                    if (sectionFilter != null) {
                                        viewModel.updateTypeFilter(sectionFilter)
                                    }
                                    currentTab = AppTab.HISTORY
                                }
                            )

                            AppTab.HISTORY -> HistoryScreen(
                                state = uiState,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onTypeFilterChange = viewModel::updateTypeFilter,
                                onCategoryFilterChange = viewModel::updateCategoryFilter,
                                onDatePresetChange = viewModel::updateDatePreset,
                                onCustomDateRangeChange = viewModel::updateCustomDateRange,
                                onResetFilters = viewModel::resetHistoryFilters,
                                onEditTransaction = openEditTransaction,
                                onDeleteTransaction = { tx -> pendingDeleteTransaction = tx },
                                onExportHistory = { format ->
                                    viewModel.exportAndShareHistory(context, format)
                                }
                            )

                            AppTab.REPORTS -> ReportsScreen(
                                state = uiState,
                                onPeriodTypeChange = viewModel::setReportPeriodType,
                                onShiftPeriod = viewModel::shiftReportPeriod,
                                onSelectDay = viewModel::setReportDay,
                                onSelectMonthYear = viewModel::setReportMonthYear,
                                onExportReport = { format ->
                                    viewModel.exportAndShareCurrentReport(context, format)
                                },
                                onEditTransaction = openEditTransaction,
                                onDeleteTransaction = { tx -> pendingDeleteTransaction = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isEditorOpen) {
        TransactionEditorSheet(
            editingTransaction = editingTransaction,
            initialType = defaultEditorType,
            onSave = { existingId, existingCreatedAt, type, dateMillis, amount, description, category, partyName, notes ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    existingCreatedAt = existingCreatedAt,
                    type = type,
                    dateMillis = dateMillis,
                    amount = amount,
                    description = description,
                    category = category,
                    partyName = partyName,
                    notes = notes
                )
                isEditorOpen = false
                editingTransaction = null
            },
            onDeleteRequest = { tx ->
                pendingDeleteTransaction = tx
            },
            onDismiss = {
                isEditorOpen = false
                editingTransaction = null
            }
        )
    }

    pendingDeleteTransaction?.let { targetTx ->
        DeleteConfirmDialog(
            transaction = targetTx,
            onConfirm = {
                viewModel.deleteTransaction(targetTx)
                pendingDeleteTransaction = null
                if (editingTransaction?.id == targetTx.id) {
                    isEditorOpen = false
                    editingTransaction = null
                }
            },
            onDismiss = { pendingDeleteTransaction = null }
        )
    }
}
