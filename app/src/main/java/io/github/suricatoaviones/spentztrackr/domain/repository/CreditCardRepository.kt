package io.github.suricatoaviones.spentztrackr.domain.repository

import io.github.suricatoaviones.spentztrackr.domain.model.CardPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDetail
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardWithSummary
import io.github.suricatoaviones.spentztrackr.domain.model.StatementDraft
import kotlinx.coroutines.flow.Flow

/**
 * Tarjetas de crédito en cualquier modo. Los consumos son gastos normales
 * contra el origen de la tarjeta; los abonos y cortes viven aparte y **nunca**
 * se cuentan como gasto.
 */
interface CreditCardRepository {
    fun observeAll(): Flow<List<CreditCardWithSummary>>

    suspend fun find(id: Long): CreditCardDetail?

    suspend fun save(draft: CreditCardDraft): Long

    suspend fun update(
        id: Long,
        draft: CreditCardDraft,
    )

    suspend fun delete(id: Long)

    suspend fun addStatement(
        cardId: Long,
        draft: StatementDraft,
    )

    suspend fun deleteStatement(
        cardId: Long,
        statementId: Long,
    )

    suspend fun addPayment(
        cardId: Long,
        draft: CardPaymentDraft,
    )

    suspend fun deletePayment(
        cardId: Long,
        paymentId: Long,
    )
}
