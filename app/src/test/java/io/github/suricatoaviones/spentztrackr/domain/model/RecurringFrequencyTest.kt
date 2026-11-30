package io.github.suricatoaviones.spentztrackr.domain.model

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regla del backend (`Frequency::advance`): Carbon `modify('+N month')`
 * **desborda** al mes siguiente si el día no existe; no recorta al último día.
 */
class RecurringFrequencyTest {
    @Test
    fun `diario y semanal avanzan dias`() {
        assertEquals(LocalDate.parse("2026-11-29"), RecurringFrequency.DAILY.advance(LocalDate.parse("2026-11-28")))
        assertEquals(LocalDate.parse("2026-12-05"), RecurringFrequency.WEEKLY.advance(LocalDate.parse("2026-11-28")))
    }

    @Test
    fun `mensual normal y con desborde tipo Carbon`() {
        assertEquals(LocalDate.parse("2026-02-15"), RecurringFrequency.MONTHLY.advance(LocalDate.parse("2026-01-15")))
        // 31 ene + 1 mes = 3 mar (febrero 2026 tiene 28 días).
        assertEquals(LocalDate.parse("2026-03-03"), RecurringFrequency.MONTHLY.advance(LocalDate.parse("2026-01-31")))
    }

    @Test
    fun `trimestral y anual con desborde`() {
        assertEquals(LocalDate.parse("2026-03-02"), RecurringFrequency.QUARTERLY.advance(LocalDate.parse("2025-11-30")))
        assertEquals(LocalDate.parse("2025-03-01"), RecurringFrequency.YEARLY.advance(LocalDate.parse("2024-02-29")))
    }

    @Test
    fun `vencido exige activo y fecha no futura`() {
        val base =
            RecurringPayment(
                id = 1,
                name = "Alquiler",
                amount =
                    io.github.suricatoaviones.spentztrackr.core.money.Money
                        .parse("100.00"),
                currency = io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode.USD,
                exchangeRate = null,
                usdAmount =
                    io.github.suricatoaviones.spentztrackr.core.money.Money
                        .parse("100.00"),
                usdtAmount =
                    io.github.suricatoaviones.spentztrackr.core.money.Money
                        .parse("100.00"),
                frequency = RecurringFrequency.MONTHLY,
                nextDueDate = LocalDate.parse("2026-11-28"),
                lastPaidAt = null,
                categoryId = null,
                icon = "wallet",
                color = "#10B981",
                active = true,
                note = null,
            )
        val today = LocalDate.parse("2026-11-28")

        assertTrue(base.isDue(today))
        assertFalse(base.copy(active = false).isDue(today))
        assertFalse(base.copy(nextDueDate = LocalDate.parse("2026-12-01")).isDue(today))
    }
}
