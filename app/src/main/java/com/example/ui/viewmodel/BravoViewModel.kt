package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.TransactionRepository
import com.example.ui.state.AccountBreakdownItem
import com.example.ui.state.AccountStatementRow
import com.example.ui.state.AccountSummary
import com.example.ui.state.BravoUiState
import com.example.ui.state.CategoryBreakdownItem
import com.example.ui.state.DateFilterPreset
import com.example.ui.state.ExportFormat
import com.example.ui.state.HistoryFilter
import com.example.ui.state.ReportPeriodType
import com.example.ui.state.ReportSelection
import com.example.ui.state.SummaryTotals
import com.example.ui.state.UiEvent
import com.example.util.DateUtils
import com.example.util.ExportReportPayload
import com.example.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BravoViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val historyFilterFlow = MutableStateFlow(HistoryFilter())
    private val reportSelectionFlow = MutableStateFlow(ReportSelection())
    private val accountsQueryFlow = MutableStateFlow("")
    private val selectedAccountIdFlow = MutableStateFlow<Long?>(null)
    private val isExportingFlow = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    private val dataFlow = combine(
        repository.allTransactions,
        repository.allAccounts
    ) { transactions, accounts ->
        transactions to accounts
    }

    private val accountControlsFlow = combine(
        accountsQueryFlow,
        selectedAccountIdFlow
    ) { query, selectedId ->
        query to selectedId
    }

    val uiState: StateFlow<BravoUiState> = combine(
        dataFlow,
        historyFilterFlow,
        reportSelectionFlow,
        accountControlsFlow,
        isExportingFlow
    ) { (transactions, accounts), filter, reportSelection, (accountsQuery, selectedAccountId), isExporting ->
        val dashboardSummary = computeSummary(transactions)

        val accountSummaries = buildAccountSummaries(accounts, transactions)
        val trimmedAccountsQuery = accountsQuery.trim().lowercase()
        val filteredAccountSummaries = if (trimmedAccountsQuery.isEmpty()) {
            accountSummaries
        } else {
            accountSummaries.filter { summary ->
                summary.account.name.lowercase().contains(trimmedAccountsQuery) ||
                    summary.account.notes.lowercase().contains(trimmedAccountsQuery)
            }
        }
        val totalAccountsCredit = accountSummaries.sumOf { it.totalCredit }
        val totalAccountsDebit = accountSummaries.sumOf { it.totalDebit }
        val totalAccountsNetBalance = totalAccountsCredit - totalAccountsDebit

        val selectedAccountSummary = selectedAccountId?.let { id ->
            accountSummaries.firstOrNull { it.account.id == id }
        }
        val selectedAccountStatement = if (selectedAccountSummary != null) {
            buildAccountStatement(transactions, selectedAccountSummary.account.id)
        } else {
            emptyList()
        }

        val filtered = applyHistoryFilters(transactions, filter)
        val filteredSummary = computeSummary(filtered)
        val categories = transactions
            .map { it.category.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val periodTransactions = filterTransactionsByReportPeriod(transactions, reportSelection)
        val reportTransactions = if (reportSelection.accountFilterId != null) {
            periodTransactions.filter { it.accountId == reportSelection.accountFilterId }
        } else {
            periodTransactions
        }
        val reportSummary = computeSummary(reportTransactions)
        val creditBreakdown = buildCategoryBreakdown(
            reportTransactions,
            TransactionType.CREDIT,
            reportSummary.totalCredit
        )
        val debitBreakdown = buildCategoryBreakdown(
            reportTransactions,
            TransactionType.DEBIT,
            reportSummary.totalDebit
        )
        val reportAccountBreakdown = buildAccountBreakdown(periodTransactions, accounts)

        BravoUiState(
            isLoading = false,
            allTransactions = transactions,
            allAccounts = accounts,
            accountSummaries = accountSummaries,
            accountsSearchQuery = accountsQuery,
            filteredAccountSummaries = filteredAccountSummaries,
            totalAccountsCredit = totalAccountsCredit,
            totalAccountsDebit = totalAccountsDebit,
            totalAccountsNetBalance = totalAccountsNetBalance,
            selectedAccountId = selectedAccountSummary?.account?.id,
            selectedAccountSummary = selectedAccountSummary,
            selectedAccountStatement = selectedAccountStatement,
            dashboardSummary = dashboardSummary,
            recentTransactions = transactions.take(8),
            historyFilter = filter,
            filteredTransactions = filtered,
            filteredSummary = filteredSummary,
            availableCategories = categories,
            reportSelection = reportSelection,
            reportTransactions = reportTransactions,
            reportSummary = reportSummary,
            reportCreditBreakdown = creditBreakdown,
            reportDebitBreakdown = debitBreakdown,
            reportAccountBreakdown = reportAccountBreakdown,
            isExporting = isExporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BravoUiState()
    )

    fun saveTransaction(
        existingId: Long?,
        existingCreatedAt: Long?,
        type: TransactionType,
        dateMillis: Long,
        amount: Double,
        description: String,
        category: String,
        partyName: String,
        notes: String,
        accountId: Long? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val normalizedDate = DateUtils.normalizeToLocalMidnight(dateMillis)
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                type = type,
                dateMillis = normalizedDate,
                amount = amount,
                description = description.trim(),
                category = category.trim(),
                partyName = partyName.trim(),
                notes = notes.trim(),
                accountId = accountId,
                createdAt = existingCreatedAt ?: now,
                updatedAt = now
            )
            if (existingId != null && existingId > 0L) {
                repository.update(entity)
                _events.emit(UiEvent.ShowMessage("تم تحديث العملية بنجاح"))
            } else {
                repository.insert(entity)
                _events.emit(UiEvent.ShowMessage("تم حفظ العملية بنجاح"))
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.delete(transaction)
            _events.emit(UiEvent.ShowMessage("تم حذف العملية"))
        }
    }

    fun saveAccount(
        existingId: Long?,
        existingCreatedAt: Long?,
        name: String,
        notes: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanName = name.trim()
            val cleanNotes = notes.trim()
            val entity = AccountEntity(
                id = existingId ?: 0L,
                name = cleanName,
                notes = cleanNotes,
                createdAt = existingCreatedAt ?: now,
                updatedAt = now
            )
            if (existingId != null && existingId > 0L) {
                repository.updateAccountAndSync(entity)
                _events.emit(UiEvent.ShowMessage("تم تحديث الحساب بنجاح"))
            } else {
                repository.insertAccount(entity)
                _events.emit(UiEvent.ShowMessage("تم إنشاء الحساب بنجاح"))
            }
        }
    }

    fun deleteAccount(account: AccountEntity, deleteLinkedTransactions: Boolean) {
        viewModelScope.launch {
            if (selectedAccountIdFlow.value == account.id) {
                selectedAccountIdFlow.value = null
            }
            if (reportSelectionFlow.value.accountFilterId == account.id) {
                reportSelectionFlow.update { it.copy(accountFilterId = null) }
            }
            repository.deleteAccount(account, deleteLinkedTransactions)
            _events.emit(UiEvent.ShowMessage("تم حذف الحساب"))
        }
    }

    fun updateAccountsSearchQuery(query: String) {
        accountsQueryFlow.value = query
    }

    fun openAccountStatement(accountId: Long?) {
        selectedAccountIdFlow.value = accountId
    }

    fun updateSearchQuery(query: String) {
        historyFilterFlow.update { it.copy(searchQuery = query) }
    }

    fun updateTypeFilter(type: TransactionType?) {
        historyFilterFlow.update { it.copy(typeFilter = type) }
    }

    fun updateCategoryFilter(category: String?) {
        historyFilterFlow.update { it.copy(categoryFilter = category) }
    }

    fun updateDatePreset(preset: DateFilterPreset) {
        historyFilterFlow.update { current ->
            if (preset == DateFilterPreset.CUSTOM_RANGE) {
                val today = DateUtils.todayMillis()
                current.copy(
                    datePreset = preset,
                    customStartMillis = current.customStartMillis ?: today,
                    customEndMillis = current.customEndMillis ?: today
                )
            } else {
                current.copy(datePreset = preset)
            }
        }
    }

    fun updateCustomDateRange(startMillis: Long?, endMillis: Long?) {
        historyFilterFlow.update {
            it.copy(
                datePreset = DateFilterPreset.CUSTOM_RANGE,
                customStartMillis = startMillis?.let(DateUtils::normalizeToLocalMidnight),
                customEndMillis = endMillis?.let(DateUtils::normalizeToLocalMidnight)
            )
        }
    }

    fun resetHistoryFilters() {
        historyFilterFlow.value = HistoryFilter()
    }

    fun setReportPeriodType(type: ReportPeriodType) {
        reportSelectionFlow.update { it.copy(periodType = type) }
    }

    fun setReportDay(dayMillis: Long) {
        reportSelectionFlow.update {
            it.copy(selectedDayMillis = DateUtils.normalizeToLocalMidnight(dayMillis))
        }
    }

    fun shiftReportPeriod(delta: Int) {
        reportSelectionFlow.update { sel ->
            when (sel.periodType) {
                ReportPeriodType.DAILY -> sel.copy(
                    selectedDayMillis = DateUtils.addDays(sel.selectedDayMillis, delta)
                )
                ReportPeriodType.MONTHLY -> {
                    val (y, m) = DateUtils.addMonths(
                        sel.selectedYear,
                        sel.selectedMonthZeroBased,
                        delta
                    )
                    sel.copy(selectedYear = y, selectedMonthZeroBased = m)
                }
            }
        }
    }

    fun setReportMonthYear(year: Int, monthZeroBased: Int) {
        reportSelectionFlow.update {
            it.copy(selectedYear = year, selectedMonthZeroBased = monthZeroBased)
        }
    }

    fun setReportAccountFilter(accountId: Long?) {
        reportSelectionFlow.update { it.copy(accountFilterId = accountId) }
    }

    fun exportAndShareCurrentReport(context: Context, format: ExportFormat) {
        val state = uiState.value
        val sel = state.reportSelection
        val (title, basePeriodLabel, fileSuffix) = when (sel.periodType) {
            ReportPeriodType.DAILY -> Triple(
                "التقرير اليومي",
                DateUtils.formatDayHeaderArabic(sel.selectedDayMillis),
                "Daily_${DateUtils.formatDateForFileName(sel.selectedDayMillis)}"
            )
            ReportPeriodType.MONTHLY -> Triple(
                "التقرير الشهري",
                DateUtils.formatMonthYearArabic(sel.selectedYear, sel.selectedMonthZeroBased),
                "Monthly_${sel.selectedYear}_${sel.selectedMonthZeroBased + 1}"
            )
        }
        val filteredAccountName = sel.accountFilterId?.let { id ->
            state.allAccounts.firstOrNull { it.id == id }?.name
        }
        val periodLabel = if (filteredAccountName != null) {
            "$basePeriodLabel — حساب: $filteredAccountName"
        } else {
            basePeriodLabel
        }
        val payload = ExportReportPayload(
            title = title,
            periodLabel = periodLabel,
            totalCredit = state.reportSummary.totalCredit,
            totalDebit = state.reportSummary.totalDebit,
            netBalance = state.reportSummary.netBalance,
            transactions = state.reportTransactions,
            fileBaseName = "BravoExpenses_$fileSuffix"
        )
        runExportAndShare(context, payload, format)
    }

    fun exportAndShareAccountStatement(context: Context, accountId: Long, format: ExportFormat) {
        val state = uiState.value
        val summary = state.accountSummaries.firstOrNull { it.account.id == accountId } ?: return
        val accountTransactions = state.allTransactions.filter { it.accountId == accountId }
        val payload = ExportReportPayload(
            title = "كشف حساب: ${summary.account.name}",
            periodLabel = "جميع الحركات المسجلة",
            totalCredit = summary.totalCredit,
            totalDebit = summary.totalDebit,
            netBalance = summary.balance,
            transactions = accountTransactions,
            fileBaseName = "BravoExpenses_Account_${accountId}_${DateUtils.formatDateForFileName(System.currentTimeMillis())}"
        )
        runExportAndShare(context, payload, format)
    }

    fun exportAndShareHistory(context: Context, format: ExportFormat) {
        val state = uiState.value
        val periodLabel = if (state.historyFilter.hasActiveFilters) {
            "نتائج السجل المصفّاة"
        } else {
            "جميع العمليات المسجلة"
        }
        val payload = ExportReportPayload(
            title = "سجل العمليات",
            periodLabel = periodLabel,
            totalCredit = state.filteredSummary.totalCredit,
            totalDebit = state.filteredSummary.totalDebit,
            netBalance = state.filteredSummary.netBalance,
            transactions = state.filteredTransactions,
            fileBaseName = "BravoExpenses_Log_${DateUtils.formatDateForFileName(System.currentTimeMillis())}"
        )
        runExportAndShare(context, payload, format)
    }

    private fun runExportAndShare(
        context: Context,
        payload: ExportReportPayload,
        format: ExportFormat
    ) {
        if (isExportingFlow.value) return
        viewModelScope.launch {
            isExportingFlow.value = true
            try {
                val appContext = context.applicationContext
                val file = withContext(Dispatchers.IO) {
                    when (format) {
                        ExportFormat.PDF -> ReportExporter.exportPdf(appContext, payload)
                        ExportFormat.EXCEL -> ReportExporter.exportExcel(appContext, payload)
                    }
                }
                when (format) {
                    ExportFormat.PDF -> ReportExporter.sharePdf(context, file)
                    ExportFormat.EXCEL -> ReportExporter.shareExcel(context, file)
                }
            } catch (e: Exception) {
                _events.emit(
                    UiEvent.ShowMessage("تعذّر تصدير الملف: ${e.localizedMessage ?: "خطأ غير متوقع"}")
                )
            } finally {
                isExportingFlow.value = false
            }
        }
    }

    private fun buildAccountSummaries(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountSummary> {
        val grouped = transactions
            .filter { it.accountId != null }
            .groupBy { it.accountId }

        return accounts.map { account ->
            val linked = grouped[account.id].orEmpty()
            var credit = 0.0
            var debit = 0.0
            for (tx in linked) {
                if (tx.type == TransactionType.CREDIT) {
                    credit += tx.amount
                } else {
                    debit += tx.amount
                }
            }
            AccountSummary(
                account = account,
                totalCredit = credit,
                totalDebit = debit,
                transactionCount = linked.size
            )
        }
    }

    private fun buildAccountStatement(
        transactions: List<TransactionEntity>,
        accountId: Long
    ): List<AccountStatementRow> {
        val chronological = transactions
            .filter { it.accountId == accountId }
            .sortedWith(
                compareBy<TransactionEntity> { it.dateMillis }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )

        var runningBalance = 0.0
        val rows = chronological.map { tx ->
            runningBalance += if (tx.type == TransactionType.CREDIT) tx.amount else -tx.amount
            AccountStatementRow(
                transaction = tx,
                runningBalance = runningBalance
            )
        }
        return rows.asReversed()
    }

    private fun buildAccountBreakdown(
        periodTransactions: List<TransactionEntity>,
        accounts: List<AccountEntity>
    ): List<AccountBreakdownItem> {
        val accountNameMap = accounts.associateBy({ it.id }, { it.name })
        return periodTransactions
            .asSequence()
            .filter { it.accountId != null && accountNameMap.containsKey(it.accountId) }
            .groupBy { it.accountId!! }
            .map { (accId, items) ->
                var credit = 0.0
                var debit = 0.0
                for (tx in items) {
                    if (tx.type == TransactionType.CREDIT) credit += tx.amount else debit += tx.amount
                }
                AccountBreakdownItem(
                    accountId = accId,
                    accountName = accountNameMap[accId].orEmpty(),
                    totalCredit = credit,
                    totalDebit = debit,
                    count = items.size
                )
            }
            .sortedByDescending { kotlin.math.abs(it.netBalance) }
    }

    private fun computeSummary(list: List<TransactionEntity>): SummaryTotals {
        var totalCredit = 0.0
        var totalDebit = 0.0
        var creditCount = 0
        var debitCount = 0
        for (tx in list) {
            if (tx.type == TransactionType.CREDIT) {
                totalCredit += tx.amount
                creditCount++
            } else {
                totalDebit += tx.amount
                debitCount++
            }
        }
        return SummaryTotals(
            totalCredit = totalCredit,
            totalDebit = totalDebit,
            creditCount = creditCount,
            debitCount = debitCount
        )
    }

    private fun applyHistoryFilters(
        list: List<TransactionEntity>,
        filter: HistoryFilter
    ): List<TransactionEntity> {
        val query = filter.searchQuery.trim().lowercase()
        val (dateStart, dateEnd) = when (filter.datePreset) {
            DateFilterPreset.ALL -> null to null
            DateFilterPreset.TODAY -> {
                val today = DateUtils.todayMillis()
                today to DateUtils.dayEndMillis(today)
            }
            DateFilterPreset.THIS_MONTH -> {
                val (y, m) = DateUtils.currentYearMonth()
                DateUtils.monthRangeMillis(y, m)
            }
            DateFilterPreset.CUSTOM_RANGE -> {
                val s = filter.customStartMillis
                val e = filter.customEndMillis?.let(DateUtils::dayEndMillis)
                s to e
            }
        }

        return list.filter { tx ->
            val matchesType = filter.typeFilter == null || tx.type == filter.typeFilter
            val matchesCategory = filter.categoryFilter.isNullOrBlank() ||
                tx.category.equals(filter.categoryFilter, ignoreCase = true)
            val matchesDateStart = dateStart == null || tx.dateMillis >= dateStart
            val matchesDateEnd = dateEnd == null || tx.dateMillis <= dateEnd
            val matchesQuery = query.isEmpty() ||
                tx.description.lowercase().contains(query) ||
                tx.partyName.lowercase().contains(query) ||
                tx.category.lowercase().contains(query) ||
                tx.notes.lowercase().contains(query)

            matchesType && matchesCategory && matchesDateStart && matchesDateEnd && matchesQuery
        }
    }

    private fun filterTransactionsByReportPeriod(
        list: List<TransactionEntity>,
        selection: ReportSelection
    ): List<TransactionEntity> {
        return when (selection.periodType) {
            ReportPeriodType.DAILY -> {
                val dayStart = selection.selectedDayMillis
                val dayEnd = DateUtils.dayEndMillis(dayStart)
                list.filter { it.dateMillis in dayStart..dayEnd }
            }
            ReportPeriodType.MONTHLY -> {
                val (monthStart, monthEnd) = DateUtils.monthRangeMillis(
                    selection.selectedYear,
                    selection.selectedMonthZeroBased
                )
                list.filter { it.dateMillis in monthStart..monthEnd }
            }
        }
    }

    private fun buildCategoryBreakdown(
        list: List<TransactionEntity>,
        type: TransactionType,
        sectionTotal: Double
    ): List<CategoryBreakdownItem> {
        return list
            .asSequence()
            .filter { it.type == type }
            .groupBy { it.category.ifBlank { "بدون تصنيف" } }
            .map { (cat, items) ->
                val sum = items.sumOf { it.amount }
                val ratio = if (sectionTotal > 0.0) (sum / sectionTotal).toFloat().coerceIn(0f, 1f) else 0f
                CategoryBreakdownItem(
                    category = cat,
                    type = type,
                    totalAmount = sum,
                    count = items.size,
                    ratio = ratio
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    companion object {
        val creditCategorySuggestions = listOf(
            "مبيعات", "راتب", "تحصيل دين", "مستحق لنا", "أرباح", "إيرادات أخرى"
        )
        val debitCategorySuggestions = listOf(
            "مشتريات", "فواتير", "رواتب", "إيجار", "نقل ومواصلات", "سداد دين", "مستحق علينا", "مصروفات أخرى"
        )
    }
}

class BravoViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BravoViewModel::class.java)) {
            return BravoViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
