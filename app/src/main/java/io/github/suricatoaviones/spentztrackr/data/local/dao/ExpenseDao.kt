package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseItemEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ExpenseItemEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expense_items WHERE expense_id = :expenseId")
    suspend fun deleteItemsByExpense(expenseId: Long)

    @Query("DELETE FROM expense_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    @Query("DELETE FROM expenses WHERE id > 0")
    suspend fun deleteRemote()

    @Query("DELETE FROM expenses WHERE id > 0 AND id NOT IN (:ids)")
    suspend fun deleteRemoteExcept(ids: List<Long>)

    @Query("DELETE FROM expense_items WHERE expense_id > 0")
    suspend fun deleteRemoteItems()

    @Query("DELETE FROM expense_items WHERE expense_id > 0 AND expense_id NOT IN (:ids)")
    suspend fun deleteRemoteItemsExcept(ids: List<Long>)

    @Query("SELECT MIN(id) FROM expenses")
    suspend fun minId(): Long?

    @Query("SELECT * FROM expenses WHERE payment_source_id = :sourceId ORDER BY spent_at DESC, id DESC LIMIT :limit")
    suspend fun recentForSource(
        sourceId: Long,
        limit: Int,
    ): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE payment_source_id = :sourceId AND spent_at > :since")
    suspend fun chargesSince(
        sourceId: Long,
        since: String,
    ): List<ExpenseEntity>

    @Query("SELECT COUNT(*) FROM expenses WHERE payment_source_id = :sourceId")
    suspend fun countBySource(sourceId: Long): Int

    @Query("SELECT * FROM expenses WHERE payment_source_id IS NOT NULL")
    fun observeForCards(): Flow<List<ExpenseEntity>>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY id")
    suspend fun allWithItems(): List<ExpenseWithItems>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun findWithItems(id: Long): ExpenseWithItems?

    /**
     * Listado con filtros (docs/03: índices por fecha/categoría/moneda).
     * `from`/`to` son ISO "YYYY-MM-DD": ordenan cronológicamente en SQL.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM expenses
        WHERE (:from IS NULL OR spent_at >= :from)
          AND (:to IS NULL OR spent_at <= :to)
          AND (:currency IS NULL OR currency = :currency)
          AND (:categoryId IS NULL OR category_id = :categoryId)
          AND (:search IS NULL OR description LIKE '%' || :search || '%')
        ORDER BY spent_at DESC, id DESC
        """,
    )
    fun observeFiltered(
        from: String?,
        to: String?,
        currency: CurrencyCode?,
        categoryId: Long?,
        search: String?,
    ): Flow<List<ExpenseWithItems>>
}
