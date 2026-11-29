package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.Money
import java.math.BigDecimal

/**
 * Umbrales de aviso del presupuesto global (F10b): 80 % y 100 %. Se avisa al
 * **cruzar** cada umbral, no en cada refresco; el estado se guarda por mes.
 * La comparación es exacta (sin redondear el porcentaje) para no avisar antes
 * de tiempo en montos como 399.99/500.
 */
object BudgetAlertPolicy {
    const val WARNING = 80
    const val EXCEEDED = 100

    /** 0, 80 o 100; null si no hay presupuesto positivo. */
    fun level(
        spent: Money,
        budget: Money?,
    ): Int? {
        if (budget == null || budget.value.signum() <= 0) return null
        return when {
            spent >= budget -> EXCEEDED
            spent.value.multiply(HUNDRED) >= budget.value.multiply(BigDecimal(WARNING)) -> WARNING
            else -> 0
        }
    }

    fun shouldNotify(
        level: Int,
        previousLevel: Int,
    ): Boolean = level > previousLevel

    private val HUNDRED: BigDecimal = BigDecimal(100)
}
