package io.github.suricatoaviones.spentztrackr.data.remote.dto

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.PaymentMethod
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.core.money.RateProvider
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatMessage
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatReply
import io.github.suricatoaviones.spentztrackr.domain.model.AiEndpointOption
import io.github.suricatoaviones.spentztrackr.domain.model.AiExpenseProposal
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportRequest
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportResult
import io.github.suricatoaviones.spentztrackr.domain.model.AiProviderInfo
import io.github.suricatoaviones.spentztrackr.domain.model.AiReceiptDraft
import io.github.suricatoaviones.spentztrackr.domain.model.AiReceiptItem
import io.github.suricatoaviones.spentztrackr.domain.model.AiRowType
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AiSettingsCatalog
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementAnalysis
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementRow
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementScan
import io.github.suricatoaviones.spentztrackr.domain.model.AiTracking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

/** DTOs de F13 — shapes verificados contra AiController y AiSettingPresenter. */
@Serializable
data class AiSettingsDataDto(
    val setting: AiSettingDto? = null,
    val providers: List<AiProviderDto> = emptyList(),
)

@Serializable
data class AiProviderDto(
    val value: String,
    val label: String = "",
    @SerialName("default_model") val defaultModel: String? = null,
    val models: List<String> = emptyList(),
    @SerialName("default_base_url") val defaultBaseUrl: String? = null,
    @SerialName("endpoint_options") val endpointOptions: List<AiEndpointOptionDto> = emptyList(),
    @SerialName("requires_key") val requiresKey: Boolean = false,
    @SerialName("requires_base_url") val requiresBaseUrl: Boolean = false,
    @SerialName("supports_vision") val supportsVision: Boolean = false,
    @SerialName("supports_pdf") val supportsPdf: Boolean = false,
    @SerialName("key_url") val keyUrl: String? = null,
    val available: Boolean = true,
)

@Serializable
data class AiEndpointOptionDto(
    val key: String,
    val value: String,
)

@Serializable
data class AiSettingDto(
    val provider: String,
    @SerialName("provider_label") val providerLabel: String = "",
    val model: String? = null,
    @SerialName("resolved_model") val resolvedModel: String = "",
    @SerialName("base_url") val baseUrl: String? = null,
    @SerialName("has_key") val hasKey: Boolean = false,
    @SerialName("masked_key") val maskedKey: String? = null,
    val ready: Boolean = false,
    @SerialName("supports_vision") val supportsVision: Boolean = false,
    @SerialName("supports_pdf") val supportsPdf: Boolean = false,
    @SerialName("last_verified_at") val lastVerifiedAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class AiSettingsRequestDto(
    val provider: String,
    val model: String? = null,
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("base_url") val baseUrl: String? = null,
)

@Serializable
data class AiChatRequestDto(
    val messages: List<AiChatMessageDto>,
)

@Serializable
data class AiChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
data class AiChatReplyDto(
    val reply: String = "",
    val proposals: List<AiProposalDto> = emptyList(),
    val usage: AiUsageDto = AiUsageDto(),
)

@Serializable
data class AiUsageDto(
    @SerialName("input_tokens") val inputTokens: Int = 0,
    @SerialName("output_tokens") val outputTokens: Int = 0,
)

@Serializable
data class AiProposalDto(
    val description: String = "",
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String = "usd",
    @SerialName("spent_at") val spentAt: String,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("category_name") val categoryName: String? = null,
    @SerialName("payment_source_id") val paymentSourceId: Long? = null,
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("payment_method") val paymentMethod: String? = null,
    val note: String? = null,
)

@Serializable
data class AiReceiptDraftDto(
    val description: String? = null,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal? = null,
    val currency: String? = null,
    @SerialName("spent_at") val spentAt: String? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("payment_source_id") val paymentSourceId: Long? = null,
    @SerialName("payment_method") val paymentMethod: String? = null,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    val note: String? = null,
    val merchant: String? = null,
    val items: List<AiReceiptItemDto> = emptyList(),
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val confidence: BigDecimal? = null,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class AiReceiptItemDto(
    val description: String = "",
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal? = null,
)

@Serializable
data class AiAnalysisDto(
    val analysis: String = "",
    val period: AiPeriodDto = AiPeriodDto(),
)

@Serializable
data class AiPeriodDto(
    val from: String? = null,
    val to: String? = null,
)

@Serializable
data class AiStatementScanDto(
    val bank: String? = null,
    val currency: String? = null,
    @SerialName("payment_source_id") val paymentSourceId: Long? = null,
    val tracking: AiTrackingDto = AiTrackingDto(),
    val warnings: List<String> = emptyList(),
    val rows: List<AiStatementRowDto> = emptyList(),
)

@Serializable
data class AiTrackingDto(
    val expenses: Boolean = true,
    val incomes: Boolean = true,
)

@Serializable
data class AiStatementRowDto(
    val key: Int = 0,
    val type: String = "expense",
    val date: String? = null,
    val description: String = "",
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String? = null,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("payment_method") val paymentMethod: String? = null,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    @SerialName("rate_provider") val rateProvider: String? = null,
    val note: String? = null,
    @SerialName("duplicate_of") val duplicateOf: Long? = null,
    val warnings: List<String> = emptyList(),
    val selected: Boolean = false,
)

@Serializable
data class AiImportRequestDto(
    @SerialName("payment_source_id") val paymentSourceId: Long? = null,
    val rows: List<AiImportRowDto>,
)

@Serializable
data class AiImportRowDto(
    val type: String,
    val date: String,
    val description: String,
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
    @SerialName("category_id") val categoryId: Long,
    @SerialName("payment_method") val paymentMethod: String? = null,
    @SerialName("exchange_rate")
    @Serializable(with = FlexibleBigDecimalSerializer::class)
    val exchangeRate: BigDecimal? = null,
    @SerialName("rate_provider") val rateProvider: String? = null,
    val note: String? = null,
)

@Serializable
data class AiImportResultDto(
    val expenses: Int = 0,
    val incomes: Int = 0,
)

fun AiSettingsDataDto.toDomain(): AiSettingsCatalog =
    AiSettingsCatalog(
        setting = setting?.toDomain(),
        providers = providers.map { it.toDomain() },
    )

fun AiProviderDto.toDomain(): AiProviderInfo =
    AiProviderInfo(
        value = value,
        label = label,
        defaultModel = defaultModel,
        models = models,
        defaultBaseUrl = defaultBaseUrl,
        endpointOptions = endpointOptions.map { AiEndpointOption(it.key, it.value) },
        requiresKey = requiresKey,
        requiresBaseUrl = requiresBaseUrl,
        supportsVision = supportsVision,
        supportsPdf = supportsPdf,
        keyUrl = keyUrl,
        available = available,
    )

fun AiSettingDto.toDomain(): AiSetting =
    AiSetting(
        provider = provider,
        providerLabel = providerLabel,
        model = model,
        resolvedModel = resolvedModel,
        baseUrl = baseUrl,
        hasKey = hasKey,
        maskedKey = maskedKey,
        ready = ready,
        supportsVision = supportsVision,
        supportsPdf = supportsPdf,
        lastVerifiedAt = lastVerifiedAt,
        updatedAt = updatedAt,
    )

fun List<AiChatMessage>.toRequestDto(): AiChatRequestDto =
    AiChatRequestDto(messages = map { AiChatMessageDto(role = it.role.value, content = it.content) })

fun AiChatReplyDto.toDomain(): AiChatReply =
    AiChatReply(
        reply = reply,
        proposals = proposals.mapNotNull { it.toDomain() },
        inputTokens = usage.inputTokens,
        outputTokens = usage.outputTokens,
    )

fun AiProposalDto.toDomain(): AiExpenseProposal? {
    val currencyCode = CurrencyCode.fromValue(currency) ?: return null
    val date = spentAt.toLocalDateOrNull() ?: return null
    return AiExpenseProposal(
        description = description,
        amount = Money.of(amount),
        currency = currencyCode,
        spentAt = date,
        categoryId = categoryId,
        categoryName = categoryName,
        paymentSourceId = paymentSourceId,
        sourceName = sourceName,
        paymentMethod = PaymentMethod.fromValue(paymentMethod),
        note = note,
    )
}

fun AiReceiptDraftDto.toDomain(): AiReceiptDraft =
    AiReceiptDraft(
        description = description,
        amount = amount?.let(Money::of),
        currency = CurrencyCode.fromValue(currency),
        spentAt = spentAt.toLocalDateOrNull(),
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        paymentMethod = PaymentMethod.fromValue(paymentMethod),
        exchangeRate = exchangeRate?.let(Rate::of),
        note = note,
        merchant = merchant,
        items = items.map { AiReceiptItem(description = it.description, amount = it.amount?.let(Money::of)) },
        confidence = confidence?.toDouble(),
        warnings = warnings,
    )

fun AiAnalysisDto.toDomain(
    fallbackFrom: LocalDate,
    fallbackTo: LocalDate,
): AiStatementAnalysis =
    AiStatementAnalysis(
        analysis = analysis,
        from = period.from.toLocalDateOrNull() ?: fallbackFrom,
        to = period.to.toLocalDateOrNull() ?: fallbackTo,
    )

fun AiStatementScanDto.toDomain(): AiStatementScan =
    AiStatementScan(
        bank = bank,
        currency = CurrencyCode.fromValue(currency),
        paymentSourceId = paymentSourceId,
        tracking = AiTracking(expenses = tracking.expenses, incomes = tracking.incomes),
        warnings = warnings,
        rows = rows.map { it.toDomain() },
    )

fun AiStatementRowDto.toDomain(): AiStatementRow =
    AiStatementRow(
        key = key,
        type = AiRowType.fromValue(type) ?: AiRowType.EXPENSE,
        date = date.toLocalDateOrNull(),
        description = description,
        amount = Money.of(amount),
        currency = CurrencyCode.fromValue(currency),
        categoryId = categoryId,
        paymentMethod = PaymentMethod.fromValue(paymentMethod),
        exchangeRate = exchangeRate?.let(Rate::of),
        rateProvider = RateProvider.fromValue(rateProvider),
        note = note,
        duplicateOf = duplicateOf,
        warnings = warnings,
        selected = selected,
    )

fun AiImportRequest.toRequestDto(): AiImportRequestDto =
    AiImportRequestDto(
        paymentSourceId = paymentSourceId,
        rows =
            rows.map { row ->
                AiImportRowDto(
                    type = row.type.value,
                    date = row.date.toString(),
                    description = row.description,
                    amount = row.amount.value,
                    currency = row.currency.value,
                    categoryId = row.categoryId,
                    paymentMethod = row.paymentMethod?.value,
                    exchangeRate = row.exchangeRate?.value,
                    rateProvider = row.rateProvider?.value,
                    note = row.note,
                )
            },
    )

fun AiImportResultDto.toDomain(): AiImportResult = AiImportResult(expenses = expenses, incomes = incomes)

private fun String?.toLocalDateOrNull(): LocalDate? = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
