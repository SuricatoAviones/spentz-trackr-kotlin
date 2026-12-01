package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.suricatoaviones.spentztrackr.data.local.entity.RecurringPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringPaymentDao {
    @Query("SELECT * FROM recurring_payments ORDER BY active DESC, next_due_date ASC, id ASC")
    fun observeAll(): Flow<List<RecurringPaymentEntity>>

    @Query("SELECT * FROM recurring_payments WHERE active = 1 AND next_due_date <= :today ORDER BY next_due_date ASC")
    suspend fun due(today: String): List<RecurringPaymentEntity>

    @Query("SELECT * FROM recurring_payments WHERE id = :id")
    suspend fun findById(id: Long): RecurringPaymentEntity?

    @Query("SELECT * FROM recurring_payments ORDER BY id")
    suspend fun all(): List<RecurringPaymentEntity>

    @Insert
    suspend fun insert(payment: RecurringPaymentEntity): Long

    @Update
    suspend fun update(payment: RecurringPaymentEntity)

    @Query("DELETE FROM recurring_payments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE recurring_payments SET last_paid_at = :lastPaidAt, next_due_date = :nextDueDate, updated_at = :updatedAt WHERE id = :id")
    suspend fun markPaid(
        id: Long,
        lastPaidAt: String,
        nextDueDate: String,
        updatedAt: Long,
    )

    @Query("DELETE FROM recurring_payments")
    suspend fun deleteAll()
}
