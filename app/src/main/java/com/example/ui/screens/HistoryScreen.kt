package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.TransactionCard
import com.example.ui.state.BravoUiState
import com.example.ui.state.DateFilterPreset
import com.example.ui.state.ExportFormat
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.CreditGreenLight
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DebitRedLight
import com.example.util.DateUtils

private enum class CustomDatePickerTarget {
    NONE, START, END
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: BravoUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onDatePresetChange: (DateFilterPreset) -> Unit,
    onCustomDateRangeChange: (Long?, Long?) -> Unit,
    onResetFilters: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onExportHistory: (ExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = state.historyFilter
    val isDark = isSystemInDarkTheme()
    val creditColor = if (isDark) CreditGreenLight else CreditGreen
    val debitColor = if (isDark) DebitRedLight else DebitRed

    var datePickerTarget by remember { mutableStateOf(CustomDatePickerTarget.NONE) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (filter.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_field")
            )

            // Type & Date Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filter.typeFilter == null,
                    onClick = { onTypeFilterChange(null) },
                    label = { Text(stringResource(R.string.filter_all)) },
                    modifier = Modifier.testTag("filter_type_all")
                )
                FilterChip(
                    selected = filter.typeFilter == TransactionType.CREDIT,
                    onClick = {
                        onTypeFilterChange(
                            if (filter.typeFilter == TransactionType.CREDIT) null else TransactionType.CREDIT
                        )
                    },
                    label = { Text(stringResource(R.string.section_credit)) },
                    modifier = Modifier.testTag("filter_type_credit")
                )
                FilterChip(
                    selected = filter.typeFilter == TransactionType.DEBIT,
                    onClick = {
                        onTypeFilterChange(
                            if (filter.typeFilter == TransactionType.DEBIT) null else TransactionType.DEBIT
                        )
                    },
                    label = { Text(stringResource(R.string.section_debit)) },
                    modifier = Modifier.testTag("filter_type_debit")
                )

                Spacer(modifier = Modifier.width(4.dp))

                FilterChip(
                    selected = filter.datePreset == DateFilterPreset.TODAY,
                    onClick = {
                        onDatePresetChange(
                            if (filter.datePreset == DateFilterPreset.TODAY) DateFilterPreset.ALL else DateFilterPreset.TODAY
                        )
                    },
                    label = { Text(stringResource(R.string.filter_today)) },
                    modifier = Modifier.testTag("filter_date_today")
                )
                FilterChip(
                    selected = filter.datePreset == DateFilterPreset.THIS_MONTH,
                    onClick = {
                        onDatePresetChange(
                            if (filter.datePreset == DateFilterPreset.THIS_MONTH) DateFilterPreset.ALL else DateFilterPreset.THIS_MONTH
                        )
                    },
                    label = { Text(stringResource(R.string.filter_this_month)) },
                    modifier = Modifier.testTag("filter_date_month")
                )
                FilterChip(
                    selected = filter.datePreset == DateFilterPreset.CUSTOM_RANGE,
                    onClick = {
                        onDatePresetChange(
                            if (filter.datePreset == DateFilterPreset.CUSTOM_RANGE) DateFilterPreset.ALL else DateFilterPreset.CUSTOM_RANGE
                        )
                    },
                    label = { Text(stringResource(R.string.filter_custom_date)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("filter_date_custom")
                )
            }

            if (filter.datePreset == DateFilterPreset.CUSTOM_RANGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { datePickerTarget = CustomDatePickerTarget.START },
                        label = {
                            val dateStr = filter.customStartMillis?.let(DateUtils::formatDate) ?: "-"
                            Text("${stringResource(R.string.filter_from_date)}: $dateStr")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_custom_start_button")
                    )
                    AssistChip(
                        onClick = { datePickerTarget = CustomDatePickerTarget.END },
                        label = {
                            val dateStr = filter.customEndMillis?.let(DateUtils::formatDate) ?: "-"
                            Text("${stringResource(R.string.filter_to_date)}: $dateStr")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_custom_end_button")
                    )
                }
            }

            // Category Filter Chips
            if (state.availableCategories.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.filter_category_label)}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilterChip(
                        selected = filter.categoryFilter == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                    state.availableCategories.forEach { cat ->
                        FilterChip(
                            selected = filter.categoryFilter == cat,
                            onClick = {
                                onCategoryFilterChange(if (filter.categoryFilter == cat) null else cat)
                            },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            // Summary + Quick Export Bar
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.dashboard_count_format,
                                state.filteredSummary.totalCount
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${stringResource(R.string.section_credit)}: ${DateUtils.formatAmount(state.filteredSummary.totalCredit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = creditColor
                            )
                            Text(
                                text = "${stringResource(R.string.section_debit)}: ${DateUtils.formatAmount(state.filteredSummary.totalDebit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = debitColor
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (filter.hasActiveFilters) {
                            IconButton(
                                onClick = onResetFilters,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reset_filters_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterAltOff,
                                    contentDescription = stringResource(R.string.filter_reset),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onExportHistory(ExportFormat.PDF) },
                            enabled = !state.isExporting && state.filteredTransactions.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("history_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = stringResource(R.string.export_pdf),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onExportHistory(ExportFormat.EXCEL) },
                            enabled = !state.isExporting && state.filteredTransactions.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("history_export_excel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = stringResource(R.string.export_excel),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (state.filteredTransactions.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.history_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.history_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (filter.hasActiveFilters) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = onResetFilters) {
                            Text(stringResource(R.string.filter_reset))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = state.filteredTransactions,
                    key = { it.id }
                ) { transaction ->
                    TransactionCard(
                        transaction = transaction,
                        onEdit = onEditTransaction,
                        onDelete = onDeleteTransaction
                    )
                }
            }
        }
    }

    if (datePickerTarget != CustomDatePickerTarget.NONE) {
        val initialLocal = when (datePickerTarget) {
            CustomDatePickerTarget.START -> filter.customStartMillis ?: DateUtils.todayMillis()
            CustomDatePickerTarget.END -> filter.customEndMillis ?: DateUtils.todayMillis()
            CustomDatePickerTarget.NONE -> DateUtils.todayMillis()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localToUtcPickerMillis(initialLocal)
        )
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = CustomDatePickerTarget.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val localPicked = DateUtils.utcPickerMillisToLocal(utcMillis)
                            if (datePickerTarget == CustomDatePickerTarget.START) {
                                val currentEnd = filter.customEndMillis
                                val adjustedEnd = if (currentEnd != null && currentEnd < localPicked) localPicked else currentEnd
                                onCustomDateRangeChange(localPicked, adjustedEnd)
                            } else {
                                val currentStart = filter.customStartMillis
                                val adjustedStart = if (currentStart != null && currentStart > localPicked) localPicked else currentStart
                                onCustomDateRangeChange(adjustedStart, localPicked)
                            }
                        }
                        datePickerTarget = CustomDatePickerTarget.NONE
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = CustomDatePickerTarget.NONE }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
