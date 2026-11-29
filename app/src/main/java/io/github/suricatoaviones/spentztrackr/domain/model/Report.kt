package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import kotlinx.datetime.LocalDate

/**
 * Reporte anual (docs/08 F8): espejo de `GET /api/v1/reports` del backend.
 *
 * Todos los totales se calculan sobre los equivalentes **congelados**
 * (`usd_amount`/`usdt_amount`), nunca con la tasa de hoy (ADR-001). La UI usa
 * el mismo modelo en modo local y remoto.
 */
data class AnnualReport(
    val year: Int,
    val years: List<Int>,
    val showExpenses: Boolean,
    val showIncomes: Boolean,
    val expenses: AnnualReportSide,
    val incomes: AnnualReportSide,
    val netUsd: Money,
    val netUsdt: Money,
    val expenseCategories: List<ReportCategory>,
    val incomeCategories: List<ReportCategory>,
    val sources: List<ReportSource>,
) {
    val isEmpty: Boolean
        get() = expenses.isEmpty && incomes.isEmpty
}

data class AnnualReportSide(
    val annualUsd: Money = Money.ZERO,
    val annualUsdt: Money = Money.ZERO,
    val months: List<ReportMonth> = emptyList(),
) {
    val isEmpty: Boolean get() = months.all { it.isEmpty }
}

data class ReportMonth(
    /** Mes 1..12. */
    val month: Int,
    val usd: Money = Money.ZERO,
    val usdt: Money = Money.ZERO,
    val byCurrency: Map<CurrencyCode, Money> = CurrencyCode.entries.associateWith { Money.ZERO },
    /** Variación porcentual contra el mes anterior; null si no hay base. */
    val variation: Double? = null,
) {
    val isEmpty: Boolean get() = usd == Money.ZERO && usdt == Money.ZERO
}

data class ReportCategory(
    val id: Long? = null,
    val name: String,
    val color: String = "",
    val icon: String = "",
    val totalUsd: Money = Money.ZERO,
    val count: Int = 0,
    val percent: Double = 0.0,
)

data class ReportSource(
    val id: Long? = null,
    val name: String,
    val color: String = "",
    val icon: String = "",
    val totalUsd: Money = Money.ZERO,
    val count: Int = 0,
    val percent: Double = 0.0,
)

/**
 * Estado de cuenta de un periodo (docs/08 F8): espejo de
 * `GET /api/v1/reports/statement` y del `AccountStatementService` del backend.
 *
 * No hay saldo de apertura: `runningUsd` es el neto acumulado **dentro del
 * periodo**, no un saldo bancario (ADR-012 del backend).
 */
data class AccountStatement(
    val from: LocalDate,
    val to: LocalDate,
    val days: Int,
    val trackingExpenses: Boolean,
    val trackingIncomes: Boolean,
    val totals: StatementTotals,
    val expensesByCurrency: Map<CurrencyCode, Money>,
    val incomesByCurrency: Map<CurrencyCode, Money>,
    val expenseCategories: List<ReportCategory> = emptyList(),
    val incomeCategories: List<ReportCategory> = emptyList(),
    val sources: List<ReportSource> = emptyList(),
    val largestExpenses: List<LargestExpense> = emptyList(),
    val previous: StatementPrevious? = null,
    val budget: StatementBudget? = null,
    val movements: List<StatementMovement> = emptyList(),
    val movementsTruncated: Boolean = false,
) {
    val isEmpty: Boolean get() = movements.isEmpty()
}

data class StatementTotals(
    val incomesUsd: Money = Money.ZERO,
    val incomesUsdt: Money = Money.ZERO,
    val incomesCount: Int = 0,
    val expensesUsd: Money = Money.ZERO,
    val expensesUsdt: Money = Money.ZERO,
    val expensesCount: Int = 0,
    val commissionsVes: Money = Money.ZERO,
    val netUsd: Money = Money.ZERO,
    val netUsdt: Money = Money.ZERO,
    /** (ingresos − gastos) / ingresos × 100; null si no hay ingresos. */
    val savingsRate: Double? = null,
    val dailyAverageExpenseUsd: Money = Money.ZERO,
)

data class StatementPrevious(
    val from: LocalDate,
    val to: LocalDate,
    val expensesUsd: Money = Money.ZERO,
    val incomesUsd: Money = Money.ZERO,
    val expensesVariation: Double? = null,
    val incomesVariation: Double? = null,
)

data class StatementBudget(
    val monthly: Money,
    val spent: Money,
    val percent: Double,
    val remaining: Money,
) {
    val exceeded: Boolean get() = remaining.value.signum() < 0
}

data class LargestExpense(
    val id: Long,
    val date: LocalDate,
    val description: String,
    val category: String,
    val usdAmount: Money,
)

data class StatementMovement(
    val type: DashboardMovementType,
    val id: Long,
    val date: LocalDate,
    val description: String,
    val category: String,
    val source: String?,
    val currency: CurrencyCode,
    /** Monto original; en gastos VES incluye la comisión, como el backend. */
    val amount: Money,
    val usdAmount: Money,
    val runningUsd: Money,
)
