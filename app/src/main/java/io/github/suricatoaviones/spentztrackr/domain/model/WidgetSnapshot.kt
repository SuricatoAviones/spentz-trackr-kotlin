package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import kotlinx.datetime.YearMonth

/**
 * Foto del mes y las tasas para los widgets (docs/12). Se escribe cuando la app
 * calcula el dashboard y la leen los widgets desde DataStore: **nunca** hay red
 * ni Room en `provideGlance`.
 *
 * Los montos son los equivalentes **congelados** del dashboard; el widget no
 * recalcula nada. `updatedAt` es el último refresco exitoso.
 */
data class WidgetSnapshot(
    val mode: AppMode? = null,
    val month: YearMonth? = null,
    val displayCurrency: DisplayCurrency = DisplayCurrency.USD,
    val expensesUsd: Money = Money.ZERO,
    val expensesUsdt: Money = Money.ZERO,
    val incomesUsd: Money = Money.ZERO,
    val incomesUsdt: Money = Money.ZERO,
    val globalBudget: Money? = null,
    val bcv: Rate? = null,
    val paralelo: Rate? = null,
    val ratesUpdatedAt: Long? = null,
    val ratesEstimated: Boolean = false,
    val hideAmounts: Boolean = false,
    val updatedAt: Long = 0L,
) {
    val hasDashboard: Boolean get() = month != null

    val netUsd: Money get() = incomesUsd - expensesUsd

    val netUsdt: Money get() = incomesUsdt - expensesUsdt

    /** Gasto del mes contra el presupuesto global, acotado a 0..1. */
    val budgetRatio: Float
        get() {
            val budget = globalBudget?.value ?: return 0f
            if (budget.signum() <= 0) return 0f
            return expensesUsd.value
                .divide(budget, 4, java.math.RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        }

    val budgetExceeded: Boolean
        get() {
            val budget = globalBudget ?: return false
            return expensesUsd > budget
        }

    /** Restante (puede ser negativo si se excedió). */
    val budgetRemaining: Money
        get() = (globalBudget ?: Money.ZERO) - expensesUsd
}
