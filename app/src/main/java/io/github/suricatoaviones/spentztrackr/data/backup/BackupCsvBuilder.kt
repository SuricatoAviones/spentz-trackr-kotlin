package io.github.suricatoaviones.spentztrackr.data.backup

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.DashboardMovementType
import io.github.suricatoaviones.spentztrackr.domain.model.StatementMovement
import io.github.suricatoaviones.spentztrackr.domain.model.StatementTotals
import io.github.suricatoaviones.spentztrackr.domain.service.StatementCsvBuilder
import kotlinx.datetime.LocalDate

/**
 * CSV legible dentro del ZIP. Reutiliza el mismo formato del estado de cuenta
 * (BOM UTF-8, RFC 4180 y protección contra fórmulas) para que se abra en
 * Excel/LibreOffice sin pasos extra.
 */
object BackupCsvBuilder {
    fun build(backup: BackupData): String {
        val categories = backup.categories.associateBy { it.id }
        val sources = backup.sources.associateBy { it.id }
        val movements = mutableListOf<StatementMovement>()

        backup.expenses.forEach { expense ->
            val amount =
                Money
                    .parseOrNull(expense.amount)
                    ?.let { base -> base + (expense.commission?.let(Money::parseOrNull) ?: Money.ZERO) }
                    ?: Money.ZERO
            movements +=
                StatementMovement(
                    type = DashboardMovementType.EXPENSE,
                    id = expense.id,
                    date = LocalDate.parse(expense.spentAt),
                    description = expense.description,
                    category = categories[expense.categoryId]?.name.orEmpty(),
                    source = sources[expense.paymentSourceId]?.name,
                    currency = CurrencyCode.fromValue(expense.currency) ?: CurrencyCode.VES,
                    amount = amount,
                    usdAmount = Money.parseOrNull(expense.usdAmount) ?: Money.ZERO,
                    runningUsd = Money.ZERO,
                )
        }
        backup.incomes.forEach { income ->
            movements +=
                StatementMovement(
                    type = DashboardMovementType.INCOME,
                    id = income.id,
                    date = LocalDate.parse(income.receivedAt),
                    description = income.description,
                    category = categories[income.categoryId]?.name.orEmpty(),
                    source = null,
                    currency = CurrencyCode.fromValue(income.currency) ?: CurrencyCode.VES,
                    amount = Money.parseOrNull(income.amount) ?: Money.ZERO,
                    usdAmount = Money.parseOrNull(income.usdAmount) ?: Money.ZERO,
                    runningUsd = Money.ZERO,
                )
        }

        var running = Money.ZERO
        val ordered =
            movements
                .sortedWith(compareBy({ it.date }, { if (it.type == DashboardMovementType.INCOME) 0 else 1 }, { it.id }))
                .map { movement ->
                    running += movement.usdAmount
                    movement.copy(runningUsd = running)
                }
        val from = ordered.minOfOrNull { it.date } ?: LocalDate(1970, 1, 1)
        val to = ordered.maxOfOrNull { it.date } ?: from
        val statement =
            AccountStatement(
                from = from,
                to = to,
                days = 1,
                trackingExpenses = true,
                trackingIncomes = true,
                totals = StatementTotals(),
                expensesByCurrency = emptyMap(),
                incomesByCurrency = emptyMap(),
                movements = ordered,
            )
        return StatementCsvBuilder.build(statement, "Ingreso", "Gasto")
    }
}
