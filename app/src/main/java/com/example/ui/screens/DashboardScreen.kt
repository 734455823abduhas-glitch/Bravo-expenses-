package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldDark
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.CreditGreenContainer
import com.example.ui.theme.CreditGreenDarkContainer
import com.example.ui.theme.CreditGreenLight
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DebitRedContainer
import com.example.ui.theme.DebitRedDarkContainer
import com.example.ui.theme.DebitRedLight
import com.example.util.DateUtils

import androidx.compose.material.icons.rounded.People
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun DashboardScreen(
    state: BravoUiState,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onViewAllHistory: (TransactionType?) -> Unit,
    onOpenAccountsTab: () -> Unit,
    onOpenAccountStatement: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = state.dashboardSummary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NetBalanceHeroCard(
                netBalance = summary.netBalance,
                totalCredit = summary.totalCredit,
                totalDebit = summary.totalDebit,
                totalCount = summary.totalCount
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionSummaryCard(
                    title = stringResource(R.string.dashboard_total_credit),
                    sectionLabel = stringResource(R.string.section_credit),
                    subtitle = stringResource(R.string.section_credit_subtitle),
                    amount = summary.totalCredit,
                    count = summary.creditCount,
                    isCredit = true,
                    addButtonLabel = stringResource(R.string.dashboard_add_credit),
                    onCardClick = { onViewAllHistory(TransactionType.CREDIT) },
                    onAddClick = { onAddTransaction(TransactionType.CREDIT) },
                    modifier = Modifier.weight(1f)
                )

                SectionSummaryCard(
                    title = stringResource(R.string.dashboard_total_debit),
                    sectionLabel = stringResource(R.string.section_debit),
                    subtitle = stringResource(R.string.section_debit_subtitle),
                    amount = summary.totalDebit,
                    count = summary.debitCount,
                    isCredit = false,
                    addButtonLabel = stringResource(R.string.dashboard_add_debit),
                    onCardClick = { onViewAllHistory(TransactionType.DEBIT) },
                    onAddClick = { onAddTransaction(TransactionType.DEBIT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            DashboardAccountsSummaryCard(
                accountsCount = state.accountSummaries.size,
                netBalance = state.totalAccountsNetBalance,
                topAccounts = state.accountSummaries
                    .sortedByDescending { kotlin.math.abs(it.balance) }
                    .take(3),
                onOpenAccountsTab = onOpenAccountsTab,
                onOpenAccountStatement = onOpenAccountStatement
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dashboard_recent_transactions),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (state.allTransactions.isNotEmpty()) {
                    TextButton(
                        onClick = { onViewAllHistory(null) },
                        modifier = Modifier.testTag("dashboard_view_all_button")
                    ) {
                        Text(text = stringResource(R.string.dashboard_view_all))
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (state.recentTransactions.isEmpty()) {
            item {
                DashboardEmptyCard(
                    onAddCredit = { onAddTransaction(TransactionType.CREDIT) },
                    onAddDebit = { onAddTransaction(TransactionType.DEBIT) }
                )
            }
        } else {
            items(
                items = state.recentTransactions,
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

@Composable
private fun NetBalanceHeroCard(
    netBalance: Double,
    totalCredit: Double,
    totalDebit: Double,
    totalCount: Int
) {
    val totalVolume = totalCredit + totalDebit
    val creditFraction = if (totalVolume > 0.0) {
        (totalCredit / totalVolume).toFloat().coerceIn(0f, 1f)
    } else {
        0.5f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("net_balance_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(BrandEmeraldDark, BrandEmerald)
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.1f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.92f, size.height * 0.88f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_net_balance),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_count_format, totalCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = DateUtils.formatAmount(netBalance),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("net_balance_value")
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Visual proportion bar between Credit (له) and Debit (عليه)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    if (totalVolume > 0.0) {
                        if (creditFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(creditFraction.coerceAtLeast(0.01f))
                                    .height(8.dp)
                                    .background(Color(0xFF6EE7B7))
                            )
                        }
                        val debitFraction = 1f - creditFraction
                        if (debitFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(debitFraction.coerceAtLeast(0.01f))
                                    .height(8.dp)
                                    .background(Color(0xFFFCA5A5))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionSummaryCard(
    title: String,
    sectionLabel: String,
    subtitle: String,
    amount: Double,
    count: Int,
    isCredit: Boolean,
    addButtonLabel: String,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val accentColor = when {
        isCredit && isDark -> CreditGreenLight
        isCredit -> CreditGreen
        isDark -> DebitRedLight
        else -> DebitRed
    }
    val containerColor = when {
        isCredit && isDark -> CreditGreenDarkContainer
        isCredit -> CreditGreenContainer
        isDark -> DebitRedDarkContainer
        else -> DebitRedContainer
    }

    Card(
        onClick = onCardClick,
        modifier = modifier.testTag(if (isCredit) "credit_summary_card" else "debit_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = containerColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isCredit) {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingDown
                            },
                            contentDescription = sectionLabel,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sectionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.dashboard_count_format, count),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = DateUtils.formatAmount(amount),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.testTag(if (isCredit) "total_credit_value" else "total_debit_value")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onAddClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = containerColor,
                    contentColor = accentColor
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(if (isCredit) "quick_add_credit_button" else "quick_add_debit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = addButtonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DashboardEmptyCard(
    onAddCredit: () -> Unit,
    onAddDebit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.dashboard_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dashboard_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddCredit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_add_credit_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.dashboard_add_credit))
                }
                Button(
                    onClick = onAddDebit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DebitRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_add_debit_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.dashboard_add_debit))
                }
            }
        }
    }
}

@Composable
private fun DashboardAccountsSummaryCard(
    accountsCount: Int,
    netBalance: Double,
    topAccounts: List<com.example.ui.state.AccountSummary>,
    onOpenAccountsTab: () -> Unit,
    onOpenAccountStatement: (Long) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val creditColor = if (isDark) CreditGreenLight else CreditGreen
    val debitColor = if (isDark) DebitRedLight else DebitRed

    Card(
        onClick = onOpenAccountsTab,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_accounts_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_accounts_summary),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.accounts_count_format, accountsCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = onOpenAccountsTab,
                    modifier = Modifier.testTag("dashboard_open_accounts_button")
                ) {
                    Text(stringResource(R.string.dashboard_view_accounts))
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (topAccounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.accounts_net_balance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DateUtils.formatAmount(netBalance),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            netBalance > 0.0 -> creditColor
                            netBalance < 0.0 -> debitColor
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                topAccounts.forEach { acc ->
                    val balColor = when {
                        acc.balance > 0.0 -> creditColor
                        acc.balance < 0.0 -> debitColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onOpenAccountStatement(acc.account.id) },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = acc.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = DateUtils.formatAmount(acc.balance),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = balColor
                            )
                        }
                    }
                }
            }
        }
    }
}
