package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.model.TrackingType
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Criterio de salida de la Fase 8: el informe anual y el estado de cuenta
 * reproducen los cálculos del backend sobre los equivalentes congelados
 * (totales, variaciones, neto acumulado y comparativa del periodo anterior).
 */
class ReportAggregatorTest {
    private val aggregator = ReportAggregator()
    private val expenseCategory =
        Category(
            id = 1L,
            name = "Comida",
            icon = "coffee",
            color = "#FF8800",
            type = CategoryType.EXPENSE,
            budget = null,
            isSystem = false,
        )
    private val incomeCategory =
        Category(
            id = 10L,
            name = "Salario",
            icon = "wallet",
            color = "#00AA55",
            type = CategoryType.INCOME,
            budget = null,
            isSystem = false,
        )
    private val source = PaymentSource(id = 5L, name = "Efectivo", icon = "wallet", color = "#333333", isSystem = false)

    @Test
    fun `el informe anual agrega meses, variacion y desgloses`() {
        val expenses =
            listOf(
                expense(id = 1, usd = "10.00", date = LocalDate.parse("2026-01-10")),
                expense(id = 2, usd = "10.50", date = LocalDate.parse("2026-01-20"), currency = CurrencyCode.VES),
                expense(id = 3, usd = "5.00", date = LocalDate.parse("2026-12-01")),
            )
        val incomes = listOf(income(id = 7, usd = "100.00", date = LocalDate.parse("2026-01-05")))

        val report =
            aggregator.annual(
                year = 2026,
                expenses = expenses,
                incomes = incomes,
                categories = listOf(expenseCategory, incomeCategory),
                sources = listOf(source),
                years = listOf(2026),
                trackingType = TrackingType.BOTH,
            )

        assertEquals("25.50", report.expenses.annualUsd.toCanonicalString())
        assertEquals("100.00", report.incomes.annualUsd.toCanonicalString())
        assertEquals("74.50", report.netUsd.toCanonicalString())
        assertEquals(12, report.expenses.months.size)
        assertEquals(
            "20.50",
            report.expenses.months[0]
                .usd
                .toCanonicalString(),
        )
        assertEquals(
            "5.00",
            report.expenses.months[11]
                .usd
                .toCanonicalString(),
        )
        assertEquals(100.0, report.expenses.months[0].variation ?: 0.0, 0.01)
        assertEquals(-100.0, report.expenses.months[1].variation ?: 0.0, 0.01)

        val category = report.expenseCategories.single()
        assertEquals("Comida", category.name)
        assertEquals("25.50", category.totalUsd.toCanonicalString())
        assertEquals(100.0, category.percent, 0.01)
        assertEquals("Efectivo", report.sources.single().name)
    }

    @Test
    fun `solo ingresos oculta el lado de gastos`() {
        val report =
            aggregator.annual(
                year = 2026,
                expenses = listOf(expense(id = 1, usd = "10.00", date = LocalDate.parse("2026-01-10"))),
                incomes = listOf(income(id = 7, usd = "100.00", date = LocalDate.parse("2026-01-05"))),
                categories = listOf(expenseCategory, incomeCategory),
                sources = listOf(source),
                years = listOf(2026),
                trackingType = TrackingType.INCOME,
            )

        assertTrue(!report.showExpenses)
        assertTrue(report.showIncomes)
        assertEquals("0.00", report.expenses.annualUsd.toCanonicalString())
        assertEquals("100.00", report.incomes.annualUsd.toCanonicalString())
        assertTrue(report.expenseCategories.isEmpty())
    }

    @Test
    fun `el estado de cuenta ordena movimientos y acumula el neto`() {
        val statement =
            aggregator.statement(
                from = LocalDate.parse("2026-11-01"),
                to = LocalDate.parse("2026-11-30"),
                expenses =
                    listOf(
                        expense(id = 1, usd = "10.00", date = LocalDate.parse("2026-11-05")),
                        expense(id = 2, usd = "20.00", date = LocalDate.parse("2026-11-06")),
                        expense(id = 3, usd = "99.00", date = LocalDate.parse("2026-10-31")),
                    ),
                incomes = listOf(income(id = 7, usd = "100.00", date = LocalDate.parse("2026-11-05"))),
                categories = listOf(expenseCategory, incomeCategory),
                sources = listOf(source),
                monthlyBudget = Money.parse("500.00"),
            )

        assertEquals(30, statement.days)
        assertEquals("30.00", statement.totals.expensesUsd.toCanonicalString())
        assertEquals("100.00", statement.totals.incomesUsd.toCanonicalString())
        assertEquals("70.00", statement.totals.netUsd.toCanonicalString())
        assertEquals(70.0, statement.totals.savingsRate ?: 0.0, 0.01)
        assertEquals("1.00", statement.totals.dailyAverageExpenseUsd.toCanonicalString())

        assertEquals(3, statement.movements.size)
        assertEquals(DashboardMovementType.INCOME, statement.movements[0].type)
        assertEquals("100.00", statement.movements[0].runningUsd.toCanonicalString())
        assertEquals("90.00", statement.movements[1].runningUsd.toCanonicalString())
        assertEquals("70.00", statement.movements[2].runningUsd.toCanonicalString())

        assertEquals(
            "20.00",
            statement.largestExpenses
                .first()
                .usdAmount
                .toCanonicalString(),
        )
        assertEquals("99.00", statement.previous?.expensesUsd?.toCanonicalString())
        assertEquals(-69.7, statement.previous?.expensesVariation ?: 0.0, 0.01)

        val budget = statement.budget
        assertEquals("500.00", budget?.monthly?.toCanonicalString())
        assertEquals("30.00", budget?.spent?.toCanonicalString())
        assertEquals(6.0, budget?.percent ?: 0.0, 0.01)
        assertEquals("470.00", budget?.remaining?.toCanonicalString())
    }

    @Test
    fun `sin ingresos no hay tasa de ahorro`() {
        val statement =
            aggregator.statement(
                from = LocalDate.parse("2026-11-01"),
                to = LocalDate.parse("2026-11-30"),
                expenses = listOf(expense(id = 1, usd = "10.00", date = LocalDate.parse("2026-11-05"))),
                incomes = emptyList(),
                categories = listOf(expenseCategory),
                sources = listOf(source),
                monthlyBudget = null,
            )

        assertNull(statement.totals.savingsRate)
        assertNull(statement.budget)
        assertNull(statement.previous?.expensesVariation)
    }

    private fun expense(
        id: Long,
        usd: String,
        date: LocalDate,
        currency: CurrencyCode = CurrencyCode.USD,
    ) = Expense(
        id = id,
        categoryId = 1L,
        paymentSourceId = 5L,
        currency = currency,
        paymentMethod = null,
        commission = null,
        amount = Money.parse(usd),
        exchangeRate = if (currency == CurrencyCode.VES) Rate.parse("28.0000") else null,
        rateProvider = null,
        usdAmount = Money.parse(usd),
        usdtAmount = Money.parse(usd),
        description = "Gasto $id",
        note = null,
        spentAt = date,
    )

    private fun income(
        id: Long,
        usd: String,
        date: LocalDate,
    ) = Income(
        id = id,
        categoryId = 10L,
        currency = CurrencyCode.USD,
        amount = Money.parse(usd),
        exchangeRate = null,
        rateProvider = null,
        usdAmount = Money.parse(usd),
        usdtAmount = Money.parse(usd),
        description = "Ingreso $id",
        note = null,
        receivedAt = date,
    )
}
