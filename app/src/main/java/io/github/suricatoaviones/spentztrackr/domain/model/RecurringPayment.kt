package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus

/**
 * Frecuencia de un pago recurrente — espejo de `App\Enums\Frequency` del backend.
 * [advance] replica el `modify('+N month')` de Carbon, que **desborda** al mes
 * siguiente si el día no existe (31 ene + 1 mes = 3 mar), no lo recorta.
 */
enum class RecurringFrequency(
    val value: String,
) {
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    QUARTERLY("quarterly"),
    YEARLY("yearly"),
    ;

    fun advance(date: LocalDate): LocalDate =
        when (this) {
            DAILY -> date.plus(1, DateTimeUnit.DAY)
            WEEKLY -> date.plus(7, DateTimeUnit.DAY)
            MONTHLY -> addMonthsPhpStyle(date, 1)
            QUARTERLY -> addMonthsPhpStyle(date, 3)
            YEARLY -> addMonthsPhpStyle(date, 12)
        }

    companion object {
        fun fromValue(value: String?): RecurringFrequency? = entries.firstOrNull { it.value == value }
    }
}

/** Carbon `modify('+N month')`: si el día no existe, desborda al mes siguiente. */
internal fun addMonthsPhpStyle(
    date: LocalDate,
    months: Int,
): LocalDate {
    val totalMonths = date.year * 12 + (date.monthNumber - 1) + months
    val year = totalMonths / 12
    val month = totalMonths % 12 + 1
    val lastDay = YearMonth(year, month).lastDay.day
    if (date.day <= lastDay) return LocalDate(year, month, date.day)
    return LocalDate(year, month, lastDay).plus(date.day - lastDay, DateTimeUnit.DAY)
}

/**
 * Pago recurrente — espejo de `recurring_payments` del backend.
 *
 * **No es un movimiento**: es un recordatorio. `markPaid` solo guarda la fecha
 * y adelanta el vencimiento; el gasto/ingreso se registra aparte (regla del
 * backend, `MarkRecurringPaymentPaidAction`).
 */
data class RecurringPayment(
    val id: Long,
    val name: String,
    val amount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate?,
    val usdAmount: Money,
    val usdtAmount: Money,
    val frequency: RecurringFrequency,
    val nextDueDate: LocalDate?,
    val lastPaidAt: LocalDate?,
    val categoryId: Long?,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String?,
) {
    fun isDue(today: LocalDate): Boolean = active && nextDueDate != null && nextDueDate <= today
}

data class RecurringPaymentDraft(
    val name: String,
    val amount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate? = null,
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val nextDueDate: LocalDate,
    val categoryId: Long? = null,
    val icon: String = "wallet",
    val color: String = "#10B981",
    val active: Boolean = true,
    val note: String? = null,
)
