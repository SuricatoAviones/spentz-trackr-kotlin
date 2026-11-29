package io.github.suricatoaviones.spentztrackr.widget

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.DisplayCurrency
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Formateo puro de los widgets (docs/12): moneda display, montos ocultos y
 * tasas. Sin Android para poder testearlo en JVM.
 */
object WidgetFormat {
    const val HIDDEN_AMOUNTS = "••••"

    fun primaryAmount(
        snapshot: WidgetSnapshot,
        usd: Money,
        usdt: Money,
    ): String {
        if (snapshot.hideAmounts) return HIDDEN_AMOUNTS
        return when (snapshot.displayCurrency) {
            DisplayCurrency.USD -> MoneyFormat.withCurrency(usd, CurrencyCode.USD)
            DisplayCurrency.USDT -> MoneyFormat.withCurrency(usdt, CurrencyCode.USDT)
        }
    }

    fun secondaryAmount(
        snapshot: WidgetSnapshot,
        usd: Money,
        usdt: Money,
    ): String {
        if (snapshot.hideAmounts) return HIDDEN_AMOUNTS
        return when (snapshot.displayCurrency) {
            DisplayCurrency.USD -> MoneyFormat.withCurrency(usdt, CurrencyCode.USDT)
            DisplayCurrency.USDT -> MoneyFormat.withCurrency(usd, CurrencyCode.USD)
        }
    }

    fun rate(
        rate: Rate?,
        hidden: Boolean,
        locale: Locale = Locale.getDefault(),
    ): String {
        if (rate == null) return "—"
        if (hidden) return HIDDEN_AMOUNTS
        val format = NumberFormat.getNumberInstance(locale)
        format.minimumFractionDigits = 2
        format.maximumFractionDigits = 2
        format.isGroupingUsed = true
        return format.format(rate.value.setScale(2, RoundingMode.HALF_UP)) + " Bs"
    }
}
