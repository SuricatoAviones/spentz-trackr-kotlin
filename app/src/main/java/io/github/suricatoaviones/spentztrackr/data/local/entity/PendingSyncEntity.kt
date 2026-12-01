package io.github.suricatoaviones.spentztrackr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Operación remota que espera a enviarse al backend (F14b/F15).
 *
 * `tempId` identifica la fila afectada en la caché remota: negativo para un
 * alta todavía sin id del servidor, positivo para una edición o borrado de una
 * fila ya sincronizada. `payload` es el request JSON; los borrados lo dejan
 * vacío. No hay FK a `expenses`/`incomes` para poder borrar la operación sin
 * arrastrar la fila temporal.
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
