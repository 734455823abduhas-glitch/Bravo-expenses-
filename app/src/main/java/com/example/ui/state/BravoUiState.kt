package com.example.ui.state

import com.example.data.local.AccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.util.DateUtils

enum class AppTab {
    DASHBOARD,
    ACCOUNTS,
    HISTORY,
    REPORTS
}

enum class DateFilterPreset {
    ALL,
    TODAY,
    THIS_MONTH,
    CUSTOM_RANGE
}

enum class ReportPeriodType {
    DAILY,
    MONTHLY
}

enum class ExportFormat {
    PDF,
    EXCEL
}

data class HistoryFilter(
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilter: String? = null,
    val datePreset: DateFilterPreset = DateFilterPreset.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            typeFilter != null ||
            !categoryFilter.isNullOrBlank() ||
            datePreset != DateFilterPreset.ALL
}

data class ReportSelection(
    val periodType: ReportPeriodType = ReportPeriodType.DAILY,
    val selectedDayMillis: Long = DateUtils.todayMillis(),
    val selectedYear: Int = DateUtils.currentYearMonth().first,
    val selectedMonthZeroBased: Int = DateUtils.currentYearMonth().second,
    val accountFilterId: Long? = null
)

data class CategoryBreakdownItem(
    val category: String,
    val type: TransactionType,
    val totalAmount: Double,
    val count: Int,
    val ratio: Float
)

data class AccountSummary(
    val account: AccountEntity,
    val totalCredit: Double = 0.0,
    val totalDebit: Double = 0.0,
    val transactionCount: Int = 0
) {
    val balance: Double get() = totalCredit - totalDebit
}

data class AccountStatementRow(
    val transaction: TransactionEntity,
    val runningBalance: Double
)

data class AccountBreakdownItem(
    val accountId: Long,
    val accountName: String,
    val totalCredit: Double,
    val totalDebit: Double,
    val count: Int
) {
    val netBalance: Double get() = totalCredit - totalDebit
}

data class SummaryTotals(
    val totalCredit: Double = 0.0,
    val totalDebit: Double = 0.0,
    val creditCount: Int = 0,
    val debitCount: Int = 0
) {
    val netBalance: Double get() = totalCredit - totalDebit
    val totalCount: Int get() = creditCount + debitCount
}

data class BravoUiState(
    val isLoading: Boolean = true,
    val allTransactions: List<TransactionEntity> = emptyList(),
    val allAccounts: List<AccountEntity> = emptyList(),
    val accountSummaries: List<AccountSummary> = emptyList(),
    val accountsSearchQuery: String = "",
    val filteredAccountSummaries: List<AccountSummary> = emptyList(),
    val totalAccountsCredit: Double = 0.0,
    val totalAccountsDebit: Double = 0.0,
    val totalAccountsNetBalance: Double = 0.0,
    val selectedAccountId: Long? = null,
    val selectedAccountSummary: AccountSummary? = null,
    val selectedAccountStatement: List<AccountStatementRow> = emptyList(),
    val dashboardSummary: SummaryTotals = SummaryTotals(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val filteredSummary: SummaryTotals = SummaryTotals(),
    val availableCategories: List<String> = emptyList(),
    val reportSelection: ReportSelection = ReportSelection(),
    val reportTransactions: List<TransactionEntity> = emptyList(),
    val reportSummary: SummaryTotals = SummaryTotals(),
    val reportCreditBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val reportDebitBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val reportAccountBreakdown: List<AccountBreakdownItem> = emptyList(),
    val isExporting: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
}
