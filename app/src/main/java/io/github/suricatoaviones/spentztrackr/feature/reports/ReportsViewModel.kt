package io.github.suricatoaviones.spentztrackr.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import io.github.suricatoaviones.spentztrackr.domain.repository.ReportRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import javax.inject.Inject
import kotlin.time.Clock

/** Pestaña activa de la pantalla de reportes. */
enum class ReportsTab { ANNUAL, STATEMENT }

data class ReportsUiState(
    val loading: Boolean = true,
    val annualError: Boolean = false,
    val statementError: Boolean = false,
    val tab: ReportsTab = ReportsTab.ANNUAL,
    val year: Int = 2026,
    val years: List<Int> = emptyList(),
    val annual: AnnualReport? = null,
    val month: YearMonth = YearMonth(2026, 1),
    val statement: AccountStatement? = null,
)

/**
 * Reportes (docs/08 F8): informe anual y estado de cuenta del mes.
 *
 * Todo llega del [ReportRepository] delegado (Room en local, API en remoto) y
 * se recalcula al cambiar el año o el mes. El CSV se arma en la UI con
 * [io.github.suricatoaviones.spentztrackr.domain.service.StatementCsvBuilder].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel
    @Inject
    constructor(
        private val reports: ReportRepository,
        clock: Clock,
    ) : ViewModel() {
        private val today = clock.todayIn(TimeZone.currentSystemDefault())
        private val year = MutableStateFlow(today.year)
        private val month = MutableStateFlow(today.yearMonth)
        private val tab = MutableStateFlow(ReportsTab.ANNUAL)
        private val retryTick = MutableStateFlow(0)

        private val annualFlow =
            combine(year, retryTick) { selected, _ -> selected }
                .flatMapLatest { selected ->
                    reports
                        .observeAnnual(selected)
                        .map { AnnualResult(report = it, failed = false) }
                        .catch { emit(AnnualResult(report = null, failed = true)) }
                }

        private val statementFlow =
            combine(month, retryTick) { selected, _ -> selected }
                .flatMapLatest { selected ->
                    reports
                        .observeStatement(selected.firstDay, selected.lastDay)
                        .map { StatementResult(statement = it, failed = false) }
                        .catch { emit(StatementResult(statement = null, failed = true)) }
                }

        val uiState: StateFlow<ReportsUiState> =
            combine(
                year,
                tab,
                annualFlow,
                month,
                statementFlow,
            ) { selectedYear, selectedTab, annual, selectedMonth, statement ->
                ReportsUiState(
                    loading = false,
                    annualError = annual.failed,
                    statementError = statement.failed,
                    tab = selectedTab,
                    year = annual.report?.year ?: selectedYear,
                    years = annual.report?.years ?: listOf(selectedYear),
                    annual = annual.report,
                    month = selectedMonth,
                    statement = statement.statement,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ReportsUiState(loading = true, year = today.year, month = today.yearMonth),
            )

        fun selectTab(value: ReportsTab) {
            tab.value = value
        }

        fun selectYear(value: Int) {
            year.value = value
        }

        fun previousMonth() {
            month.value = month.value.minus(1, DateTimeUnit.MONTH)
        }

        fun nextMonth() {
            month.value = month.value.plus(1, DateTimeUnit.MONTH)
        }

        fun retry() {
            retryTick.value = retryTick.value + 1
        }
    }

private data class AnnualResult(
    val report: AnnualReport?,
    val failed: Boolean,
)

private data class StatementResult(
    val statement: AccountStatement?,
    val failed: Boolean,
)
