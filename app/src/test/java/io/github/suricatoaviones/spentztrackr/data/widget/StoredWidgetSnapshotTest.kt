package io.github.suricatoaviones.spentztrackr.data.widget

import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.DisplayCurrency
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import kotlinx.datetime.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Criterio de salida de la F10: el snapshot de widgets sobrevive el viaje a
 * DataStore (montos como texto canónico) y tolera datos viejos o corruptos.
 */
class StoredWidgetSnapshotTest {
    @Test
    fun `round trip conserva montos, tasas y privacidad`() {
        val snapshot =
            WidgetSnapshot(
                mode = AppMode.LOCAL,
                month = YearMonth(2026, 11),
                displayCurrency = DisplayCurrency.USDT,
                expensesUsd = Money.parse("175.50"),
                expensesUsdt = Money.parse("175.50"),
                incomesUsd = Money.parse("500.00"),
                incomesUsdt = Money.parse("500.00"),
                globalBudget = Money.parse("600.00"),
                bcv = Rate.parse("36.5000"),
                paralelo = Rate.parse("42.2500"),
                ratesUpdatedAt = 1_700_000_000_000,
                ratesEstimated = true,
                hideAmounts = true,
                updatedAt = 1_700_000_100_000,
            )

        val restored = StoredWidgetSnapshot.from(snapshot).toDomain()

        assertEquals(snapshot, restored)
    }

    @Test
    fun `tolera json incompleto y mes invalido`() {
        val stored = StoredWidgetSnapshot(month = "no-es-un-mes", bcv = "0")

        val snapshot = stored.toDomain()

        assertNull(snapshot.month)
        assertNull(snapshot.bcv)
        assertNull(snapshot.mode)
        assertEquals(Money.ZERO, snapshot.expensesUsd)
        assertEquals(DisplayCurrency.USD, snapshot.displayCurrency)
    }

    @Test
    fun `calcula ratio restante y excedido del presupuesto`() {
        val under =
            WidgetSnapshot(
                expensesUsd = Money.parse("175.00"),
                globalBudget = Money.parse("500.00"),
            )
        assertEquals(0.35f, under.budgetRatio, 0.0001f)
        assertEquals("325.00", under.budgetRemaining.toCanonicalString())
        assertEquals(false, under.budgetExceeded)

        val over =
            WidgetSnapshot(
                expensesUsd = Money.parse("550.00"),
                globalBudget = Money.parse("500.00"),
            )
        assertEquals(1f, over.budgetRatio, 0.0001f)
        assertEquals("-50.00", over.budgetRemaining.toCanonicalString())
        assertEquals(true, over.budgetExceeded)
    }
}
