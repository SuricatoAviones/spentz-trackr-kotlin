package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progreso y cumplimiento de metas: suma de aportes congelados (F11). */
class SavingsGoalTest {
    private fun goal(vararg usd: String) =
        SavingsGoal(
            id = 1,
            name = "Viaje",
            targetAmount = Money.parse("500.00"),
            currency = CurrencyCode.USD,
            exchangeRate = null,
            targetUsdAmount = Money.parse("500.00"),
            icon = "plane",
            color = "#3B82F6",
            deadline = null,
            note = null,
            contributions =
                usd.mapIndexed { index, amount ->
                    SavingsContribution(
                        id = index.toLong() + 1,
                        amount = Money.parse(amount),
                        currency = CurrencyCode.USD,
                        exchangeRate = null,
                        usdAmount = Money.parse(amount),
                        usdtAmount = Money.parse(amount),
                        incomeId = null,
                        contributedAt = LocalDate.parse("2026-11-28"),
                        note = null,
                    )
                },
        )

    @Test
    fun `suma aportes y calcula porcentaje redondeado`() {
        val half = goal("100.00", "150.00")
        assertEquals("250.00", half.savedUsd.toCanonicalString())
        assertEquals(50, half.percent)
        assertFalse(half.achieved)

        val third = goal("166.67")
        assertEquals(33, third.percent)
    }

    @Test
    fun `se cumple al llegar o superar el objetivo`() {
        assertTrue(goal("500.00").achieved)
        assertTrue(goal("450.00", "100.00").achieved)
        assertEquals(100, goal("450.00", "100.00").percent)
    }

    @Test
    fun `sin aportes queda en cero`() {
        val empty = goal()
        assertEquals("0.00", empty.savedUsd.toCanonicalString())
        assertEquals(0, empty.percent)
        assertFalse(empty.achieved)
    }
}
