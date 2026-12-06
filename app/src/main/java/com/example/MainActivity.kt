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
import androidx.compose.material.icons.rounded.People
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
import com.example.data.local.AccountEntity
import com.example.data.local.BravoDatabase
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.TransactionRepository
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.AccountStatementScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.state.AccountSummary
import com.example.ui.state.AppTab
import com.example.ui.state.UiEvent
import com.example.ui.theme.BravoExpensesTheme
import com.example.ui.viewmodel.BravoViewModel
import com.example.ui.viewmodel.BravoViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: BravoViewModel by viewModels {
        val database = BravoDatabase.getInstance(applicationContext)
        val repository = TransactionRepository(
            transactionDao = database.transactionDao(),
            accountDao = database.accountDao()
        )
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
    var defaultEditorAccountId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var isAccountEditorOpen by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var pendingDeleteAccount by remember { mutableStateOf<AccountSummary?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val isInsideStatement = currentTab == AppTab.ACCOUNTS && uiState.selectedAccountSummary != null
    if (currentTab != AppTab.DASHBOARD && !isEditorOpen && !isAccountEditorOpen && !isInsideStatement) {
        BackHandler {
            currentTab = AppTab.DASHBOARD
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(AppTab.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Home, "nav_dashboard"),
            NavDestination(AppTab.ACCOUNTS, R.string.nav_accounts, Icons.Rounded.People, "nav_accounts"),
            NavDestination(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.History, "nav_history"),
            NavDestination(AppTab.REPORTS, R.string.nav_reports, Icons.Rounded.Assessment, "nav_reports")
        )
    }

    val openNewTransaction: (TransactionType, Long?) -> Unit = { type, accountId ->
        editingTransaction = null
        defaultEditorType = type
        defaultEditorAccountId = accountId
        isEditorOpen = true
    }

    val openEditTransaction: (TransactionEntity) -> Unit = { tx ->
        editingTransaction = tx
        defaultEditorType = tx.type
        defaultEditorAccountId = tx.accountId
        isEditorOpen = true
    }

    val openNewAccount: () -> Unit = {
        editingAccount = null
        isAccountEditorOpen = true
    }

    val openEditAccount: (AccountEntity) -> Unit = { account ->
        editingAccount = account
        isAccountEditorOpen = true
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
                when (currentTab) {
                    AppTab.DASHBOARD, AppTab.HISTORY -> {
                        FloatingActionButton(
                            onClick = { openNewTransaction(TransactionType.DEBIT, null) },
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

                    AppTab.ACCOUNTS -> {
                        val activeAccount = uiState.selectedAccountSummary
                        FloatingActionButton(
                            onClick = {
                                if (activeAccount != null) {
                                    openNewTransaction(TransactionType.DEBIT, activeAccount.account.id)
                                } else {
                                    openNewAccount()
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag(
                                if (activeAccount != null) "fab_add_account_movement" else "fab_add_account"
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(
                                    if (activeAccount != null) R.string.action_add else R.string.accounts_add_button
                                )
                            )
                        }
                    }

                    AppTab.REPORTS -> Unit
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
                                onAddTransaction = { type -> openNewTransaction(type, null) },
                                onEditTransaction = openEditTransaction,
                                onDeleteTransaction = { tx -> pendingDeleteTransaction = tx },
                                onViewAllHistory = { sectionFilter ->
                                    viewModel.resetHistoryFilters()
                                    if (sectionFilter != null) {
                                        viewModel.updateTypeFilter(sectionFilter)
                                    }
                                    currentTab = AppTab.HISTORY
                                },
                                onOpenAccountsTab = {
                                    viewModel.openAccountStatement(null)
                                    currentTab = AppTab.ACCOUNTS
                                },
                                onOpenAccountStatement = { accountId ->
                                    viewModel.openAccountStatement(accountId)
                                    currentTab = AppTab.ACCOUNTS
                                }
                            )

                            AppTab.ACCOUNTS -> {
                                val selectedSummary = uiState.selectedAccountSummary
                                if (selectedSummary != null) {
                                    AccountStatementScreen(
                                        accountSummary = selectedSummary,
                                        statementRows = uiState.selectedAccountStatement,
                                        isExporting = uiState.isExporting,
                                        onBack = { viewModel.openAccountStatement(null) },
                                        onEditAccount = openEditAccount,
                                        onDeleteAccount = { summary -> pendingDeleteAccount = summary },
                                        onAddTransactionForAccount = { type ->
                                            openNewTransaction(type, selectedSummary.account.id)
                                        },
                                        onEditTransaction = openEditTransaction,
                                        onDeleteTransaction = { tx -> pendingDeleteTransaction = tx },
                                        onExportStatement = { format ->
                                            viewModel.exportAndShareAccountStatement(
                                                context,
                                                selectedSummary.account.id,
                                                format
                                            )
                                        }
                                    )
                                } else {
                                    AccountsScreen(
                                        state = uiState,
                                        onSearchQueryChange = viewModel::updateAccountsSearchQuery,
                                        onOpenAccountStatement = viewModel::openAccountStatement,
                                        onAddAccount = openNewAccount,
                                        onEditAccount = openEditAccount,
                                        onDeleteAccount = { summary -> pendingDeleteAccount = summary }
                                    )
                                }
                            }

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
                                onAccountFilterChange = viewModel::setReportAccountFilter,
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
            accounts = uiState.allAccounts,
            initialAccountId = defaultEditorAccountId,
            onSave = { existingId, existingCreatedAt, type, dateMillis, amount, description, category, partyName, notes, accountId ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    existingCreatedAt = existingCreatedAt,
                    type = type,
                    dateMillis = dateMillis,
                    amount = amount,
                    description = description,
                    category = category,
                    partyName = partyName,
                    notes = notes,
                    accountId = accountId
                )
                isEditorOpen = false
                editingTransaction = null
                defaultEditorAccountId = null
            },
            onDeleteRequest = { tx ->
                pendingDeleteTransaction = tx
            },
            onDismiss = {
                isEditorOpen = false
                editingTransaction = null
                defaultEditorAccountId = null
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

    if (isAccountEditorOpen) {
        AccountEditorDialog(
            editingAccount = editingAccount,
            onSave = { existingId, existingCreatedAt, name, notes ->
                viewModel.saveAccount(
                    existingId = existingId,
                    existingCreatedAt = existingCreatedAt,
                    name = name,
                    notes = notes
                )
                isAccountEditorOpen = false
                editingAccount = null
            },
            onDismiss = {
                isAccountEditorOpen = false
                editingAccount = null
            }
        )
    }

    pendingDeleteAccount?.let { targetAccount ->
        DeleteAccountDialog(
            accountSummary = targetAccount,
            onConfirm = { deleteLinked ->
                viewModel.deleteAccount(targetAccount.account, deleteLinked)
                pendingDeleteAccount = null
            },
            onDismiss = { pendingDeleteAccount = null }
        )
    }
}
