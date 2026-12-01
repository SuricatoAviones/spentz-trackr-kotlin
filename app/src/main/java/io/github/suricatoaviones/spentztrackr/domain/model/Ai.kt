package io.github.suricatoaviones.spentztrackr.domain.model

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.PaymentMethod
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.core.money.RateProvider
import kotlinx.datetime.LocalDate

/** Proveedor de IA ofrecido por el backend (nunca incluye la clave). */
data class AiProviderInfo(
    val value: String,
    val label: String,
    val defaultModel: String?,
    val models: List<String>,
    val defaultBaseUrl: String?,
    val endpointOptions: List<AiEndpointOption>,
    val requiresKey: Boolean,
    val requiresBaseUrl: Boolean,
    val supportsVision: Boolean,
    val supportsPdf: Boolean,
    val keyUrl: String?,
    val available: Boolean,
)

data class AiEndpointOption(
    val key: String,
    val value: String,
)

/** Configuración guardada en el servidor. `maskedKey` son solo los últimos caracteres. */
data class AiSetting(
    val provider: String,
    val providerLabel: String,
    val model: String?,
    val resolvedModel: String,
    val baseUrl: String?,
    val hasKey: Boolean,
    val maskedKey: String?,
    val ready: Boolean,
    val supportsVision: Boolean,
    val supportsPdf: Boolean,
    val lastVerifiedAt: String?,
    val updatedAt: String?,
)

data class AiSettingsCatalog(
    val setting: AiSetting?,
    val providers: List<AiProviderInfo>,
)

data class AiSettingsDraft(
    val provider: String,
    val model: String? = null,
    val apiKey: String? = null,
    val baseUrl: String? = null,
)

enum class AiRole(
    val value: String,
) {
    USER("user"),
    ASSISTANT("assistant"),
}

data class AiChatMessage(
    val role: AiRole,
    val content: String,
)

data class AiChatReply(
    val reply: String,
    val proposals: List<AiExpenseProposal>,
    val inputTokens: Int,
    val outputTokens: Int,
)

/** Propuesta del asistente: no se guarda hasta que la persona la confirme. */
data class AiExpenseProposal(
    val description: String,
    val amount: Money,
    val currency: CurrencyCode,
    val spentAt: LocalDate,
    val categoryId: Long?,
    val categoryName: String?,
    val paymentSourceId: Long?,
    val sourceName: String?,
    val paymentMethod: PaymentMethod?,
    val note: String?,
)

data class AiReceiptDraft(
    val description: String?,
    val amount: Money?,
    val currency: CurrencyCode?,
    val spentAt: LocalDate?,
    val categoryId: Long?,
    val paymentSourceId: Long?,
    val paymentMethod: PaymentMethod?,
    val exchangeRate: Rate?,
    val note: String?,
    val merchant: String?,
    val items: List<AiReceiptItem>,
    val confidence: Double?,
    val warnings: List<String>,
)

data class AiReceiptItem(
    val description: String,
    val amount: Money?,
)

data class AiStatementAnalysis(
    val analysis: String,
    val from: LocalDate,
    val to: LocalDate,
)

data class AiTracking(
    val expenses: Boolean,
    val incomes: Boolean,
)

enum class AiRowType(
    val value: String,
) {
    EXPENSE("expense"),
    INCOME("income"),
    ;

    companion object {
        fun fromValue(value: String?): AiRowType? = entries.firstOrNull { it.value == value }
    }
}

data class AiStatementRow(
    val key: Int,
    val type: AiRowType,
    val date: LocalDate?,
    val description: String,
    val amount: Money,
    val currency: CurrencyCode?,
    val categoryId: Long?,
    val paymentMethod: PaymentMethod?,
    val exchangeRate: Rate?,
    val rateProvider: RateProvider?,
    val note: String?,
    val duplicateOf: Long?,
    val warnings: List<String>,
    val selected: Boolean,
)

data class AiStatementScan(
    val bank: String?,
    val currency: CurrencyCode?,
    val paymentSourceId: Long?,
    val tracking: AiTracking,
    val warnings: List<String>,
    val rows: List<AiStatementRow>,
)

data class AiImportRow(
    val type: AiRowType,
    val date: LocalDate,
    val description: String,
    val amount: Money,
    val currency: CurrencyCode,
    val categoryId: Long,
    val paymentMethod: PaymentMethod?,
    val exchangeRate: Rate?,
    val rateProvider: RateProvider?,
    val note: String?,
)

data class AiImportRequest(
    val paymentSourceId: Long?,
    val rows: List<AiImportRow>,
)

data class AiImportResult(
    val expenses: Int,
    val incomes: Int,
)

/** Borrador que el chat o una factura dejan listo para el formulario de gasto. */
data class AiExpensePrefill(
    val description: String,
    val amount: Money,
    val currency: CurrencyCode,
    val spentAt: LocalDate,
    val categoryId: Long?,
    val paymentSourceId: Long?,
    val paymentMethod: PaymentMethod?,
    val exchangeRate: Rate?,
    val note: String?,
)

/** Archivo temporal listo para enviar al backend; nunca se persiste como dato. */
data class AiUpload(
    val file: java.io.File,
    val mimeType: String,
)

/**
 * Error de la IA ya clasificado para la UI. `reason` es el código del backend
 * (`invalid_key`, `rate_limited`, `disabled`…); `serverMessage` es el texto que
 * envió el servidor o el proveedor.
 */
class AiException(
    val reason: String?,
    val serverMessage: String?,
    val status: Int? = null,
    cause: Throwable? = null,
) : Exception(serverMessage ?: reason, cause)
