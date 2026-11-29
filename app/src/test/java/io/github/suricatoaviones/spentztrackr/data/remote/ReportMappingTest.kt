package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AnnualReportDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ApiEnvelope
import io.github.suricatoaviones.spentztrackr.data.remote.dto.StatementDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shape real de `GET /reports` y `GET /reports/statement` del backend
 * (`ReportController` + `AccountStatementService`, nov 2026).
 */
class ReportMappingTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    @Test
    fun `mapea el informe anual con meses faltantes y byCurrency`() {
        val report = json.decodeFromString<ApiEnvelope<AnnualReportDto>>(ANNUAL).data!!.toDomain(2026)

        assertEquals(2026, report.year)
        assertEquals(listOf(2026, 2025), report.years)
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
            "280.00",
            report.expenses.months[0]
                .byCurrency[CurrencyCode.VES]
                ?.toCanonicalString(),
        )
        assertEquals(100.0, report.expenses.months[0].variation ?: 0.0, 0.01)
        assertEquals(
            "0.00",
            report.expenses.months[1]
                .usd
                .toCanonicalString(),
        )
        assertEquals("Comida", report.expenseCategories.single().name)
        assertEquals("Efectivo", report.sources.single().name)
    }

    @Test
    fun `mapea el estado de cuenta con neto acumulado y presupuesto`() {
        val statement =
            json
                .decodeFromString<ApiEnvelope<StatementDto>>(STATEMENT)
                .data!!
                .toDomain(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"))

        assertEquals(LocalDate.parse("2026-11-01"), statement.from)
        assertEquals(LocalDate.parse("2026-11-30"), statement.to)
        assertEquals(30, statement.days)
        assertEquals("30.00", statement.totals.expensesUsd.toCanonicalString())
        assertEquals("100.00", statement.totals.incomesUsd.toCanonicalString())
        assertEquals("70.00", statement.totals.netUsd.toCanonicalString())
        assertEquals(70.0, statement.totals.savingsRate ?: 0.0, 0.01)
        assertEquals("280.00", statement.expensesByCurrency[CurrencyCode.VES]?.toCanonicalString())
        assertEquals("470.00", statement.budget?.remaining?.toCanonicalString())
        assertEquals("99.00", statement.previous?.expensesUsd?.toCanonicalString())
        assertEquals(
            "20.00",
            statement.largestExpenses
                .single()
                .usdAmount
                .toCanonicalString(),
        )

        assertEquals(2, statement.movements.size)
        assertEquals(DashboardMovementType.INCOME, statement.movements[0].type)
        assertEquals("100.00", statement.movements[0].runningUsd.toCanonicalString())
        assertEquals("90.00", statement.movements[1].runningUsd.toCanonicalString())
        assertTrue(statement.movementsTruncated)
    }

    private companion object {
        const val ANNUAL = """
        {
          "success": true,
          "data": {
            "year": 2026,
            "years": [2026, 2025],
            "annual": {"usd": 25.5, "usdt": 25.5},
            "incomeAnnual": {"usd": 100, "usdt": 100},
            "net": {"usd": 74.5, "usdt": 74.5},
            "showIncomes": true,
            "showExpenses": true,
            "months": [
              {"month": 1, "usd": 20.5, "usdt": 20.5, "byCurrency": {"usd": 10, "ves": 280, "usdt": 0}, "variation": 100.0}
            ],
            "incomeMonths": [
              {"month": 1, "usd": 100, "usdt": 100, "byCurrency": {"usd": 100, "ves": 0, "usdt": 0}, "variation": 0.0}
            ],
            "categories": [
              {"name": "Comida", "color": "#FF8800", "icon": "coffee", "total": 20.5, "percent": 100.0}
            ],
            "incomeCategories": [],
            "sources": [
              {"name": "Efectivo", "color": "#333333", "icon": "wallet", "total": 20.5, "percent": 100.0}
            ]
          }
        }
        """

        const val STATEMENT = """
        {
          "success": true,
          "data": {
            "period": {"from": "2026-11-01", "to": "2026-11-30", "days": 30},
            "tracking": {"expenses": true, "incomes": true},
            "totals": {
              "incomes": {"usd": 100, "usdt": 100, "count": 1},
              "expenses": {"usd": 30, "usdt": 30, "count": 2, "commissions_ves": 0},
              "net": {"usd": 70, "usdt": 70},
              "savings_rate": 70.0,
              "daily_average_expense_usd": 1.0
            },
            "by_currency": {
              "expenses": {"usd": 10, "ves": 280, "usdt": 0},
              "incomes": {"usd": 100, "ves": 0, "usdt": 0}
            },
            "expense_categories": [
              {"id": 1, "name": "Comida", "color": "#FF8800", "icon": "coffee", "total_usd": 30, "count": 2, "percent": 100.0}
            ],
            "income_categories": [],
            "sources": [],
            "largest_expenses": [
              {"id": 2, "date": "2026-11-06", "description": "Cena", "category": "Comida", "usd_amount": 20}
            ],
            "previous": {
              "from": "2026-10-02", "to": "2026-10-31",
              "expenses_usd": 99, "incomes_usd": 0,
              "expenses_variation": -69.7, "incomes_variation": null
            },
            "budget": {"monthly": 500, "spent": 30, "percent": 6.0, "remaining": 470},
            "movements": [
              {"type": "income", "id": 7, "date": "2026-11-05", "description": "Salario", "category": "Salario", "source": null, "currency": "usd", "amount": 100, "usd_amount": 100, "running_usd": 100},
              {"type": "expense", "id": 1, "date": "2026-11-05", "description": "Almuerzo", "category": "Comida", "source": "Efectivo", "currency": "usd", "amount": 10, "usd_amount": 10, "running_usd": 90}
            ],
            "movements_truncated": true
          }
        }
        """
    }
}
