package io.github.suricatoaviones.spentztrackr.data.remote.dto

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringFrequency
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPayment
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContribution
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContributionDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoalDraft
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

/**
 * DTOs de F11 — shapes verificados contra `RecurringPaymentPresenter`,
 * `SavingsGoalPresenter`, sus FormRequests y `routes/api.php`.
 */
@Serializable
data class RecurringPaymentDto(
    val id: Long,
    val name: String = "",
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal,
    val frequency: String,
    @SerialName("next_due_date") val nextDueDate: String? = null,
    @SerialName("last_paid_at") val lastPaidAt: String? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    val icon: String = "wallet",
    val color: String = "#10B981",
    val active: Boolean = true,
    val note: String? = null,
    val due: Boolean = false,
)

@Serializable
data class RecurringPaymentsDataDto(
    val payments: List<RecurringPaymentDto> = emptyList(),
)

@Serializable
data class RecurringPaymentDataDto(
    val payment: RecurringPaymentDto? = null,
)

@Serializable
data class RecurringPaymentRequestDto(
    val name: String,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    val frequency: String,
    @SerialName("next_due_date") val nextDueDate: String,
    @SerialName("category_id") val categoryId: Long? = null,
    val icon: String? = null,
    val color: String? = null,
    val active: Boolean? = null,
    val note: String? = null,
)

fun RecurringPaymentDto.toDomain(): RecurringPayment =
    RecurringPayment(
        id = id,
        name = name,
        amount = Money.of(amount),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.USD,
        exchangeRate = null,
        usdAmount = Money.of(usdAmount),
        usdtAmount = Money.of(usdAmount),
        frequency = RecurringFrequency.fromValue(frequency) ?: RecurringFrequency.MONTHLY,
        nextDueDate = nextDueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        lastPaidAt = lastPaidAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        categoryId = categoryId,
        icon = icon,
        color = color,
        active = active,
        note = note,
    )

fun RecurringPaymentDraft.toRequestDto(): RecurringPaymentRequestDto =
    RecurringPaymentRequestDto(
        name = name,
        amount = amount.value,
        currency = currency.value,
        exchangeRate = exchangeRate?.value,
        frequency = frequency.value,
        nextDueDate = nextDueDate.toString(),
        categoryId = categoryId,
        icon = icon,
        color = color,
        active = active,
        note = note,
    )

@Serializable
data class SavingsContributionDto(
    val id: Long,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
    @SerialName("usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val usdAmount: BigDecimal,
    @SerialName("income_id") val incomeId: Long? = null,
    @SerialName("contributed_at") val contributedAt: String,
    val note: String? = null,
)

@Serializable
data class SavingsGoalDto(
    val id: Long,
    val name: String = "",
    @SerialName("target_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val targetAmount: BigDecimal,
    val currency: String,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    @SerialName("target_usd_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val targetUsdAmount: BigDecimal,
    val icon: String = "wallet",
    val color: String = "#10B981",
    val deadline: String? = null,
    val note: String? = null,
    val saved: Double = 0.0,
    val percent: Int = 0,
    val contributions: List<SavingsContributionDto> = emptyList(),
)

@Serializable
data class SavingsGoalsDataDto(
    val goals: List<SavingsGoalDto> = emptyList(),
)

@Serializable
data class SavingsGoalDataDto(
    val goal: SavingsGoalDto? = null,
)

@Serializable
data class SavingsGoalRequestDto(
    val name: String,
    @SerialName("target_amount")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val targetAmount: BigDecimal,
    val currency: String,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    val icon: String? = null,
    val color: String? = null,
    val deadline: String? = null,
    val note: String? = null,
)

@Serializable
data class SavingsContributionRequestDto(
    @SerialName("income_id") val incomeId: Long? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    @SerialName("contributed_at") val contributedAt: String,
    val note: String? = null,
)

fun SavingsGoalDto.toDomain(): SavingsGoal {
    val contributions = contributions.map { it.toDomain() }
    return SavingsGoal(
        id = id,
        name = name,
        targetAmount = Money.of(targetAmount),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.USD,
        exchangeRate = exchangeRate?.let(Rate::of),
        targetUsdAmount = Money.of(targetUsdAmount),
        icon = icon,
        color = color,
        deadline = deadline?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        note = note,
        contributions = contributions,
    )
}

fun SavingsContributionDto.toDomain(): SavingsContribution =
    SavingsContribution(
        id = id,
        amount = Money.of(amount),
        currency = CurrencyCode.fromValue(currency) ?: CurrencyCode.USD,
        exchangeRate = null,
        usdAmount = Money.of(usdAmount),
        usdtAmount = Money.of(usdAmount),
        incomeId = incomeId,
        contributedAt = LocalDate.parse(contributedAt),
        note = note,
    )

fun SavingsGoalDraft.toRequestDto(): SavingsGoalRequestDto =
    SavingsGoalRequestDto(
        name = name,
        targetAmount = targetAmount.value,
        currency = currency.value,
        exchangeRate = exchangeRate?.value,
        icon = icon,
        color = color,
        deadline = deadline?.toString(),
        note = note,
    )

fun SavingsContributionDraft.toRequestDto(): SavingsContributionRequestDto =
    SavingsContributionRequestDto(
        incomeId = incomeId,
        amount = amount.value,
        currency = currency.value,
        exchangeRate = exchangeRate?.value,
        contributedAt = contributedAt.toString(),
        note = note,
    )
