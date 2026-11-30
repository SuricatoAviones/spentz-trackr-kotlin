package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ApiEnvelope
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CreditCardDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CreditCardsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDetail
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toWithSummary
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Shape real de `CreditCardPresenter` del backend (lista y detalle). */
class CreditCardMappingTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private val today = LocalDate.parse("2026-11-30")

    @Test
    fun `mapea la lista con ciclo saldo y equivalente usd`() {
        val envelope = json.decodeFromString<ApiEnvelope<CreditCardsDataDto>>(LIST_SAMPLE)
        val item =
            envelope.data!!
                .cards
                .single()
                .toWithSummary(today)

        assertEquals(7L, item.card.id)
        assertEquals(3L, item.card.paymentSourceId)
        assertEquals("Banesco", item.card.bank)
        assertEquals("Visa", item.card.name)
        assertEquals("1234", item.card.lastFour)
        assertEquals(CardBrand.VISA, item.card.brand)
        assertEquals(CurrencyCode.VES, item.card.currency)
        assertEquals("1000.00", item.card.creditLimit.toCanonicalString())

        assertEquals(LocalDate.parse("2026-11-15"), item.summary.cycle.lastCutDate)
        assertEquals(LocalDate.parse("2026-12-15"), item.summary.cycle.nextCutDate)
        assertEquals(LocalDate.parse("2027-01-10"), item.summary.cycle.nextDueDate)
        assertEquals(15, item.summary.cycle.daysToCut)

        assertEquals(
            "300.00",
            item.summary.balance.closing
                ?.toCanonicalString(),
        )
        assertEquals(
            "100.00",
            item.summary.balance.chargesSinceCut
                .toCanonicalString(),
        )
        assertEquals(
            "50.00",
            item.summary.balance.paymentsSinceCut
                .toCanonicalString(),
        )
        assertEquals(
            "350.00",
            item.summary.balance.projectedUsed
                .toCanonicalString(),
        )
        assertEquals(
            "650.00",
            item.summary.balance.available
                .toCanonicalString(),
        )
        assertEquals(35, item.summary.balance.usagePercent)
        assertTrue(item.summary.balance.isEstimate)
        assertEquals(1, item.summary.balance.foreignMovements)
        assertEquals("70.00", item.summary.usdProjectedUsed.toCanonicalString())
    }

    @Test
    fun `mapea el detalle con cortes abonos y consumos recientes`() {
        val envelope = json.decodeFromString<ApiEnvelope<CreditCardDataDto>>(DETAIL_SAMPLE)
        val detail = envelope.data!!.toDetail(today)!!

        assertEquals(7L, detail.card.id)
        assertEquals(1, detail.card.statements.size)
        assertEquals(1, detail.card.payments.size)

        val statement = detail.card.statements.single()
        assertEquals(LocalDate.parse("2026-11-15"), statement.cutDate)
        assertEquals(LocalDate.parse("2026-12-10"), statement.dueDate)
        assertEquals("300.00", statement.closingBalance.toCanonicalString())
        assertEquals("7.50", statement.usdAmount.toCanonicalString())
        assertEquals(LocalDate.parse("2026-11-30"), statement.paidAt)

        val payment = detail.card.payments.single()
        assertEquals("50.00", payment.amount.toCanonicalString())
        assertEquals("1.25", payment.usdAmount.toCanonicalString())
        assertEquals(statement.id, payment.statementId)

        val charge = detail.recentCharges.single()
        assertEquals("Café", charge.description)
        assertEquals("10.00", charge.amount.toCanonicalString())
        assertEquals("0.50", charge.commission?.toCanonicalString())
        assertEquals("2.50", charge.usdAmount.toCanonicalString())
        assertEquals("Alimentación", charge.category)
    }

    private companion object {
        const val LIST_SAMPLE = """
            {
              "success": true,
              "data": {
                "cards": [
                  {
                    "id": 7,
                    "bank": "Banesco",
                    "name": "Visa",
                    "last_four": "1234",
                    "brand": "visa",
                    "currency": "ves",
                    "credit_limit": "1000.00",
                    "cut_day": 15,
                    "due_day": 10,
                    "annual_interest_rate": null,
                    "minimum_payment_rate": null,
                    "icon": "credit-card",
                    "color": "#8B5CF6",
                    "active": true,
                    "note": null,
                    "payment_source_id": 3,
                    "cycle": {
                      "last_cut_date": "2026-11-15",
                      "next_cut_date": "2026-12-15",
                      "next_due_date": "2027-01-10",
                      "days_to_cut": 15
                    },
                    "balance": {
                      "closing": "300.00",
                      "charges_since_cut": "100.00",
                      "payments_since_cut": "50.00",
                      "projected_used": "350.00",
                      "available": "650.00",
                      "usage_percent": 35,
                      "is_estimate": true,
                      "foreign_movements": 1
                    },
                    "usd": { "projected_used": "70.00" }
                  }
                ]
              }
            }
        """

        const val DETAIL_SAMPLE = """
            {
              "success": true,
              "data": {
                "card": {
                  "id": 7,
                  "bank": "Banesco",
                  "name": "Visa",
                  "last_four": "1234",
                  "brand": "visa",
                  "currency": "ves",
                  "credit_limit": "1000.00",
                  "cut_day": 15,
                  "due_day": 10,
                  "annual_interest_rate": "36.00",
                  "minimum_payment_rate": "5.00",
                  "icon": "credit-card",
                  "color": "#8B5CF6",
                  "active": true,
                  "note": null,
                  "payment_source_id": 3,
                  "cycle": {
                    "last_cut_date": "2026-11-15",
                    "next_cut_date": "2026-12-15",
                    "next_due_date": "2027-01-10",
                    "days_to_cut": 15
                  },
                  "balance": {
                    "closing": "300.00",
                    "charges_since_cut": "0.00",
                    "payments_since_cut": "300.00",
                    "projected_used": "0.00",
                    "available": "1000.00",
                    "usage_percent": 0,
                    "is_estimate": true,
                    "foreign_movements": 0
                  },
                  "usd": { "projected_used": "0.00" },
                  "statements": [
                    {
                      "id": 11,
                      "cut_date": "2026-11-15",
                      "due_date": "2026-12-10",
                      "closing_balance": "300.00",
                      "minimum_payment": null,
                      "currency": "ves",
                      "exchange_rate": "40.0000",
                      "usd_amount": "7.50",
                      "paid_at": "2026-11-30",
                      "note": null
                    }
                  ],
                  "payments": [
                    {
                      "id": 21,
                      "amount": "50.00",
                      "currency": "ves",
                      "usd_amount": "1.25",
                      "paid_at": "2026-11-20",
                      "statement_id": 11,
                      "note": null
                    }
                  ]
                },
                "recent_charges": [
                  {
                    "id": 31,
                    "description": "Café",
                    "amount": "10.00",
                    "commission": "0.50",
                    "currency": "usd",
                    "usd_amount": "2.50",
                    "spent_at": "2026-11-18",
                    "category": "Alimentación"
                  }
                ]
              }
            }
        """
    }
}
