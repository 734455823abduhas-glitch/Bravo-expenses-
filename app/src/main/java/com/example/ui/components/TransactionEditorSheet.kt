package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.CreditGreenContainer
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DebitRedContainer
import com.example.ui.viewmodel.BravoViewModel
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    editingTransaction: TransactionEntity?,
    initialType: TransactionType,
    accounts: List<AccountEntity>,
    initialAccountId: Long? = null,
    onSave: (
        existingId: Long?,
        existingCreatedAt: Long?,
        type: TransactionType,
        dateMillis: Long,
        amount: Double,
        description: String,
        category: String,
        partyName: String,
        notes: String,
        accountId: Long?
    ) -> Unit,
    onDeleteRequest: ((TransactionEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }
    var selectedAccountId by remember(editingTransaction, initialAccountId) {
        mutableStateOf(editingTransaction?.accountId ?: initialAccountId)
    }
    var dateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: DateUtils.todayMillis())
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.let { DateUtils.formatAmountInput(it.amount) } ?: "")
    }
    var description by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.description ?: "")
    }
    var category by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.category ?: "")
    }
    var partyName by remember(editingTransaction, initialAccountId, accounts) {
        val prefilledName = editingTransaction?.partyName
            ?: initialAccountId?.let { id -> accounts.firstOrNull { it.id == id }?.name }
            ?: ""
        mutableStateOf(prefilledName)
    }
    var notes by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.notes ?: "")
    }

    var showAmountError by remember { mutableStateOf(false) }
    var showDescriptionError by remember { mutableStateOf(false) }
    var showCategoryError by remember { mutableStateOf(false) }
    var showPartyError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }

    val categorySuggestions = remember(selectedType) {
        if (selectedType == TransactionType.CREDIT) {
            BravoViewModel.creditCategorySuggestions
        } else {
            BravoViewModel.debitCategorySuggestions
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransaction == null) {
                        stringResource(R.string.editor_add_title)
                    } else {
                        stringResource(R.string.editor_edit_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel)
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_type_segmented")
            ) {
                val options = listOf(
                    TransactionType.CREDIT to stringResource(R.string.section_credit),
                    TransactionType.DEBIT to stringResource(R.string.section_debit)
                )
                options.forEachIndexed { index, (type, label) ->
                    val isSelected = selectedType == type
                    SegmentedButton(
                        selected = isSelected,
                        onClick = { selectedType = type },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = if (type == TransactionType.CREDIT) {
                                CreditGreenContainer
                            } else {
                                DebitRedContainer
                            },
                            activeContentColor = if (type == TransactionType.CREDIT) {
                                CreditGreen
                            } else {
                                DebitRed
                            }
                        ),
                        modifier = Modifier.testTag(
                            if (type == TransactionType.CREDIT) "type_credit_button" else "type_debit_button"
                        )
                    ) {
                        Text(
                            text = label,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = if (selectedType == TransactionType.CREDIT) {
                    stringResource(R.string.section_credit_subtitle)
                } else {
                    stringResource(R.string.section_debit_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Date Field (Read-only clickable opening DatePickerDialog)
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = DateUtils.formatDayHeaderArabic(dateMillis),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.field_date)) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = stringResource(R.string.cd_pick_date)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_date_field"),
                    shape = RoundedCornerShape(14.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showDatePicker = true }
                )
            }

            // Amount Field
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val sanitized = input.replace(',', '.')
                    if (sanitized.isEmpty() || sanitized.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = sanitized
                        showAmountError = false
                    }
                },
                label = { Text(stringResource(R.string.field_amount)) },
                isError = showAmountError,
                supportingText = if (showAmountError) {
                    { Text(stringResource(R.string.error_amount_invalid)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_amount_field"),
                shape = RoundedCornerShape(14.dp)
            )

            // Description Field
            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    showDescriptionError = false
                },
                label = { Text(stringResource(R.string.field_description)) },
                isError = showDescriptionError,
                supportingText = if (showDescriptionError) {
                    { Text(stringResource(R.string.error_description_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_description_field"),
                shape = RoundedCornerShape(14.dp)
            )

            // Category Field + Quick Suggestion Chips
            OutlinedTextField(
                value = category,
                onValueChange = {
                    category = it
                    showCategoryError = false
                },
                label = { Text(stringResource(R.string.field_category)) },
                isError = showCategoryError,
                supportingText = if (showCategoryError) {
                    { Text(stringResource(R.string.error_category_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_category_field"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categorySuggestions.forEach { suggestion ->
                    val selected = category.trim() == suggestion
                    FilterChip(
                        selected = selected,
                        onClick = {
                            category = suggestion
                            showCategoryError = false
                        },
                        label = { Text(suggestion) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Optional Account Link Selector
            if (accounts.isNotEmpty()) {
                val linkedAccountName = selectedAccountId?.let { id ->
                    accounts.firstOrNull { it.id == id }?.name
                } ?: stringResource(R.string.account_link_none)

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = linkedAccountName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.account_link_label)) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_account_selector"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showAccountMenu = true }
                    )
                    DropdownMenu(
                        expanded = showAccountMenu,
                        onDismissRequest = { showAccountMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.account_link_none)) },
                            onClick = {
                                selectedAccountId = null
                                showAccountMenu = false
                            }
                        )
                        accounts.forEach { account ->
                            DropdownMenuItem(
                                text = { Text(account.name) },
                                onClick = {
                                    selectedAccountId = account.id
                                    partyName = account.name
                                    showPartyError = false
                                    showAccountMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Party Name Field
            OutlinedTextField(
                value = partyName,
                onValueChange = {
                    partyName = it
                    showPartyError = false
                },
                label = { Text(stringResource(R.string.field_party)) },
                isError = showPartyError,
                supportingText = if (showPartyError) {
                    { Text(stringResource(R.string.error_party_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_party_field"),
                shape = RoundedCornerShape(14.dp)
            )

            // Notes Field
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.field_notes_optional)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_notes_field"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (editingTransaction != null && onDeleteRequest != null) {
                    OutlinedButton(
                        onClick = { onDeleteRequest(editingTransaction) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete))
                    }
                }

                Button(
                    onClick = {
                        val parsedAmount = amountText.toDoubleOrNull()
                        val validAmount = parsedAmount != null && parsedAmount > 0.0
                        val validDesc = description.isNotBlank()
                        val validCategory = category.isNotBlank()
                        val validParty = partyName.isNotBlank()

                        showAmountError = !validAmount
                        showDescriptionError = !validDesc
                        showCategoryError = !validCategory
                        showPartyError = !validParty

                        if (validAmount && validDesc && validCategory && validParty && parsedAmount != null) {
                            onSave(
                                editingTransaction?.id,
                                editingTransaction?.createdAt,
                                selectedType,
                                dateMillis,
                                parsedAmount,
                                description,
                                category,
                                partyName,
                                notes,
                                selectedAccountId
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("editor_save_button")
                ) {
                    Text(
                        text = if (editingTransaction == null) {
                            stringResource(R.string.action_save)
                        } else {
                            stringResource(R.string.action_update)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localToUtcPickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            dateMillis = DateUtils.utcPickerMillisToLocal(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
