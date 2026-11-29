package io.github.suricatoaviones.spentztrackr.widget

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.DisplayCurrency
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Formateo de widgets: moneda display, montos ocultos y tasas (docs/12). */
class WidgetFormatTest {
    private val snapshot = WidgetSnapshot()

    @Test
    fun `la moneda display decide cual monto va primero`() {
        val usd = Money.parse("12.50")
        val usdt = Money.parse("12.50")

        assertEquals(
            MoneyFormat.withCurrency(usd, CurrencyCode.USD),
            WidgetFormat.primaryAmount(snapshot, usd, usdt),
        )
        assertEquals(
            MoneyFormat.withCurrency(usdt, CurrencyCode.USDT),
            WidgetFormat.primaryAmount(snapshot.copy(displayCurrency = DisplayCurrency.USDT), usd, usdt),
        )
    }

    @Test
    fun `ocultar montos tapa primario y secundario`() {
        val hidden = snapshot.copy(hideAmounts = true)

        assertEquals(WidgetFormat.HIDDEN_AMOUNTS, WidgetFormat.primaryAmount(hidden, Money.parse("1.00"), Money.parse("1.00")))
        assertEquals(WidgetFormat.HIDDEN_AMOUNTS, WidgetFormat.secondaryAmount(hidden, Money.parse("1.00"), Money.parse("1.00")))
    }

    @Test
    fun `formatea tasas con dos decimales y Bs`() {
        assertEquals("36,50 Bs", WidgetFormat.rate(Rate.parse("36.5000"), hidden = false, locale = Locale.forLanguageTag("es")))
        assertEquals(WidgetFormat.HIDDEN_AMOUNTS, WidgetFormat.rate(Rate.parse("36.5000"), hidden = true))
        assertEquals("—", WidgetFormat.rate(null, hidden = false))
    }
}
