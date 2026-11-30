package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.Money
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Aritmética del ciclo de una tarjeta — espejo de `CreditCardCycleService`:
 * días que no existen se recortan al último del mes; el siguiente corte es
 * estrictamente posterior a hoy; el vencimiento rueda al mes siguiente si el
 * día de pago es ≤ al de corte.
 */
object CreditCardCycle {
    fun onDay(
        year: Int,
        month: Int,
        day: Int,
    ): LocalDate {
        val lastDay = YearMonth(year, month).lastDay.day
        return LocalDate(year, month, day.coerceAtMost(lastDay))
    }

    fun lastCutDate(
        card: CreditCard,
        today: LocalDate,
    ): LocalDate {
        val candidate = onDay(today.year, today.monthNumber, card.cutDay)
        if (candidate <= today) return candidate
        val previous = today.plus(-1, DateTimeUnit.MONTH)
        return onDay(previous.year, previous.monthNumber, card.cutDay)
    }

    fun nextCutDate(
        card: CreditCard,
        today: LocalDate,
    ): LocalDate {
        val candidate = onDay(today.year, today.monthNumber, card.cutDay)
        if (candidate > today) return candidate
        val next = today.plus(1, DateTimeUnit.MONTH)
        return onDay(next.year, next.monthNumber, card.cutDay)
    }

    fun dueDateFor(
        card: CreditCard,
        cutDate: LocalDate,
    ): LocalDate =
        if (card.dueDay > card.cutDay) {
            onDay(cutDate.year, cutDate.monthNumber, card.dueDay)
        } else {
            val next = cutDate.plus(1, DateTimeUnit.MONTH)
            onDay(next.year, next.monthNumber, card.dueDay)
        }

    fun summary(
        card: CreditCard,
        charges: List<Expense>,
        today: LocalDate,
    ): CardSummary {
        val statement = card.statements.maxByOrNull { it.cutDate }
        val since = statement?.cutDate
        val chargesSince = charges.filter { since == null || it.spentAt > since }
        val paymentsSince = card.payments.filter { since == null || it.paidAt > since }

        val closing = statement?.closingBalance ?: Money.ZERO
        val chargesNative = sumNativeCharges(chargesSince, card)
        val paymentsNative = sumNativePayments(paymentsSince, card)
        val projected = (closing + chargesNative - paymentsNative).coerceAtLeastZero()

        val closingUsd = statement?.usdAmount ?: Money.ZERO
        val chargesUsd = chargesSince.fold(Money.ZERO) { acc, expense -> acc + expense.usdAmount }
        val paymentsUsd = paymentsSince.fold(Money.ZERO) { acc, payment -> acc + payment.usdAmount }

        val nextCut = nextCutDate(card, today)
        val limit = card.creditLimit
        val usage =
            if (limit.value.signum() <= 0) {
                0
            } else {
                projected.value
                    .multiply(BigDecimal(100))
                    .divide(limit.value, 0, RoundingMode.HALF_UP)
                    .toInt()
                    .coerceIn(0, 100)
            }

        return CardSummary(
            cycle =
                CardCycle(
                    lastCutDate = lastCutDate(card, today),
                    nextCutDate = nextCut,
                    nextDueDate = dueDateFor(card, nextCut),
                    daysToCut = today.daysUntil(nextCut).coerceAtLeast(0),
                ),
            balance =
                CardBalance(
                    closing = statement?.closingBalance,
                    chargesSinceCut = chargesNative,
                    paymentsSinceCut = paymentsNative,
                    projectedUsed = projected,
                    available = limit - projected,
                    usagePercent = usage,
                    isEstimate = chargesSince.isNotEmpty() || paymentsSince.isNotEmpty(),
                    foreignMovements =
                        chargesSince.count { it.currency != card.currency } +
                            paymentsSince.count { it.currency != card.currency },
                ),
            usdProjectedUsed = closingUsd + chargesUsd - paymentsUsd,
        )
    }

    private fun sumNativeCharges(
        expenses: List<Expense>,
        card: CreditCard,
    ): Money =
        expenses
            .filter { it.currency == card.currency }
            .fold(Money.ZERO) { acc, expense -> acc + expense.amount + (expense.commission ?: Money.ZERO) }

    private fun sumNativePayments(
        payments: List<CreditCardPayment>,
        card: CreditCard,
    ): Money =
        payments
            .filter { it.currency == card.currency }
            .fold(Money.ZERO) { acc, payment -> acc + payment.amount }

    private fun Money.coerceAtLeastZero(): Money = if (value.signum() < 0) Money.ZERO else this
}
