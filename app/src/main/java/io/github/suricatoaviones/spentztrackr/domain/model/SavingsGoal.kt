package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import kotlinx.datetime.LocalDate
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Meta de ahorro — espejo de `savings_goals` del backend. El objetivo se congela
 * en USD al escribir; el progreso sale de la suma de aportes congelados.
 */
data class SavingsGoal(
    val id: Long,
    val name: String,
    val targetAmount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate?,
    val targetUsdAmount: Money,
    val icon: String,
    val color: String,
    val deadline: LocalDate?,
    val note: String?,
    val contributions: List<SavingsContribution> = emptyList(),
) {
    val savedUsd: Money
        get() = contributions.fold(Money.ZERO) { acc, contribution -> acc + contribution.usdAmount }

    /** 0..100, redondeado como el presenter del backend. */
    val percent: Int
        get() {
            if (targetUsdAmount.value.signum() <= 0) return 0
            val value =
                savedUsd.value
                    .multiply(BigDecimal(100))
                    .divide(targetUsdAmount.value, 0, RoundingMode.HALF_UP)
                    .toInt()
            return value.coerceIn(0, 100)
        }

    val achieved: Boolean get() = savedUsd >= targetUsdAmount
}

data class SavingsContribution(
    val id: Long,
    val amount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate?,
    val usdAmount: Money,
    val usdtAmount: Money,
    val incomeId: Long?,
    val contributedAt: LocalDate,
    val note: String?,
)

data class SavingsGoalDraft(
    val name: String,
    val targetAmount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate? = null,
    val icon: String = "wallet",
    val color: String = "#10B981",
    val deadline: LocalDate? = null,
    val note: String? = null,
)

data class SavingsContributionDraft(
    val amount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate? = null,
    val incomeId: Long? = null,
    val contributedAt: LocalDate,
    val note: String? = null,
)
