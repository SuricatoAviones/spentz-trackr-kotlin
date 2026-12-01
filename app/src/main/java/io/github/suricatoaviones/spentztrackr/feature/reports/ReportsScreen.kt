package io.github.suricatoaviones.spentztrackr.feature.reports

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.designsystem.SpentzEmptyState
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.ReportMonth
import io.github.suricatoaviones.spentztrackr.domain.model.StatementMovement
import io.github.suricatoaviones.spentztrackr.domain.service.StatementCsvBuilder
import io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIcons
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Reportes (docs/08 F8): informe anual con serie de 12 meses, desgloses por
 * categoría y origen, y estado de cuenta del mes con neto acumulado y export
 * CSV. Las cifras salen congeladas de [AnnualReport] / [AccountStatement]:
 * la UI no recalcula nada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    onOpenAiStatement: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val incomeLabel = stringResource(R.string.reports_type_income)
    val expenseLabel = stringResource(R.string.reports_type_expense)
    val shareTitle = stringResource(R.string.reports_export_chooser)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reports_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenAiStatement) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.reports_open_ai),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (uiState.loading) {
            Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ReportsTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = uiState.tab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                shape =
                                    SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ReportsTab.entries.size,
                                    ),
                            ) {
                                Text(
                                    stringResource(
                                        when (tab) {
                                            ReportsTab.ANNUAL -> R.string.reports_tab_annual
                                            ReportsTab.STATEMENT -> R.string.reports_tab_statement
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }

                when (uiState.tab) {
                    ReportsTab.ANNUAL -> annualItems(uiState, viewModel::selectYear, viewModel::retry)
                    ReportsTab.STATEMENT ->
                        statementItems(
                            state = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onRetry = viewModel::retry,
                            onExport = {
                                uiState.statement?.let { statement ->
                                    val csv = StatementCsvBuilder.build(statement, incomeLabel, expenseLabel)
                                    shareStatementCsv(context, statement, csv, shareTitle)
                                }
                            },
                        )
                }
            }
        }
    }
}

// ---------- Informe anual ----------

private fun androidx.compose.foundation.lazy.LazyListScope.annualItems(
    state: ReportsUiState,
    onSelectYear: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.years) { year ->
                FilterChip(
                    selected = state.year == year,
                    onClick = { onSelectYear(year) },
                    label = { Text(year.toString()) },
                )
            }
        }
    }

    if (state.annualError) {
        item { ErrorCard(onRetry) }
        return
    }

    val report = state.annual
    if (report == null || report.isEmpty) {
        item {
            SpentzEmptyState(
                title = stringResource(R.string.reports_empty_title),
                hint = stringResource(R.string.reports_empty_hint),
            )
        }
        return
    }

    item { AnnualTotalsCard(report) }
    item { MonthlyChartCard(report) }
    if (report.showExpenses && report.expenseCategories.isNotEmpty()) {
        item {
            BreakdownCard(
                title = stringResource(R.string.reports_categories),
                rows = report.expenseCategories.map { BreakdownRow(it.name, it.color, it.icon, it.totalUsd, it.percent) },
            )
        }
    }
    if (report.showIncomes && report.incomeCategories.isNotEmpty()) {
        item {
            BreakdownCard(
                title = stringResource(R.string.reports_income_categories),
                rows = report.incomeCategories.map { BreakdownRow(it.name, it.color, it.icon, it.totalUsd, it.percent) },
            )
        }
    }
    if (report.showExpenses && report.sources.isNotEmpty()) {
        item {
            BreakdownCard(
                title = stringResource(R.string.reports_sources),
                rows =
                    report.sources.map {
                        BreakdownRow(it.name, it.color, it.icon, it.totalUsd, it.percent)
                    },
            )
        }
    }
}

@Composable
private fun AnnualTotalsCard(report: AnnualReport) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.reports_year_summary, report.year),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (report.showExpenses) {
                    AmountBlock(
                        label = stringResource(R.string.reports_expenses),
                        usd = report.expenses.annualUsd,
                        usdt = report.expenses.annualUsdt,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (report.showIncomes) {
                    AmountBlock(
                        label = stringResource(R.string.reports_incomes),
                        usd = report.incomes.annualUsd,
                        usdt = report.incomes.annualUsdt,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (report.showExpenses && report.showIncomes) {
                    AmountBlock(
                        label = stringResource(R.string.reports_net),
                        usd = report.netUsd,
                        usdt = report.netUsdt,
                        modifier = Modifier.weight(1f),
                        emphasize = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountBlock(
    label: String,
    usd: Money,
    usdt: Money,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = MoneyFormat.withCurrency(usd, CurrencyCode.USD),
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = MoneyFormat.withCurrency(usdt, CurrencyCode.USDT),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MonthlyChartCard(report: AnnualReport) {
    val months = if (report.showExpenses) report.expenses.months else report.incomes.months
    val title =
        if (report.showExpenses) {
            stringResource(R.string.reports_monthly_chart)
        } else {
            stringResource(R.string.reports_monthly_chart_income)
        }
    val maxUsd = months.maxOfOrNull { it.usd.value } ?: BigDecimal.ZERO
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                months.forEach { month ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(barHeight(month, maxUsd))
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                                    ),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                months.forEach { month ->
                    Text(
                        text = monthLabel(month.month),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun barHeight(
    month: ReportMonth,
    maxUsd: BigDecimal,
): Dp {
    if (maxUsd.signum() <= 0) return 2.dp
    val fraction =
        month.usd.value
            .divide(maxUsd, 4, RoundingMode.HALF_UP)
            .toFloat()
            .coerceIn(0f, 1f)
    return (2f + 98f * fraction).dp
}

private fun monthLabel(month: Int): String = Month.of(month).getDisplayName(TextStyle.NARROW, Locale.getDefault())

private data class BreakdownRow(
    val name: String,
    val color: String,
    val icon: String,
    val totalUsd: Money,
    val percent: Double,
)

@Composable
private fun BreakdownCard(
    title: String,
    rows: List<BreakdownRow>,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = CatalogIcons.vectorFor(row.icon),
                        contentDescription = null,
                        tint = CatalogIcons.colorFor(row.color),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.reports_percent, row.percent),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = MoneyFormat.withCurrency(row.totalUsd, CurrencyCode.USD),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

// ---------- Estado de cuenta ----------

private fun androidx.compose.foundation.lazy.LazyListScope.statementItems(
    state: ReportsUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRetry: () -> Unit,
    onExport: () -> Unit,
) {
    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = stringResource(R.string.reports_month_previous),
                        )
                    }
                    Text(
                        text = DateText.formatMonth(state.month),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = stringResource(R.string.reports_month_next),
                        )
                    }
                }
                OutlinedButton(
                    onClick = onExport,
                    enabled = state.statement?.isEmpty == false,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.reports_export_csv))
                }
            }
        }
    }

    if (state.statementError) {
        item { ErrorCard(onRetry) }
        return
    }

    val statement = state.statement
    if (statement == null || statement.isEmpty) {
        item {
            SpentzEmptyState(
                title = stringResource(R.string.reports_empty_statement_title),
                hint = stringResource(R.string.reports_empty_statement_hint),
            )
        }
        return
    }

    item { StatementTotalsCard(statement) }
    statement.previous?.let { previous ->
        if (previous.expensesUsd.value.signum() > 0 || previous.incomesUsd.value.signum() > 0) {
            item { PreviousPeriodCard(statement) }
        }
    }
    statement.budget?.let { budget ->
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.reports_budget),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.reports_budget_spent,
                                budget.spent.value.toPlainLabel(),
                                budget.monthly.value.toPlainLabel(),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    LinearProgressIndicator(
                        progress = { (budget.percent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp),
                        color =
                            if (budget.exceeded) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                    )
                    Text(
                        text =
                            if (budget.exceeded) {
                                stringResource(
                                    R.string.reports_budget_exceeded,
                                    budget.remaining.value
                                        .abs()
                                        .toPlainLabel(),
                                )
                            } else {
                                stringResource(R.string.reports_budget_remaining, budget.remaining.value.toPlainLabel())
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
    if (statement.largestExpenses.isNotEmpty()) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.reports_largest_expenses),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    statement.largestExpenses.forEach { expense ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateText.formatShort(expense.date) + " · " + expense.category,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = MoneyFormat.withCurrency(expense.usdAmount, CurrencyCode.USD),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    item {
        Text(
            text = stringResource(R.string.reports_movements),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    items(statement.movements, key = { "${it.type.name}-${it.id}" }) { movement ->
        MovementRow(movement)
    }
    if (statement.movementsTruncated) {
        item {
            Text(
                text = stringResource(R.string.reports_movements_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatementTotalsCard(statement: AccountStatement) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text =
                    stringResource(
                        R.string.reports_statement_range,
                        DateText.formatShort(statement.from),
                        DateText.formatShort(statement.to),
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (statement.trackingIncomes) {
                    AmountBlock(
                        label = stringResource(R.string.reports_incomes),
                        usd = statement.totals.incomesUsd,
                        usdt = statement.totals.incomesUsdt,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (statement.trackingExpenses) {
                    AmountBlock(
                        label = stringResource(R.string.reports_expenses),
                        usd = statement.totals.expensesUsd,
                        usdt = statement.totals.expensesUsdt,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (statement.trackingExpenses && statement.trackingIncomes) {
                    AmountBlock(
                        label = stringResource(R.string.reports_net),
                        usd = statement.totals.netUsd,
                        usdt = statement.totals.netUsdt,
                        modifier = Modifier.weight(1f),
                        emphasize = true,
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text(
                text =
                    stringResource(
                        R.string.reports_statement_stats,
                        statement.totals.savingsRate?.let { stringResource(R.string.reports_percent, it) }
                            ?: stringResource(R.string.reports_not_available),
                        MoneyFormat.withCurrency(statement.totals.dailyAverageExpenseUsd, CurrencyCode.USD),
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PreviousPeriodCard(statement: AccountStatement) {
    val previous = statement.previous ?: return
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text =
                    stringResource(
                        R.string.reports_previous_period,
                        DateText.formatShort(previous.from),
                        DateText.formatShort(previous.to),
                    ),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PreviousBlock(
                    label = stringResource(R.string.reports_expenses),
                    total = previous.expensesUsd,
                    variation = previous.expensesVariation,
                    modifier = Modifier.weight(1f),
                )
                PreviousBlock(
                    label = stringResource(R.string.reports_incomes),
                    total = previous.incomesUsd,
                    variation = previous.incomesVariation,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PreviousBlock(
    label: String,
    total: Money,
    variation: Double?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = MoneyFormat.withCurrency(total, CurrencyCode.USD),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (variation != null) {
            Text(
                text = stringResource(R.string.reports_variation, variation),
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (variation > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
            )
        }
    }
}

@Composable
private fun MovementRow(movement: StatementMovement) {
    val isIncome = movement.type == DashboardMovementType.INCOME
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movement.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        listOfNotNull(
                            DateText.formatShort(movement.date),
                            movement.category.takeIf { it.isNotBlank() },
                            movement.source,
                        ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text =
                        (if (isIncome) "+" else "-") +
                            MoneyFormat.withCurrency(movement.amount, movement.currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (isIncome) {
                            Color(0xFF10B981)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                )
                Text(
                    text =
                        stringResource(
                            R.string.reports_running_balance,
                            MoneyFormat.withCurrency(movement.runningUsd, CurrencyCode.USD),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(onRetry: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.reports_error),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

private fun BigDecimal.toPlainLabel(): String = MoneyFormat.withCurrency(Money.of(this), CurrencyCode.USD)

/** Escribe el CSV en caché y abre el selector de compartir (FileProvider). */
private fun shareStatementCsv(
    context: Context,
    statement: AccountStatement,
    csv: String,
    chooserTitle: String,
) {
    val dir = File(context.cacheDir, "reports").apply { mkdirs() }
    val file = File(dir, "estado_de_cuenta_${statement.from}_${statement.to}.csv")
    file.writeText(csv, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
