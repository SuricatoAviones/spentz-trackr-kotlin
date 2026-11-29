package io.github.suricatoaviones.spentztrackr.data.remote.dto

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReportSide
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.LargestExpense
import io.github.suricatoaviones.spentztrackr.domain.model.ReportCategory
import io.github.suricatoaviones.spentztrackr.domain.model.ReportMonth
import io.github.suricatoaviones.spentztrackr.domain.model.ReportSource
import io.github.suricatoaviones.spentztrackr.domain.model.StatementBudget
import io.github.suricatoaviones.spentztrackr.domain.model.StatementMovement
import io.github.suricatoaviones.spentztrackr.domain.model.StatementPrevious
import io.github.suricatoaviones.spentztrackr.domain.model.StatementTotals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

/**
 * DTOs de reportes — shape verificado contra `ReportController` y
 * `AccountStatementService` del backend (routes/api.php, nov 2026).
 */
@Serializable
data class AnnualReportDto(
    val year: Int? = null,
    val years: List<Int> = emptyList(),
    val annual: ReportAmountDto? = null,
    val incomeAnnual: ReportAmountDto? = null,
    val net: ReportAmountDto? = null,
    val showIncomes: Boolean = true,
    val showExpenses: Boolean = true,
    val months: List<ReportMonthDto> = emptyList(),
    val incomeMonths: List<ReportMonthDto> = emptyList(),
    val categories: List<AnnualCategoryDto> = emptyList(),
    val incomeCategories: List<AnnualCategoryDto> = emptyList(),
    val sources: List<AnnualSourceDto> = emptyList(),
)

@Serializable
data class ReportAmountDto(
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usd: BigDecimal? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdt: BigDecimal? = null,
)

@Serializable
data class ReportMonthDto(
    val month: Int = 1,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usd: BigDecimal? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdt: BigDecimal? = null,
    val byCurrency: DashboardCurrencyTotalsDto? = null,
    val variation: Double? = null,
)

@Serializable
data class AnnualCategoryDto(
    val name: String = "",
    val color: String? = null,
    val icon: String? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val total: BigDecimal? = null,
    val percent: Double = 0.0,
)

@Serializable
data class AnnualSourceDto(
    val name: String = "",
    val color: String? = null,
    val icon: String? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val total: BigDecimal? = null,
    val percent: Double = 0.0,
)

@Serializable
data class StatementDto(
    val period: StatementPeriodDto? = null,
    val tracking: StatementTrackingDto? = null,
    val totals: StatementTotalsDto? = null,
    @SerialName("by_currency") val byCurrency: StatementByCurrencyDto? = null,
    @SerialName("expense_categories") val expenseCategories: List<StatementCategoryDto> = emptyList(),
    @SerialName("income_categories") val incomeCategories: List<StatementCategoryDto> = emptyList(),
    val sources: List<StatementCategoryDto> = emptyList(),
    @SerialName("largest_expenses") val largestExpenses: List<LargestExpenseDto> = emptyList(),
    val previous: StatementPreviousDto? = null,
    val budget: StatementBudgetDto? = null,
    val movements: List<StatementMovementDto> = emptyList(),
    @SerialName("movements_truncated") val movementsTruncated: Boolean = false,
)

@Serializable
data class StatementPeriodDto(
    val from: String? = null,
    val to: String? = null,
    val days: Int = 0,
)

@Serializable
data class StatementTrackingDto(
    val expenses: Boolean = true,
    val incomes: Boolean = true,
)

@Serializable
data class StatementTotalsDto(
    val incomes: StatementAmountDto? = null,
    val expenses: StatementAmountDto? = null,
    val net: ReportAmountDto? = null,
    @SerialName("savings_rate") val savingsRate: Double? = null,
    @SerialName("daily_average_expense_usd")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val dailyAverageExpenseUsd: BigDecimal? = null,
)

@Serializable
data class StatementAmountDto(
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usd: BigDecimal? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdt: BigDecimal? = null,
    val count: Int = 0,
    @SerialName("commissions_ves")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val commissionsVes: BigDecimal? = null,
)

@Serializable
data class StatementByCurrencyDto(
    val expenses: DashboardCurrencyTotalsDto? = null,
    val incomes: DashboardCurrencyTotalsDto? = null,
)

@Serializable
data class StatementCategoryDto(
    val id: Long? = null,
    val name: String = "",
    val color: String? = null,
    val icon: String? = null,
    @SerialName("total_usd")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val totalUsd: BigDecimal? = null,
    val count: Int = 0,
    val percent: Double = 0.0,
)

@Serializable
data class LargestExpenseDto(
    val id: Long = 0,
    val date: String? = null,
    val description: String = "",
    val category: String = "",
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal? = null,
)

@Serializable
data class StatementPreviousDto(
    val from: String? = null,
    val to: String? = null,
    @SerialName("expenses_usd")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val expensesUsd: BigDecimal? = null,
    @SerialName("incomes_usd")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val incomesUsd: BigDecimal? = null,
    @SerialName("expenses_variation") val expensesVariation: Double? = null,
    @SerialName("incomes_variation") val incomesVariation: Double? = null,
)

@Serializable
data class StatementBudgetDto(
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val monthly: BigDecimal? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val spent: BigDecimal? = null,
    val percent: Double = 0.0,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val remaining: BigDecimal? = null,
)

@Serializable
data class StatementMovementDto(
    val type: String = "expense",
    val id: Long = 0,
    val date: String? = null,
    val description: String = "",
    val category: String? = null,
    val source: String? = null,
    val currency: String? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal? = null,
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal? = null,
    @SerialName("running_usd")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val runningUsd: BigDecimal? = null,
)

internal fun AnnualReportDto.toDomain(fallbackYear: Int): AnnualReport {
    val resolvedYear = year ?: fallbackYear
    return AnnualReport(
        year = resolvedYear,
        years = (years + resolvedYear).distinct().sortedDescending(),
        showExpenses = showExpenses,
        showIncomes = showIncomes,
        expenses =
            AnnualReportSide(
                annualUsd = annual?.usd.toMoney(),
                annualUsdt = annual?.usdt.toMoney(),
                months = months.toDomainMonths(),
            ),
        incomes =
            AnnualReportSide(
                annualUsd = incomeAnnual?.usd.toMoney(),
                annualUsdt = incomeAnnual?.usdt.toMoney(),
                months = incomeMonths.toDomainMonths(),
            ),
        netUsd = net?.usd.toMoney(),
        netUsdt = net?.usdt.toMoney(),
        expenseCategories =
            categories.map {
                ReportCategory(
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.total.toMoney(),
                    percent = it.percent,
                )
            },
        incomeCategories =
            incomeCategories.map {
                ReportCategory(
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.total.toMoney(),
                    percent = it.percent,
                )
            },
        sources =
            sources.map {
                ReportSource(
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.total.toMoney(),
                    percent = it.percent,
                )
            },
    )
}

internal fun StatementDto.toDomain(
    fallbackFrom: LocalDate,
    fallbackTo: LocalDate,
): AccountStatement {
    val from = period?.from.toLocalDate(fallbackFrom)
    val to = period?.to.toLocalDate(fallbackTo)
    val totalsDto = totals
    val expenses = totalsDto?.expenses
    val incomes = totalsDto?.incomes
    return AccountStatement(
        from = from,
        to = to,
        days = period?.days?.takeIf { it > 0 } ?: (from.daysUntilInclusive(to)),
        trackingExpenses = tracking?.expenses ?: true,
        trackingIncomes = tracking?.incomes ?: true,
        totals =
            StatementTotals(
                incomesUsd = incomes?.usd.toMoney(),
                incomesUsdt = incomes?.usdt.toMoney(),
                incomesCount = incomes?.count ?: 0,
                expensesUsd = expenses?.usd.toMoney(),
                expensesUsdt = expenses?.usdt.toMoney(),
                expensesCount = expenses?.count ?: 0,
                commissionsVes = expenses?.commissionsVes.toMoney(),
                netUsd = totalsDto?.net?.usd.toMoney(),
                netUsdt = totalsDto?.net?.usdt.toMoney(),
                savingsRate = totalsDto?.savingsRate,
                dailyAverageExpenseUsd = totalsDto?.dailyAverageExpenseUsd.toMoney(),
            ),
        expensesByCurrency = byCurrency?.expenses.toCurrencyMap(),
        incomesByCurrency = byCurrency?.incomes.toCurrencyMap(),
        expenseCategories =
            expenseCategories.map {
                ReportCategory(
                    id = it.id,
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.totalUsd.toMoney(),
                    count = it.count,
                    percent = it.percent,
                )
            },
        incomeCategories =
            incomeCategories.map {
                ReportCategory(
                    id = it.id,
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.totalUsd.toMoney(),
                    count = it.count,
                    percent = it.percent,
                )
            },
        sources =
            sources.map {
                ReportSource(
                    id = it.id,
                    name = it.name,
                    color = it.color.orEmpty(),
                    icon = it.icon.orEmpty(),
                    totalUsd = it.totalUsd.toMoney(),
                    count = it.count,
                    percent = it.percent,
                )
            },
        largestExpenses =
            largestExpenses.map {
                LargestExpense(
                    id = it.id,
                    date = it.date.toLocalDate(from),
                    description = it.description,
                    category = it.category,
                    usdAmount = it.usdAmount.toMoney(),
                )
            },
        previous =
            previous?.let {
                StatementPrevious(
                    from = it.from.toLocalDate(from),
                    to = it.to.toLocalDate(from),
                    expensesUsd = it.expensesUsd.toMoney(),
                    incomesUsd = it.incomesUsd.toMoney(),
                    expensesVariation = it.expensesVariation,
                    incomesVariation = it.incomesVariation,
                )
            },
        budget =
            budget?.let {
                StatementBudget(
                    monthly = it.monthly.toMoney(),
                    spent = it.spent.toMoney(),
                    percent = it.percent,
                    remaining = it.remaining.toMoney(),
                )
            },
        movements =
            movements.map {
                StatementMovement(
                    type =
                        if (it.type == "income") {
                            DashboardMovementType.INCOME
                        } else {
                            DashboardMovementType.EXPENSE
                        },
                    id = it.id,
                    date = it.date.toLocalDate(from),
                    description = it.description,
                    category = it.category.orEmpty(),
                    source = it.source,
                    currency = CurrencyCode.fromValue(it.currency) ?: CurrencyCode.USD,
                    amount = it.amount.toMoney(),
                    usdAmount = it.usdAmount.toMoney(),
                    runningUsd = it.runningUsd.toMoney(),
                )
            },
        movementsTruncated = movementsTruncated,
    )
}

private fun List<ReportMonthDto>.toDomainMonths(): List<ReportMonth> =
    (1..12).map { month ->
        val dto = firstOrNull { it.month == month }
        ReportMonth(
            month = month,
            usd = dto?.usd.toMoney(),
            usdt = dto?.usdt.toMoney(),
            byCurrency = dto?.byCurrency.toCurrencyMap(),
            variation = dto?.variation,
        )
    }

private fun DashboardCurrencyTotalsDto?.toCurrencyMap(): Map<CurrencyCode, Money> {
    val dto = this
    return CurrencyCode.entries.associateWith { code ->
        val raw =
            when (code) {
                CurrencyCode.USD -> dto?.usd
                CurrencyCode.VES -> dto?.ves
                CurrencyCode.USDT -> dto?.usdt
            }
        raw.toMoney()
    }
}

private fun BigDecimal?.toMoney(): Money = this?.let(Money::of) ?: Money.ZERO

private fun String?.toLocalDate(fallback: LocalDate): LocalDate = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: fallback

private fun LocalDate.daysUntilInclusive(to: LocalDate): Int = (daysUntil(to) + 1).coerceAtLeast(1)
