package io.github.suricatoaviones.spentztrackr.domain.repository

import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPayment
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import kotlinx.coroutines.flow.Flow

/**
 * Pagos recurrentes en cualquier modo (ADR-A01). `markPaid` **no crea** el
 * movimiento: guarda la fecha y adelanta el vencimiento, como el backend.
 */
interface RecurringPaymentRepository {
    fun observeAll(): Flow<List<RecurringPayment>>

    suspend fun find(id: Long): RecurringPayment?

    suspend fun save(draft: RecurringPaymentDraft): Long

    suspend fun update(
        id: Long,
        draft: RecurringPaymentDraft,
    )

    suspend fun delete(id: Long)

    suspend fun markPaid(id: Long)

    /** Vencidos y activos a la fecha de hoy (para recordatorios locales). */
    suspend fun due(): List<RecurringPayment>
}
