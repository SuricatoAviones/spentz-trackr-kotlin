package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardStatementEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
interface CreditCardDao {
    @Transaction
    @Query("SELECT * FROM credit_cards ORDER BY active DESC, bank, name")
    fun observeAll(): Flow<List<CreditCardWithRelations>>

    @Transaction
    @Query("SELECT * FROM credit_cards WHERE id = :id")
    suspend fun findById(id: Long): CreditCardWithRelations?

    @Transaction
    @Query("SELECT * FROM credit_cards ORDER BY id")
    suspend fun allWithRelations(): List<CreditCardWithRelations>

    @Insert
    suspend fun insert(card: CreditCardEntity): Long

    @Update
    suspend fun update(card: CreditCardEntity)

    @Query("DELETE FROM credit_cards WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insertStatement(statement: CreditCardStatementEntity): Long

    @Query("DELETE FROM credit_card_statements WHERE credit_card_id = :cardId AND id = :statementId")
    suspend fun deleteStatement(
        cardId: Long,
        statementId: Long,
    )

    @Query("UPDATE credit_card_statements SET paid_at = :paidAt, updated_at = :updatedAt WHERE id = :statementId")
    suspend fun markStatementPaid(
        statementId: Long,
        paidAt: String,
        updatedAt: Long,
    )

    @Insert
    suspend fun insertPayment(payment: CreditCardPaymentEntity): Long

    @Query("DELETE FROM credit_card_payments WHERE credit_card_id = :cardId AND id = :paymentId")
    suspend fun deletePayment(
        cardId: Long,
        paymentId: Long,
    )

    @Query("DELETE FROM credit_cards")
    suspend fun deleteAll()
}
