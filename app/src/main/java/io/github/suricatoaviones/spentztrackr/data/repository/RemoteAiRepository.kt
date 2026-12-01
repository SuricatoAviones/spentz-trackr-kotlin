package io.github.suricatoaviones.spentztrackr.data.repository

import io.github.suricatoaviones.spentztrackr.data.remote.AiErrors
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toRequestDto
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatMessage
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatReply
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportRequest
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportResult
import io.github.suricatoaviones.spentztrackr.domain.model.AiReceiptDraft
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AiSettingsCatalog
import io.github.suricatoaviones.spentztrackr.domain.model.AiSettingsDraft
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementAnalysis
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementScan
import io.github.suricatoaviones.spentztrackr.domain.model.AiUpload
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAiRepository
    @Inject
    constructor(
        private val api: SpentzApi,
        private val errors: AiErrors,
    ) : AiRepository {
        override suspend fun settings(): AiSettingsCatalog =
            call {
                api.aiSettings().data?.toDomain() ?: AiSettingsCatalog(setting = null, providers = emptyList())
            }

        override suspend fun saveSettings(draft: AiSettingsDraft): AiSetting =
            call {
                api
                    .updateAiSettings(
                        io.github.suricatoaviones.spentztrackr.data.remote.dto.AiSettingsRequestDto(
                            provider = draft.provider,
                            model = draft.model?.trim()?.takeIf { it.isNotBlank() },
                            apiKey = draft.apiKey?.trim()?.takeIf { it.isNotBlank() },
                            baseUrl = draft.baseUrl?.trim()?.takeIf { it.isNotBlank() },
                        ),
                    ).data
                    ?.toDomain()
                    ?: error("Respuesta de IA sin configuración")
            }

        override suspend fun disconnect() {
            call { api.deleteAiSettings() }
        }

        override suspend fun testConnection(): AiSetting =
            call {
                api.testAiSettings().data?.toDomain() ?: error("Respuesta de prueba sin configuración")
            }

        override suspend fun chat(history: List<AiChatMessage>): AiChatReply =
            call {
                api.askAi(history.toRequestDto()).data?.toDomain() ?: error("Respuesta de chat vacía")
            }

        override suspend fun scanReceipt(upload: AiUpload): AiReceiptDraft =
            call {
                val part =
                    MultipartBody.Part.createFormData(
                        "file",
                        upload.file.name,
                        upload.file.asRequestBody(upload.mimeType.toMediaType()),
                    )
                api.scanAiReceipt(part).data?.toDomain() ?: error("Respuesta de factura vacía")
            }

        override suspend fun analyzeStatement(
            from: LocalDate,
            to: LocalDate,
        ): AiStatementAnalysis =
            call {
                api
                    .analyzeAiStatement(from = from.toString(), to = to.toString())
                    .data
                    ?.toDomain(from, to)
                    ?: error("Respuesta de análisis vacía")
            }

        override suspend fun scanStatement(uploads: List<AiUpload>): AiStatementScan =
            call {
                val parts =
                    uploads.map { upload ->
                        MultipartBody.Part.createFormData(
                            "files[]",
                            upload.file.name,
                            upload.file.asRequestBody(upload.mimeType.toMediaType()),
                        )
                    }
                api.scanAiStatement(parts).data?.toDomain() ?: error("Respuesta de estado de cuenta vacía")
            }

        override suspend fun importStatement(request: AiImportRequest): AiImportResult =
            call {
                api.importAiStatement(request.toRequestDto()).data?.toDomain() ?: error("Respuesta de importación vacía")
            }

        private suspend fun <T> call(block: suspend () -> T): T =
            try {
                block()
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                throw errors.map(t)
            }
    }
