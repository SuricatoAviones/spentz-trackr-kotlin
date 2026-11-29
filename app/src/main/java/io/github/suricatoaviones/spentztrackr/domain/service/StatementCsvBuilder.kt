package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import java.math.RoundingMode

/**
 * CSV del estado de cuenta (docs/08 F8), espejo de
 * `StatementController@export` del backend:
 *
 * - BOM UTF-8 para que Excel abra bien los acentos.
 * - Columnas `fecha,tipo,descripcion,categoria,origen,moneda,monto,
 *   equivalente_usd,neto_acumulado_usd`.
 * - Montos con coma decimal y punto de miles, como `number_format(..., 2, ',', '.')`.
 * - Protección contra inyección de fórmulas en celdas de texto (`= + - @`).
 */
object StatementCsvBuilder {
    private const val BOM = "\uFEFF"
    private const val DELIMITER = ','
    private const val NEW_LINE = "\n"

    fun build(
        statement: AccountStatement,
        incomeLabel: String,
        expenseLabel: String,
    ): String {
        val out = StringBuilder()
        out.append(BOM)
        out.append(
            row(
                listOf(
                    "fecha",
                    "tipo",
                    "descripcion",
                    "categoria",
                    "origen",
                    "moneda",
                    "monto",
                    "equivalente_usd",
                    "neto_acumulado_usd",
                ),
            ),
        )

        statement.movements.forEach { movement ->
            out.append(
                row(
                    listOf(
                        movement.date.toString(),
                        if (movement.type == DashboardMovementType.INCOME) incomeLabel else expenseLabel,
                        safeText(movement.description),
                        safeText(movement.category),
                        safeText(movement.source.orEmpty()),
                        movement.currency.value,
                        amount(movement.amount),
                        amount(movement.usdAmount),
                        amount(movement.runningUsd),
                    ),
                ),
            )
        }

        return out.toString()
    }

    private fun row(cells: List<String>): String = cells.joinToString(DELIMITER.toString()) { escape(it) } + NEW_LINE

    /** Escapa comillas, delimitadores y saltos de línea según RFC 4180. */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == DELIMITER || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    /** Evita que una celda de texto se evalúe como fórmula al abrir el CSV. */
    private fun safeText(value: String): String {
        if (value.isEmpty()) return value
        return if (value.first() in FORMULA_PREFIXES) "'$value" else value
    }

    /** 1234.5 -> "1.234,50" (mismo formato que el backend). */
    private fun amount(money: Money): String {
        val plain = money.value.setScale(Money.SCALE, RoundingMode.HALF_UP).toPlainString()
        val negative = plain.startsWith("-")
        val unsigned = plain.removePrefix("-")
        val parts = unsigned.split('.')
        val grouped =
            parts[0]
                .reversed()
                .chunked(3)
                .joinToString(".")
                .reversed()
        val decimals = parts.getOrElse(1) { "00" }
        return (if (negative) "-" else "") + grouped + "," + decimals
    }

    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
