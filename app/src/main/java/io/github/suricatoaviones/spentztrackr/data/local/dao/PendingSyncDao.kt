package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.suricatoaviones.spentztrackr.data.local.entity.PendingSyncEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync ORDER BY id")
    suspend fun all(): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync")
    suspend fun count(): Int

    @Insert
    suspend fun insert(operation: PendingSyncEntity): Long

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pending_sync WHERE type = :type AND temp_id = :tempId")
    suspend fun deleteByTemp(
        type: String,
        tempId: Long,
    )

    @Query("SELECT * FROM pending_sync WHERE type = :type AND temp_id = :tempId LIMIT 1")
    suspend fun findByTemp(
        type: String,
        tempId: Long,
    ): PendingSyncEntity?

    @Query("UPDATE pending_sync SET attempts = attempts + 1, last_error = :error WHERE id = :id")
    suspend fun markFailed(
        id: Long,
        error: String?,
    )

    @Query("DELETE FROM pending_sync")
    suspend fun deleteAll()
}
