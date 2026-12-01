package io.github.suricatoaviones.spentztrackr.domain.repository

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
import kotlinx.datetime.LocalDate

/**
 * Asistente de IA (F13). En v1 **solo existe en modo remoto**: la clave vive
 * cifrada en el servidor del usuario y la app nunca la guarda. El modo local
 * sigue funcionando sin IA (ver ADR-A15).
 */
interface AiRepository {
    suspend fun settings(): AiSettingsCatalog

    suspend fun saveSettings(draft: AiSettingsDraft): AiSetting

    suspend fun disconnect()

    suspend fun testConnection(): AiSetting

    suspend fun chat(history: List<AiChatMessage>): AiChatReply

    suspend fun scanReceipt(upload: AiUpload): AiReceiptDraft

    suspend fun analyzeStatement(
        from: LocalDate,
        to: LocalDate,
    ): AiStatementAnalysis

    suspend fun scanStatement(uploads: List<AiUpload>): AiStatementScan

    suspend fun importStatement(request: AiImportRequest): AiImportResult
}
