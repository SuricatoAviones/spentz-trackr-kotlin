package io.github.suricatoaviones.spentztrackr.domain.repository

import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Reportes en cualquier modo (ADR-A01): local agrega los movimientos de Room
 * con las mismas reglas que el backend; remoto consume `GET /reports` y
 * `GET /reports/statement`.
 */
interface ReportRepository {
    fun observeAnnual(year: Int): Flow<AnnualReport>

    fun observeStatement(
        from: LocalDate,
        to: LocalDate,
    ): Flow<AccountStatement>
}
