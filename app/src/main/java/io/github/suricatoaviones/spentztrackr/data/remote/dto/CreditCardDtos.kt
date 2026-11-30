package io.github.suricatoaviones.spentztrackr.data.remote.dto

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.CardBalance
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand
import io.github.suricatoaviones.spentztrackr.domain.model.CardCharge
import io.github.suricatoaviones.spentztrackr.domain.model.CardCycle
import io.github.suricatoaviones.spentztrackr.domain.model.CardPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CardSummary
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCard
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDetail
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardPayment
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardStatement
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardWithSummary
import io.github.suricatoaviones.spentztrackr.domain.model.StatementDraft
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

/** DTOs de F12 — shapes verificados contra `CreditCardPresenter` y sus requests. */
@Serializable
data class CreditCardDto(
    val id: Long,
    val bank: String = "",
    val name: String = "",
    @SerialName("last_four") val lastFour: String? = null,
    val brand: String = "other",
    val currency: String = "ves",
    @SerialName("credit_limit")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val creditLimit: BigDecimal,
    @SerialName("cut_day") val cutDay: Int = 1,
    @SerialName("due_day") val dueDay: Int = 1,
    @SerialName("annual_interest_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val annualInterestRate: BigDecimal? = null,
    @SerialName("minimum_payment_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val minimumPaymentRate: BigDecimal? = null,
    val icon: String = "wallet",
    val color: String = "#8B5CF6",
    val active: Boolean = true,
    val note: String? = null,
    @SerialName("payment_source_id") val paymentSourceId: Long? = null,
    val cycle: CardCycleDto? = null,
    val balance: CardBalanceDto? = null,
    val usd: CardUsdDto? = null,
    val statements: List<CreditCardStatementDto> = emptyList(),
    val payments: List<CreditCardPaymentDto> = emptyList(),
)

@Serializable
data class CardCycleDto(
    @SerialName("last_cut_date") val lastCutDate: String? = null,
    @SerialName("next_cut_date") val nextCutDate: String? = null,
    @SerialName("next_due_date") val nextDueDate: String? = null,
    @SerialName("days_to_cut") val daysToCut: Int = 0,
)

@Serializable
data class CardBalanceDto(
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val closing: BigDecimal? = null,
    @SerialName("charges_since_cut")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val chargesSinceCut: BigDecimal? = null,
    @SerialName("payments_since_cut")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val paymentsSinceCut: BigDecimal? = null,
    @SerialName("projected_used")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val projectedUsed: BigDecimal? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val available: BigDecimal? = null,
    @SerialName("usage_percent") val usagePercent: Int = 0,
    @SerialName("is_estimate") val isEstimate: Boolean = false,
    @SerialName("foreign_movements") val foreignMovements: Int = 0,
)

@Serializable
data class CardUsdDto(
    @SerialName("projected_used")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val projectedUsed: BigDecimal? = null,
)

@Serializable
data class CreditCardStatementDto(
    val id: Long,
    @SerialName("cut_date") val cutDate: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("closing_balance")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val closingBalance: BigDecimal,
    @SerialName("minimum_payment")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val minimumPayment: BigDecimal? = null,
    val currency: String = "ves",
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal,
    @SerialName("paid_at") val paidAt: String? = null,
    val note: String? = null,
)

@Serializable
data class CreditCardPaymentDto(
    val id: Long,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String = "ves",
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal,
    @SerialName("paid_at") val paidAt: String,
    @SerialName("statement_id") val statementId: Long? = null,
    val note: String? = null,
)

@Serializable
data class RecentChargeDto(
    val id: Long,
    val description: String = "",
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val commission: BigDecimal? = null,
    val currency: String = "ves",
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal,
    @SerialName("spent_at") val spentAt: String,
    val category: String = "",
)

@Serializable
data class CreditCardsDataDto(
    val cards: List<CreditCardDto> = emptyList(),
)

@Serializable
data class CreditCardDataDto(
    val card: CreditCardDto? = null,
    @SerialName("recent_charges") val recentCharges: List<RecentChargeDto> = emptyList(),
)

@Serializable
data class CreditCardRequestDto(
    val bank: String,
    val name: String,
    @SerialName("last_four") val lastFour: String? = null,
    val brand: String? = null,
    val currency: String,
    @SerialName("credit_limit")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val creditLimit: BigDecimal,
    @SerialName("cut_day") val cutDay: Int,
    @SerialName("due_day") val dueDay: Int,
    @SerialName("annual_interest_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val annualInterestRate: BigDecimal? = null,
    @SerialName("minimum_payment_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val minimumPaymentRate: BigDecimal? = null,
    val icon: String? = null,
    val color: String? = null,
    val active: Boolean? = null,
    val note: String? = null,
)

@Serializable
data class StatementRequestDto(
    @SerialName("cut_date") val cutDate: String,
    @SerialName("due_date") val dueDate: String? = null,
    @SerialName("closing_balance")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val closingBalance: BigDecimal,
    @SerialName("minimum_payment")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val minimumPayment: BigDecimal? = null,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    val note: String? = null,
)

@Serializable
data class CardPaymentRequestDto(
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    @SerialName("paid_at") val paidAt: String,
    @SerialName("credit_card_statement_id") val statementId: Long? = null,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    val note: String? = null,
)

fun CreditCardDto.toDomain(): CreditCard =
    CreditCard(
        id = id,
        paymentSourceId = paymentSourceId,
        bank = bank,
        name = name,
        lastFour = lastFour,
        brand = CardBrand.fromValue(brand),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.VES,
        creditLimit = Money.of(creditLimit),
        cutDay = cutDay,
        dueDay = dueDay,
        annualInterestRate = annualInterestRate,
        minimumPaymentRate = minimumPaymentRate,
        icon = icon,
        color = color,
        active = active,
        note = note,
        statements = statements.map { it.toDomain() },
        payments = payments.map { it.toDomain() },
    )

fun CreditCardDto.toSummary(fallbackToday: LocalDate): CardSummary {
    val cycle = cycle
    return CardSummary(
        cycle =
            CardCycle(
                lastCutDate = cycle?.lastCutDate?.toDate(fallbackToday) ?: fallbackToday,
                nextCutDate = cycle?.nextCutDate?.toDate(fallbackToday) ?: fallbackToday,
                nextDueDate = cycle?.nextDueDate?.toDate(fallbackToday) ?: fallbackToday,
                daysToCut = cycle?.daysToCut ?: 0,
            ),
        balance =
            CardBalance(
                closing = balance?.closing?.toMoneyOrNull(),
                chargesSinceCut = balance?.chargesSinceCut.toMoney(),
                paymentsSinceCut = balance?.paymentsSinceCut.toMoney(),
                projectedUsed = balance?.projectedUsed.toMoney(),
                available = balance?.available.toMoney(),
                usagePercent = balance?.usagePercent ?: 0,
                isEstimate = balance?.isEstimate ?: false,
                foreignMovements = balance?.foreignMovements ?: 0,
            ),
        usdProjectedUsed = usd?.projectedUsed.toMoney(),
    )
}

fun CreditCardDto.toWithSummary(fallbackToday: LocalDate): CreditCardWithSummary =
    CreditCardWithSummary(toDomain(), toSummary(fallbackToday))

fun CreditCardDataDto.toDetail(fallbackToday: LocalDate): CreditCardDetail? {
    val dto = card ?: return null
    return CreditCardDetail(
        card = dto.toDomain(),
        summary = dto.toSummary(fallbackToday),
        recentCharges = recentCharges.map { it.toDomain() },
    )
}

fun CreditCardStatementDto.toDomain(): CreditCardStatement =
    CreditCardStatement(
        id = id,
        cutDate = LocalDate.parse(cutDate),
        dueDate = LocalDate.parse(dueDate),
        closingBalance = Money.of(closingBalance),
        minimumPayment = minimumPayment?.let(Money::of),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.VES,
        exchangeRate = exchangeRate?.let(Rate::of),
        usdAmount = Money.of(usdAmount),
        usdtAmount = Money.of(usdAmount),
        paidAt = paidAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        note = note,
    )

fun CreditCardPaymentDto.toDomain(): CreditCardPayment =
    CreditCardPayment(
        id = id,
        amount = Money.of(amount),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.VES,
        exchangeRate = null,
        usdAmount = Money.of(usdAmount),
        usdtAmount = Money.of(usdAmount),
        paidAt = LocalDate.parse(paidAt),
        statementId = statementId,
        note = note,
    )

fun RecentChargeDto.toDomain(): CardCharge =
    CardCharge(
        id = id,
        description = description,
        amount = Money.of(amount),
        commission = commission?.let(Money::of),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.VES,
        usdAmount = Money.of(usdAmount),
        spentAt = LocalDate.parse(spentAt),
        category = category,
    )

fun CreditCardDraft.toRequestDto(): CreditCardRequestDto =
    CreditCardRequestDto(
        bank = bank,
        name = name,
        lastFour = lastFour,
        brand = brand.value,
        currency = currency.value,
        creditLimit = creditLimit.value,
        cutDay = cutDay,
        dueDay = dueDay,
        annualInterestRate = annualInterestRate,
        minimumPaymentRate = minimumPaymentRate,
        icon = icon,
        color = color,
        active = active,
        note = note,
    )

fun StatementDraft.toRequestDto(): StatementRequestDto =
    StatementRequestDto(
        cutDate = cutDate.toString(),
        dueDate = dueDate?.toString(),
        closingBalance = closingBalance.value,
        minimumPayment = minimumPayment?.value,
        exchangeRate = exchangeRate?.value,
        note = note,
    )

fun CardPaymentDraft.toRequestDto(): CardPaymentRequestDto =
    CardPaymentRequestDto(
        amount = amount.value,
        paidAt = paidAt.toString(),
        statementId = statementId,
        exchangeRate = exchangeRate?.value,
        note = note,
    )

private fun String?.toDate(fallback: LocalDate): LocalDate = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: fallback

private fun BigDecimal?.toMoney(): Money = this?.let(Money::of) ?: Money.ZERO

private fun BigDecimal?.toMoneyOrNull(): Money? = this?.let(Money::of)
