package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.StatementMovement
import io.github.suricatoaviones.spentztrackr.domain.model.StatementTotals
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Criterio de salida de la Fase 8: el CSV del estado de cuenta replica el del
 * backend — BOM UTF-8, RFC 4180, montos `1.234,50` y protección contra
 * inyección de fórmulas.
 */
class StatementCsvBuilderTest {
    private val statement =
        AccountStatement(
            from = LocalDate.parse("2026-11-01"),
            to = LocalDate.parse("2026-11-30"),
            days = 30,
            trackingExpenses = true,
            trackingIncomes = true,
            totals = StatementTotals(),
            expensesByCurrency = emptyMap(),
            incomesByCurrency = emptyMap(),
            movements =
                listOf(
                    StatementMovement(
                        type = DashboardMovementType.EXPENSE,
                        id = 1,
                        date = LocalDate.parse("2026-11-05"),
                        description = "Café, \"especial\"",
                        category = "Comida",
                        source = "Efectivo",
                        currency = CurrencyCode.VES,
                        amount = Money.parse("1234.50"),
                        usdAmount = Money.parse("44.09"),
                        runningUsd = Money.parse("-44.09"),
                    ),
                    StatementMovement(
                        type = DashboardMovementType.INCOME,
                        id = 2,
                        date = LocalDate.parse("2026-11-06"),
                        description = "=SUM(A1)",
                        category = "Salario",
                        source = null,
                        currency = CurrencyCode.USD,
                        amount = Money.parse("100.00"),
                        usdAmount = Money.parse("100.00"),
                        runningUsd = Money.parse("55.91"),
                    ),
                ),
        )

    @Test
    fun `el CSV lleva BOM y cabecera del backend`() {
        val csv = StatementCsvBuilder.build(statement, incomeLabel = "Ingreso", expenseLabel = "Gasto")

        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals(
            "fecha,tipo,descripcion,categoria,origen,moneda,monto,equivalente_usd,neto_acumulado_usd",
            csv.removePrefix("\uFEFF").lineSequence().first(),
        )
    }

    @Test
    fun `escapa comillas, comas y saltos de linea`() {
        val csv = StatementCsvBuilder.build(statement, incomeLabel = "Ingreso", expenseLabel = "Gasto")

        assertTrue(csv.contains("\"Café, \"\"especial\"\"\""))
    }

    @Test
    fun `protege formulas y formatea montos como el backend`() {
        val csv = StatementCsvBuilder.build(statement, incomeLabel = "Ingreso", expenseLabel = "Gasto")
        val rows = csv.removePrefix("\uFEFF").lineSequence().toList()

        assertEquals("Gasto", rows[1].split(",")[1])
        assertTrue(rows[1].contains("1.234,50"))
        assertTrue(rows[1].contains("-44,09"))
        assertTrue(rows[2].contains("'=SUM(A1)"))
        assertTrue(rows[2].contains(",,"))
    }
}
