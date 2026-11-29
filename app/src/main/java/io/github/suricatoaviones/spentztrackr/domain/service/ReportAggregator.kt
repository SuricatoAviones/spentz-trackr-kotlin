package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReportSide
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.LargestExpense
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.model.ReportCategory
import io.github.suricatoaviones.spentztrackr.domain.model.ReportMonth
import io.github.suricatoaviones.spentztrackr.domain.model.ReportSource
import io.github.suricatoaviones.spentztrackr.domain.model.StatementBudget
import io.github.suricatoaviones.spentztrackr.domain.model.StatementMovement
import io.github.suricatoaviones.spentztrackr.domain.model.StatementPrevious
import io.github.suricatoaviones.spentztrackr.domain.model.StatementTotals
import io.github.suricatoaviones.spentztrackr.domain.model.TrackingType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agregaciones de reportes (docs/08 F8) sobre los equivalentes **congelados**.
 *
 * Es el espejo local de `ReportController` y `AccountStatementService` del
 * backend: mismos totales, mismos desgloses, mismo orden de movimientos y mismo
 * neto acumulado. Se calcula en `BigDecimal` (`Money`) para que las cifras
 * cuadren al céntimo con las listas y el dashboard.
 */
@Singleton
class ReportAggregator
    @Inject
    constructor() {
        fun annual(
            year: Int,
            expenses: List<Expense>,
            incomes: List<Income>,
            categories: List<Category>,
            sources: List<PaymentSource>,
            years: List<Int>,
            trackingType: TrackingType,
        ): AnnualReport {
            val showExpenses = trackingType != TrackingType.INCOME
            val showIncomes = trackingType != TrackingType.EXPENSES

            val expenseYear = if (showExpenses) expenses.filter { it.spentAt.year == year } else emptyList()
            val incomeYear = if (showIncomes) incomes.filter { it.receivedAt.year == year } else emptyList()

            val expenseSide =
                buildAnnualSide(
                    rows = expenseYear.map { AnnualRow(it.spentAt, it.usdAmount, it.usdtAmount, it.currency, it.amount) },
                    allRows = expenses.map { AnnualRow(it.spentAt, it.usdAmount, it.usdtAmount, it.currency, it.amount) },
                    year = year,
                )
            val incomeSide =
                buildAnnualSide(
                    rows = incomeYear.map { AnnualRow(it.receivedAt, it.usdAmount, it.usdtAmount, it.currency, it.amount) },
                    allRows = incomes.map { AnnualRow(it.receivedAt, it.usdAmount, it.usdtAmount, it.currency, it.amount) },
                    year = year,
                )

            val categoriesById = categories.associateBy { it.id }
            val sourcesById = sources.associateBy { it.id }

            return AnnualReport(
                year = year,
                years = (years + year).distinct().sortedDescending(),
                showExpenses = showExpenses,
                showIncomes = showIncomes,
                expenses = expenseSide,
                incomes = incomeSide,
                netUsd = incomeSide.annualUsd - expenseSide.annualUsd,
                netUsdt = incomeSide.annualUsdt - expenseSide.annualUsdt,
                expenseCategories =
                    if (showExpenses) {
                        categoryBreakdown(expenseYear.map { CategoryRow(it.categoryId, it.usdAmount) }, categoriesById)
                    } else {
                        emptyList()
                    },
                incomeCategories =
                    if (showIncomes) {
                        categoryBreakdown(incomeYear.map { CategoryRow(it.categoryId, it.usdAmount) }, categoriesById)
                    } else {
                        emptyList()
                    },
                sources =
                    if (showExpenses) {
                        sourceBreakdown(expenseYear.map { SourceRow(it.paymentSourceId, it.usdAmount) }, sourcesById)
                    } else {
                        emptyList()
                    },
            )
        }

        fun statement(
            from: LocalDate,
            to: LocalDate,
            expenses: List<Expense>,
            incomes: List<Income>,
            categories: List<Category>,
            sources: List<PaymentSource>,
            monthlyBudget: Money?,
        ): AccountStatement {
            val days = (from.daysUntil(to) + 1).coerceAtLeast(1)
            val periodExpenses = expenses.filter { it.spentAt in from..to }
            val periodIncomes = incomes.filter { it.receivedAt in from..to }

            val expenseUsd = periodExpenses.sumMoney { it.usdAmount }
            val expenseUsdt = periodExpenses.sumMoney { it.usdtAmount }
            val incomeUsd = periodIncomes.sumMoney { it.usdAmount }
            val incomeUsdt = periodIncomes.sumMoney { it.usdtAmount }

            val categoriesById = categories.associateBy { it.id }
            val sourcesById = sources.associateBy { it.id }

            val totals =
                StatementTotals(
                    incomesUsd = incomeUsd,
                    incomesUsdt = incomeUsdt,
                    incomesCount = periodIncomes.size,
                    expensesUsd = expenseUsd,
                    expensesUsdt = expenseUsdt,
                    expensesCount = periodExpenses.size,
                    commissionsVes = periodExpenses.sumMoney { it.commission ?: Money.ZERO },
                    netUsd = incomeUsd - expenseUsd,
                    netUsdt = incomeUsdt - expenseUsdt,
                    savingsRate =
                        if (incomeUsd.value.signum() > 0) {
                            incomeUsd.value
                                .subtract(expenseUsd.value)
                                .multiply(HUNDRED)
                                .divide(incomeUsd.value, 1, RoundingMode.HALF_UP)
                                .toDouble()
                        } else {
                            null
                        },
                    dailyAverageExpenseUsd =
                        Money.of(expenseUsd.value.divide(BigDecimal(days), Money.SCALE, RoundingMode.HALF_UP)),
                )

            val previous =
                previousPeriod(
                    from = from,
                    days = days,
                    expenses = expenses,
                    incomes = incomes,
                    currentExpenseUsd = expenseUsd,
                    currentIncomeUsd = incomeUsd,
                )

            val budget =
                monthlyBudget?.takeIf { it.value.signum() > 0 && from.year == to.year && from.monthNumber == to.monthNumber }?.let {
                    val spent =
                        expenses
                            .filter {
                                it.spentAt.year == from.year &&
                                    it.spentAt.monthNumber == from.monthNumber
                            }.sumMoney { expense -> expense.usdAmount }
                    StatementBudget(
                        monthly = it,
                        spent = spent,
                        percent =
                            spent.value
                                .multiply(HUNDRED)
                                .divide(it.value, 1, RoundingMode.HALF_UP)
                                .toDouble(),
                        remaining = it - spent,
                    )
                }

            val movements =
                buildMovements(
                    expenses = periodExpenses,
                    incomes = periodIncomes,
                    categoriesById = categoriesById,
                    sourcesById = sourcesById,
                )

            return AccountStatement(
                from = from,
                to = to,
                days = days,
                trackingExpenses = true,
                trackingIncomes = true,
                totals = totals,
                expensesByCurrency =
                    CurrencyCode.entries.associateWith { code ->
                        periodExpenses
                            .filter { it.currency == code }
                            .sumMoney { it.amount + (it.commission ?: Money.ZERO) }
                    },
                incomesByCurrency =
                    CurrencyCode.entries.associateWith { code ->
                        periodIncomes.filter { it.currency == code }.sumMoney { it.amount }
                    },
                expenseCategories =
                    categoryBreakdown(periodExpenses.map { CategoryRow(it.categoryId, it.usdAmount) }, categoriesById),
                incomeCategories =
                    categoryBreakdown(periodIncomes.map { CategoryRow(it.categoryId, it.usdAmount) }, categoriesById),
                sources = sourceBreakdown(periodExpenses.map { SourceRow(it.paymentSourceId, it.usdAmount) }, sourcesById),
                largestExpenses =
                    periodExpenses
                        .sortedByDescending { it.usdAmount.value }
                        .take(LARGEST_EXPENSES)
                        .map { expense ->
                            LargestExpense(
                                id = expense.id,
                                date = expense.spentAt,
                                description = expense.description,
                                category = categoriesById[expense.categoryId]?.name.orEmpty(),
                                usdAmount = expense.usdAmount,
                            )
                        },
                previous = previous,
                budget = budget,
                movements = movements.first,
                movementsTruncated = movements.second,
            )
        }

        private fun buildAnnualSide(
            rows: List<AnnualRow>,
            allRows: List<AnnualRow>,
            year: Int,
        ): AnnualReportSide {
            val months =
                (1..12).map { month ->
                    val monthRows = rows.filter { it.date.monthNumber == month }
                    val previousMonth =
                        if (month == 1) {
                            allRows.filter { it.date.year == year - 1 && it.date.monthNumber == 12 }
                        } else {
                            allRows.filter { it.date.year == year && it.date.monthNumber == month - 1 }
                        }
                    val currentUsd = monthRows.sumMoney { it.usd }
                    ReportMonth(
                        month = month,
                        usd = currentUsd,
                        usdt = monthRows.sumMoney { it.usdt },
                        byCurrency =
                            CurrencyCode.entries.associateWith { code ->
                                monthRows.filter { it.currency == code }.sumMoney { it.amount }
                            },
                        variation = annualVariation(previousMonth.sumMoney { it.usd }, currentUsd),
                    )
                }

            return AnnualReportSide(
                annualUsd = rows.sumMoney { it.usd },
                annualUsdt = rows.sumMoney { it.usdt },
                months = months,
            )
        }

        private fun categoryBreakdown(
            rows: List<CategoryRow>,
            categoriesById: Map<Long, Category>,
        ): List<ReportCategory> {
            val total = rows.sumMoney { it.usd }
            return rows
                .groupBy { it.categoryId }
                .map { (categoryId, group) ->
                    val category = categoriesById[categoryId]
                    val categoryTotal = group.sumMoney { it.usd }
                    ReportCategory(
                        id = categoryId,
                        name = category?.name ?: "—",
                        color = category?.color.orEmpty(),
                        icon = category?.icon.orEmpty(),
                        totalUsd = categoryTotal,
                        count = group.size,
                        percent = percentOf(categoryTotal, total),
                    )
                }.sortedByDescending { it.totalUsd }
        }

        private fun sourceBreakdown(
            rows: List<SourceRow>,
            sourcesById: Map<Long, PaymentSource>,
        ): List<ReportSource> {
            val total = rows.sumMoney { it.usd }
            return rows
                .groupBy { it.sourceId }
                .map { (sourceId, group) ->
                    val source = sourcesById[sourceId]
                    val sourceTotal = group.sumMoney { it.usd }
                    ReportSource(
                        id = sourceId,
                        name = source?.name ?: "—",
                        color = source?.color.orEmpty(),
                        icon = source?.icon.orEmpty(),
                        totalUsd = sourceTotal,
                        count = group.size,
                        percent = percentOf(sourceTotal, total),
                    )
                }.sortedByDescending { it.totalUsd }
        }

        private fun buildMovements(
            expenses: List<Expense>,
            incomes: List<Income>,
            categoriesById: Map<Long, Category>,
            sourcesById: Map<Long, PaymentSource>,
        ): Pair<List<StatementMovement>, Boolean> {
            val rows = mutableListOf<StatementMovement>()

            incomes.forEach { income ->
                rows +=
                    StatementMovement(
                        type = DashboardMovementType.INCOME,
                        id = income.id,
                        date = income.receivedAt,
                        description = income.description,
                        category = categoriesById[income.categoryId]?.name.orEmpty(),
                        source = null,
                        currency = income.currency,
                        amount = income.amount,
                        usdAmount = income.usdAmount,
                        runningUsd = Money.ZERO,
                    )
            }

            expenses.forEach { expense ->
                rows +=
                    StatementMovement(
                        type = DashboardMovementType.EXPENSE,
                        id = expense.id,
                        date = expense.spentAt,
                        description = expense.description,
                        category = categoriesById[expense.categoryId]?.name.orEmpty(),
                        source = sourcesById[expense.paymentSourceId]?.name,
                        currency = expense.currency,
                        amount = expense.amount + (expense.commission ?: Money.ZERO),
                        usdAmount = expense.usdAmount,
                        runningUsd = Money.ZERO,
                    )
            }

            // Mismo día: primero los ingresos, como en un extracto bancario.
            rows.sortWith(
                compareBy<StatementMovement> { it.date }
                    .thenBy { if (it.type == DashboardMovementType.INCOME) 0 else 1 }
                    .thenBy { it.id },
            )

            var running = Money.ZERO
            val withRunning =
                rows.map { row ->
                    running += if (row.type == DashboardMovementType.INCOME) row.usdAmount else -row.usdAmount
                    row.copy(runningUsd = running)
                }

            val truncated = withRunning.size > MAX_MOVEMENTS
            return if (truncated) withRunning.takeLast(MAX_MOVEMENTS) to true else withRunning to false
        }

        private fun previousPeriod(
            from: LocalDate,
            days: Int,
            expenses: List<Expense>,
            incomes: List<Income>,
            currentExpenseUsd: Money,
            currentIncomeUsd: Money,
        ): StatementPrevious {
            val previousTo = from.minus(1, DateTimeUnit.DAY)
            val previousFrom = previousTo.minus(days - 1, DateTimeUnit.DAY)
            val previousExpenses = expenses.filter { it.spentAt in previousFrom..previousTo }.sumMoney { it.usdAmount }
            val previousIncomes = incomes.filter { it.receivedAt in previousFrom..previousTo }.sumMoney { it.usdAmount }

            return StatementPrevious(
                from = previousFrom,
                to = previousTo,
                expensesUsd = previousExpenses,
                incomesUsd = previousIncomes,
                expensesVariation = statementVariation(previousExpenses, currentExpenseUsd),
                incomesVariation = statementVariation(previousIncomes, currentIncomeUsd),
            )
        }

        /** Variación anual del backend: sin base, 100 % si hay valor y 0 % si no. */
        private fun annualVariation(
            previous: Money,
            current: Money,
        ): Double =
            if (previous.value.signum() > 0) {
                current.value
                    .subtract(previous.value)
                    .multiply(HUNDRED)
                    .divide(previous.value, 1, RoundingMode.HALF_UP)
                    .toDouble()
            } else if (current.value.signum() > 0) {
                100.0
            } else {
                0.0
            }

        /** Variación de estado de cuenta: null cuando no hay periodo anterior. */
        private fun statementVariation(
            previous: Money,
            current: Money,
        ): Double? =
            if (previous.value.signum() <= 0) {
                null
            } else {
                current.value
                    .subtract(previous.value)
                    .multiply(HUNDRED)
                    .divide(previous.value, 1, RoundingMode.HALF_UP)
                    .toDouble()
            }

        private fun percentOf(
            part: Money,
            total: Money,
        ): Double =
            if (total.value.signum() <= 0) {
                0.0
            } else {
                part.value
                    .multiply(HUNDRED)
                    .divide(total.value, 1, RoundingMode.HALF_UP)
                    .toDouble()
            }

        private fun <T> Iterable<T>.sumMoney(selector: (T) -> Money): Money = fold(Money.ZERO) { acc, item -> acc + selector(item) }

        private data class AnnualRow(
            val date: LocalDate,
            val usd: Money,
            val usdt: Money,
            val currency: CurrencyCode,
            val amount: Money,
        )

        private data class CategoryRow(
            val categoryId: Long,
            val usd: Money,
        )

        private data class SourceRow(
            val sourceId: Long,
            val usd: Money,
        )

        private companion object {
            val HUNDRED: BigDecimal = BigDecimal(100)
            const val MAX_MOVEMENTS = 1000
            const val LARGEST_EXPENSES = 5
        }
    }
