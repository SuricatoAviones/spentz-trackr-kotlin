package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiAnalysisDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiChatReplyDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiReceiptDraftDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiSettingsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiStatementScanDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ApiEnvelope
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.domain.model.AiRowType
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Shapes reales de los endpoints `ai` (AiController, AiSettingPresenter y Actions). */
class AiMappingTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    @Test
    fun `mapea configuracion y catalogo de proveedores`() {
        val catalog = json.decodeFromString<ApiEnvelope<AiSettingsDataDto>>(SETTINGS).data!!.toDomain()

        assertEquals("openai", catalog.setting?.provider)
        assertEquals("gpt-4.1-mini", catalog.setting?.resolvedModel)
        assertTrue(catalog.setting?.ready == true)
        assertTrue(catalog.setting?.hasKey == true)
        assertEquals("••••abcd", catalog.setting?.maskedKey)

        val provider = catalog.providers.first()
        assertEquals("openai", provider.value)
        assertEquals("OpenAI", provider.label)
        assertEquals(listOf("gpt-4.1-mini", "gpt-4.1"), provider.models)
        assertFalse(provider.requiresBaseUrl)
        assertEquals("https://platform.openai.com/api-keys", provider.keyUrl)
    }

    @Test
    fun `mapea chat con propuesta de gasto`() {
        val reply = json.decodeFromString<ApiEnvelope<AiChatReplyDto>>(CHAT).data!!.toDomain()

        assertEquals("Puedes ahorrar 10 USD.", reply.reply)
        assertEquals(120, reply.inputTokens)
        assertEquals(45, reply.outputTokens)
        val proposal = reply.proposals.single()
        assertEquals("Café", proposal.description)
        assertEquals("12.50", proposal.amount.toCanonicalString())
        assertEquals(CurrencyCode.USD, proposal.currency)
        assertEquals(LocalDate.parse("2026-11-30"), proposal.spentAt)
        assertEquals(4L, proposal.categoryId)
        assertEquals(2L, proposal.paymentSourceId)
        assertEquals("Efectivo", proposal.sourceName)
    }

    @Test
    fun `mapea borrador de factura con avisos`() {
        val draft = json.decodeFromString<ApiEnvelope<AiReceiptDraftDto>>(RECEIPT).data!!.toDomain()

        assertEquals("Farmatodo", draft.merchant)
        assertEquals("24.00", draft.amount?.toCanonicalString())
        assertEquals(CurrencyCode.VES, draft.currency)
        assertEquals("40.0000", draft.exchangeRate?.toCanonicalString())
        assertEquals(1, draft.items.size)
        assertEquals("no_total", draft.warnings.single())
        assertEquals(0.82, draft.confidence ?: 0.0, 0.001)
    }

    @Test
    fun `mapea estado de cuenta con filas y duplicados`() {
        val scan = json.decodeFromString<ApiEnvelope<AiStatementScanDto>>(STATEMENT).data!!.toDomain()

        assertEquals("Banesco", scan.bank)
        assertEquals(CurrencyCode.VES, scan.currency)
        assertTrue(scan.tracking.expenses)
        assertFalse(scan.tracking.incomes)
        assertEquals(2, scan.rows.size)
        val row = scan.rows[1]
        assertEquals(AiRowType.EXPENSE, row.type)
        assertEquals(LocalDate.parse("2026-11-20"), row.date)
        assertEquals("100.00", row.amount.toCanonicalString())
        assertEquals(7L, row.duplicateOf)
        assertTrue(row.selected)
        assertEquals(LocalDate.parse("2026-11-01"), scan.rows.first().date)
    }

    @Test
    fun `mapea analisis con periodo devuelto`() {
        val analysis =
            json
                .decodeFromString<ApiEnvelope<AiAnalysisDto>>(ANALYSIS)
                .data!!
                .toDomain(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"))

        assertEquals("Gastaste menos que el mes pasado.", analysis.analysis)
        assertEquals(LocalDate.parse("2026-11-01"), analysis.from)
        assertEquals(LocalDate.parse("2026-11-30"), analysis.to)
    }

    @Test
    fun `extrae reason y message del error de IA`() {
        val body =
            """{"success":false,"message":"La clave no es válida","reason":"invalid_key"}"""
                .toResponseBody("application/json".toMediaType())
        val error = AiErrors().map(HttpException(Response.error<Unit>(422, body)))

        assertEquals("invalid_key", error.reason)
        assertEquals("La clave no es válida", error.serverMessage)
        assertEquals(422, error.status)
    }

    @Test
    fun `mapea error 503 sin body`() {
        val error =
            AiErrors().map(
                HttpException(Response.error<Unit>(503, "".toResponseBody("application/json".toMediaType()))),
            )

        assertEquals("disabled", error.reason)
        assertNull(error.serverMessage)
    }

    private companion object {
        const val SETTINGS = """
            {
              "success": true,
              "data": {
                "setting": {
                  "provider": "openai",
                  "provider_label": "OpenAI",
                  "model": null,
                  "resolved_model": "gpt-4.1-mini",
                  "base_url": null,
                  "has_key": true,
                  "masked_key": "••••abcd",
                  "ready": true,
                  "supports_vision": true,
                  "supports_pdf": true,
                  "last_verified_at": "2026-11-30T10:00:00+00:00",
                  "updated_at": "2026-11-30T09:59:00+00:00"
                },
                "providers": [
                  {
                    "value": "openai",
                    "label": "OpenAI",
                    "default_model": "gpt-4.1-mini",
                    "models": ["gpt-4.1-mini", "gpt-4.1"],
                    "default_base_url": "https://api.openai.com/v1",
                    "endpoint_options": [],
                    "requires_key": true,
                    "requires_base_url": false,
                    "supports_vision": true,
                    "supports_pdf": true,
                    "key_url": "https://platform.openai.com/api-keys",
                    "available": true
                  }
                ]
              }
            }
        """

        const val CHAT = """
            {
              "success": true,
              "data": {
                "reply": "Puedes ahorrar 10 USD.",
                "proposals": [
                  {
                    "description": "Café",
                    "amount": 12.5,
                    "currency": "usd",
                    "spent_at": "2026-11-30",
                    "category_id": 4,
                    "category_name": "Alimentación",
                    "payment_source_id": 2,
                    "source_name": "Efectivo",
                    "payment_method": null,
                    "note": null
                  }
                ],
                "usage": {"input_tokens": 120, "output_tokens": 45}
              }
            }
        """

        const val RECEIPT = """
            {
              "success": true,
              "data": {
                "description": "Farmatodo",
                "amount": "24.00",
                "currency": "ves",
                "spent_at": "2026-11-29",
                "category_id": 4,
                "payment_source_id": 2,
                "payment_method": "pago_movil",
                "exchange_rate": 40.0,
                "note": "Farmatodo",
                "merchant": "Farmatodo",
                "items": [{"description": "Jabón", "amount": 10.0}],
                "confidence": 0.82,
                "warnings": ["no_total"]
              }
            }
        """

        const val STATEMENT = """
            {
              "success": true,
              "data": {
                "bank": "Banesco",
                "currency": "ves",
                "payment_source_id": 2,
                "tracking": {"expenses": true, "incomes": false},
                "warnings": [],
                "rows": [
                  {
                    "key": 0,
                    "type": "expense",
                    "date": "2026-11-01",
                    "description": "Compra",
                    "amount": "10.00",
                    "currency": "ves",
                    "category_id": 4,
                    "payment_method": "transferencia",
                    "exchange_rate": 40.0,
                    "rate_provider": "bcv",
                    "note": null,
                    "duplicate_of": null,
                    "warnings": [],
                    "selected": true
                  },
                  {
                    "key": 1,
                    "type": "expense",
                    "date": "2026-11-20",
                    "description": "Café",
                    "amount": "100.00",
                    "currency": "ves",
                    "category_id": 4,
                    "payment_method": null,
                    "exchange_rate": 40.0,
                    "rate_provider": "bcv",
                    "note": null,
                    "duplicate_of": 7,
                    "warnings": ["duplicate"],
                    "selected": true
                  }
                ]
              }
            }
        """

        const val ANALYSIS = """
            {
              "success": true,
              "data": {
                "analysis": "Gastaste menos que el mes pasado.",
                "period": {"from": "2026-11-01", "to": "2026-11-30"}
              }
            }
        """
    }
}
