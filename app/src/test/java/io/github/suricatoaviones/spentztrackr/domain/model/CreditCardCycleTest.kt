package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ciclo, vencimientos y saldo proyectado de tarjetas (F12). */
class CreditCardCycleTest {
    private fun card(
        cutDay: Int = 15,
        dueDay: Int = 10,
        currency: CurrencyCode = CurrencyCode.VES,
        limit: String = "1000.00",
        statements: List<CreditCardStatement> = emptyList(),
        payments: List<CreditCardPayment> = emptyList(),
    ) = CreditCard(
        id = 1,
        paymentSourceId = 10,
        bank = "Banesco",
        name = "Visa",
        lastFour = "1234",
        brand = CardBrand.VISA,
        currency = currency,
        creditLimit = Money.parse(limit),
        cutDay = cutDay,
        dueDay = dueDay,
        annualInterestRate = null,
        minimumPaymentRate = null,
        icon = "credit-card",
        color = "#8B5CF6",
        active = true,
        note = null,
        statements = statements,
        payments = payments,
    )

    private fun statement(
        cutDate: String = "2026-01-15",
        dueDate: String = "2026-02-10",
        closing: String = "300.00",
        usd: String = "60.00",
    ) = CreditCardStatement(
        id = 1,
        cutDate = LocalDate.parse(cutDate),
        dueDate = LocalDate.parse(dueDate),
        closingBalance = Money.parse(closing),
        minimumPayment = null,
        currency = CurrencyCode.VES,
        exchangeRate = null,
        usdAmount = Money.parse(usd),
        usdtAmount = Money.parse(usd),
        paidAt = null,
        note = null,
    )

    private fun expense(
        id: Long,
        amount: String,
        currency: CurrencyCode = CurrencyCode.VES,
        usd: String,
        spentAt: String,
        commission: String? = null,
    ) = Expense(
        id = id,
        categoryId = 1,
        paymentSourceId = 10,
        currency = currency,
        paymentMethod = null,
        commission = commission?.let(Money::parse),
        amount = Money.parse(amount),
        exchangeRate = null,
        rateProvider = null,
        usdAmount = Money.parse(usd),
        usdtAmount = Money.parse(usd),
        description = "Consumo $id",
        note = null,
        spentAt = LocalDate.parse(spentAt),
    )

    private fun payment(
        id: Long,
        amount: String,
        usd: String,
        paidAt: String,
        statementId: Long? = 1,
        currency: CurrencyCode = CurrencyCode.VES,
    ) = CreditCardPayment(
        id = id,
        amount = Money.parse(amount),
        currency = currency,
        exchangeRate = null,
        usdAmount = Money.parse(usd),
        usdtAmount = Money.parse(usd),
        paidAt = LocalDate.parse(paidAt),
        statementId = statementId,
        note = null,
    )

    @Test
    fun `onDay recorta al ultimo dia real del mes`() {
        assertEquals(LocalDate.parse("2026-02-28"), CreditCardCycle.onDay(2026, 2, 31))
        assertEquals(LocalDate.parse("2024-02-29"), CreditCardCycle.onDay(2024, 2, 31))
        assertEquals(LocalDate.parse("2026-04-30"), CreditCardCycle.onDay(2026, 4, 31))
        assertEquals(LocalDate.parse("2026-01-15"), CreditCardCycle.onDay(2026, 1, 15))
    }

    @Test
    fun `ultimo corte y siguiente corte respetan el recorte de febrero`() {
        val card = card(cutDay = 31)
        val today = LocalDate.parse("2026-02-27")

        assertEquals(LocalDate.parse("2026-01-31"), CreditCardCycle.lastCutDate(card, today))
        assertEquals(LocalDate.parse("2026-02-28"), CreditCardCycle.nextCutDate(card, today))
    }

    @Test
    fun `si hoy es el corte el siguiente corte es el mes siguiente`() {
        val card = card(cutDay = 15)
        val today = LocalDate.parse("2026-03-15")

        assertEquals(today, CreditCardCycle.lastCutDate(card, today))
        assertEquals(LocalDate.parse("2026-04-15"), CreditCardCycle.nextCutDate(card, today))
    }

    @Test
    fun `vencimiento cae en el mismo mes si el dia de pago es posterior al corte`() {
        val card = card(cutDay = 15, dueDay = 25)

        assertEquals(
            LocalDate.parse("2026-03-25"),
            CreditCardCycle.dueDateFor(card, LocalDate.parse("2026-03-15")),
        )
    }

    @Test
    fun `vencimiento pasa al mes siguiente si el dia de pago no es posterior al corte`() {
        val card = card(cutDay = 25, dueDay = 15)

        assertEquals(
            LocalDate.parse("2026-04-15"),
            CreditCardCycle.dueDateFor(card, LocalDate.parse("2026-03-25")),
        )
    }

    @Test
    fun `el resumen suma consumos y resta abonos desde el ultimo corte`() {
        val card =
            card(
                statements = listOf(statement()),
                payments =
                    listOf(
                        payment(id = 1, amount = "50.00", usd = "10.00", paidAt = "2026-01-25"),
                        // Antes del corte: no entra en la proyección.
                        payment(id = 2, amount = "20.00", usd = "4.00", paidAt = "2026-01-05"),
                    ),
            )
        val charges =
            listOf(
                expense(id = 1, amount = "100.00", usd = "20.00", spentAt = "2026-01-20", commission = "5.00"),
                // Otra moneda: no suma al saldo nativo, pero sí al USD.
                expense(
                    id = 2,
                    amount = "10.00",
                    currency = CurrencyCode.USD,
                    usd = "10.00",
                    spentAt = "2026-01-21",
                ),
                // Antes del corte: no entra.
                expense(id = 3, amount = "50.00", usd = "10.00", spentAt = "2026-01-10"),
            )

        val summary = CreditCardCycle.summary(card, charges, LocalDate.parse("2026-01-28"))

        assertEquals(Money.parse("300.00"), summary.balance.closing)
        assertEquals(Money.parse("105.00"), summary.balance.chargesSinceCut)
        assertEquals(Money.parse("50.00"), summary.balance.paymentsSinceCut)
        assertEquals(Money.parse("355.00"), summary.balance.projectedUsed)
        assertEquals(Money.parse("645.00"), summary.balance.available)
        assertEquals(36, summary.balance.usagePercent)
        assertTrue(summary.balance.isEstimate)
        assertEquals(1, summary.balance.foreignMovements)
        assertEquals(Money.parse("80.00"), summary.usdProjectedUsed)
        assertEquals(LocalDate.parse("2026-02-15"), summary.cycle.nextCutDate)
        assertEquals(LocalDate.parse("2026-03-10"), summary.cycle.nextDueDate)
    }

    @Test
    fun `sin corte el saldo nativo arranca en cero y se proyecta con los consumos`() {
        val card = card(statements = emptyList())

        val summary =
            CreditCardCycle.summary(
                card,
                listOf(expense(id = 1, amount = "120.00", usd = "24.00", spentAt = "2026-01-20")),
                LocalDate.parse("2026-01-28"),
            )

        assertNull(summary.balance.closing)
        assertEquals(Money.parse("120.00"), summary.balance.projectedUsed)
        assertEquals(12, summary.balance.usagePercent)
        assertTrue(summary.balance.isEstimate)
    }

    @Test
    fun `el saldo proyectado nunca es negativo y el uso se limita a 100`() {
        val card =
            card(
                limit = "100.00",
                statements = listOf(statement(closing = "50.00", usd = "10.00")),
                payments = listOf(payment(id = 1, amount = "90.00", usd = "18.00", paidAt = "2026-01-20")),
            )

        val summary = CreditCardCycle.summary(card, emptyList(), LocalDate.parse("2026-01-28"))

        assertEquals(Money.ZERO, summary.balance.projectedUsed)
        assertEquals(Money.parse("100.00"), summary.balance.available)
        assertEquals(0, summary.balance.usagePercent)
    }
}
