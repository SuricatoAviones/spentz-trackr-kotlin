package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Años con movimientos, para el selector del reporte anual (docs/08 F8). */
@Dao
interface ReportDao {
    @Query(
        """
        SELECT DISTINCT substr(spent_at, 1, 4) AS year FROM expenses
        UNION
        SELECT DISTINCT substr(received_at, 1, 4) AS year FROM incomes
        ORDER BY year DESC
        """,
    )
    fun observeYears(): Flow<List<Int>>
}
