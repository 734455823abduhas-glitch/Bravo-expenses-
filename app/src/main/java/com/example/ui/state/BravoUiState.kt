package com.example.ui.state

import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.util.DateUtils

enum class AppTab {
    DASHBOARD,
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
    val selectedMonthZeroBased: Int = DateUtils.currentYearMonth().second
)

data class CategoryBreakdownItem(
    val category: String,
    val type: TransactionType,
    val totalAmount: Double,
    val count: Int,
    val ratio: Float
)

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
    val isExporting: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
}
