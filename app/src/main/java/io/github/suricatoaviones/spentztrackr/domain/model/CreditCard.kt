package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import kotlinx.datetime.LocalDate
import java.math.BigDecimal

enum class CardBrand(
    val value: String,
) {
    VISA("visa"),
    MASTERCARD("mastercard"),
    AMEX("amex"),
    OTHER("other"),
    ;

    companion object {
        fun fromValue(value: String?): CardBrand = entries.firstOrNull { it.value == value } ?: OTHER
    }
}

/**
 * Tarjeta de crédito — espejo de `credit_cards` del backend. Sus consumos son
 * gastos normales contra [paymentSourceId]; el saldo es híbrido: último corte
 * (banco) + gastos - abonos desde el corte.
 */
data class CreditCard(
    val id: Long,
    val paymentSourceId: Long?,
    val bank: String,
    val name: String,
    val lastFour: String?,
    val brand: CardBrand,
    val currency: CurrencyCode,
    val creditLimit: Money,
    val cutDay: Int,
    val dueDay: Int,
    val annualInterestRate: BigDecimal?,
    val minimumPaymentRate: BigDecimal?,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String?,
    val statements: List<CreditCardStatement> = emptyList(),
    val payments: List<CreditCardPayment> = emptyList(),
)

data class CreditCardStatement(
    val id: Long,
    val cutDate: LocalDate,
    val dueDate: LocalDate,
    val closingBalance: Money,
    val minimumPayment: Money?,
    val currency: CurrencyCode,
    val exchangeRate: Rate?,
    val usdAmount: Money,
    val usdtAmount: Money,
    val paidAt: LocalDate?,
    val note: String?,
)

data class CreditCardPayment(
    val id: Long,
    val amount: Money,
    val currency: CurrencyCode,
    val exchangeRate: Rate?,
    val usdAmount: Money,
    val usdtAmount: Money,
    val paidAt: LocalDate,
    val statementId: Long?,
    val note: String?,
)

data class CardCycle(
    val lastCutDate: LocalDate,
    val nextCutDate: LocalDate,
    val nextDueDate: LocalDate,
    val daysToCut: Int,
)

data class CardBalance(
    val closing: Money?,
    val chargesSinceCut: Money,
    val paymentsSinceCut: Money,
    val projectedUsed: Money,
    val available: Money,
    val usagePercent: Int,
    val isEstimate: Boolean,
    val foreignMovements: Int,
)

data class CardSummary(
    val cycle: CardCycle,
    val balance: CardBalance,
    val usdProjectedUsed: Money,
)

data class CreditCardWithSummary(
    val card: CreditCard,
    val summary: CardSummary,
)

data class CardCharge(
    val id: Long,
    val description: String,
    val amount: Money,
    val commission: Money? = null,
    val currency: CurrencyCode,
    val usdAmount: Money,
    val spentAt: LocalDate,
    val category: String,
)

data class CreditCardDetail(
    val card: CreditCard,
    val summary: CardSummary,
    val recentCharges: List<CardCharge>,
)

data class CreditCardDraft(
    val bank: String,
    val name: String,
    val lastFour: String? = null,
    val brand: CardBrand = CardBrand.OTHER,
    val currency: CurrencyCode = CurrencyCode.VES,
    val creditLimit: Money,
    val cutDay: Int,
    val dueDay: Int,
    val annualInterestRate: BigDecimal? = null,
    val minimumPaymentRate: BigDecimal? = null,
    val icon: String = "credit-card",
    val color: String = "#8B5CF6",
    val active: Boolean = true,
    val note: String? = null,
)

data class StatementDraft(
    val cutDate: LocalDate,
    /** null ⇒ se deduce con [CreditCardCycle] a partir del día de pago. */
    val dueDate: LocalDate? = null,
    val closingBalance: Money,
    val minimumPayment: Money? = null,
    val exchangeRate: Rate? = null,
    val note: String? = null,
)

data class CardPaymentDraft(
    val amount: Money,
    val paidAt: LocalDate,
    val statementId: Long? = null,
    val exchangeRate: Rate? = null,
    val note: String? = null,
)
