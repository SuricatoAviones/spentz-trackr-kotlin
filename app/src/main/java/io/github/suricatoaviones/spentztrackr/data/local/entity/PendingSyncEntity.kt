package io.github.suricatoaviones.spentztrackr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Operación creada sin red que espera a enviarse al backend (F14b).
 *
 * `tempId` es el id negativo con el que vive en la caché remota; el payload es
 * el request JSON ya congelado por la app. No hay FK a `expenses`/`incomes`
 * para poder borrar la operación sin arrastrar la fila temporal.
 */
@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** `expense` o `income`. */
    val type: String,
    @ColumnInfo(name = "temp_id") val tempId: Long,
    /** Request DTO serializado (ExpenseRequestDto/IncomeRequestDto). */
    val payload: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val attempts: Int = 0,
    @ColumnInfo(name = "last_error") val lastError: String? = null,
)
